package com.example.toktokfood

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Local "push" channel for the rider. Tracks which AWAITING_RIDER orders we
 * already alerted the rider about, and only fires a system notification for
 * orders that are genuinely new in their service area.
 *
 * State is per-rider so a different rider on the same install does not get
 * duplicate alerts. We use SharedPreferences for the seen-order set since
 * everything else in the app is local.
 */
object RiderNotifier {
    private const val CHANNEL_ID = "rider_nearby_orders"
    private const val BASE_NOTIFICATION_ID = 5_000
    private const val PREFS = "toktok_rider_seen_orders"
    private const val KEY_SEEN_PREFIX = "seen_"

    /** Must be called once on app/screen start before posting any notifications. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.rider_notif_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.rider_notif_channel_desc)
            enableLights(true)
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    /**
     * Post a notification for every order in [orders] the rider has not seen
     * yet. Returns the subset that triggered a new notification — useful for
     * showing an in-app banner about "X new orders nearby".
     */
    fun notifyNewNearbyOrders(
        context: Context,
        riderUsername: String,
        orders: List<Order>,
    ): List<Order> {
        if (riderUsername.isBlank() || orders.isEmpty()) return emptyList()
        ensureChannel(context)

        val seen = readSeen(context, riderUsername).toMutableSet()
        val fresh = orders.filter { it.id !in seen }
        if (fresh.isEmpty()) return emptyList()

        val canPost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (canPost) {
            val manager = NotificationManagerCompat.from(context)
            fresh.forEachIndexed { index, order ->
                val tap = Intent(context, RiderDashboardActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pending = PendingIntent.getActivity(
                    context,
                    notificationId(order.id),
                    tap,
                    pendingFlags,
                )

                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(
                        context.getString(
                            R.string.rider_notif_title,
                            order.deliveryArea.ifBlank { order.deliveryAddress },
                        ),
                    )
                    .setContentText(
                        context.getString(
                            R.string.rider_notif_body,
                            order.merchantName,
                            order.totalPhp,
                        ),
                    )
                    .setStyle(
                        NotificationCompat.BigTextStyle().bigText(
                            context.getString(
                                R.string.rider_notif_big,
                                order.merchantName,
                                order.customerName,
                                order.deliveryAddress,
                                order.deliveryArea,
                                order.totalPhp,
                            ),
                        ),
                    )
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(pending)
                    .build()
                manager.notify(BASE_NOTIFICATION_ID + (index and 0x3FF), notification)
            }
        }

        // Record as seen regardless of whether we could post (so we don't
        // re-alert later when the user grants permission).
        fresh.forEach { seen += it.id }
        writeSeen(context, riderUsername, seen)
        return fresh
    }

    /** Forget the seen-set for this rider — useful when the rider signs out. */
    fun clearSeenForRider(context: Context, riderUsername: String) {
        if (riderUsername.isBlank()) return
        prefs(context).edit().remove(KEY_SEEN_PREFIX + riderUsername.lowercase()).apply()
    }

    private fun notificationId(orderId: String): Int =
        (orderId.hashCode() and 0x7FFFFFFF) % 1_000_000

    private fun readSeen(context: Context, riderUsername: String): Set<String> {
        val raw = prefs(context).getString(KEY_SEEN_PREFIX + riderUsername.lowercase(), null)
            ?: return emptySet()
        return raw.split('|').filter { it.isNotBlank() }.toSet()
    }

    private fun writeSeen(context: Context, riderUsername: String, ids: Set<String>) {
        prefs(context)
            .edit()
            .putString(KEY_SEEN_PREFIX + riderUsername.lowercase(), ids.joinToString("|"))
            .apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
