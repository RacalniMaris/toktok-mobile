package com.example.toktokfood

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Rider home screen.
 *
 * Notifications + nearby orders:
 *  - On entry, asks for POST_NOTIFICATIONS once (Android 13+).
 *  - Polls [OrderRepository] every [POLL_INTERVAL_MS] while the screen is
 *    resumed. Any AWAITING_RIDER order matching the rider's service area
 *    that we haven't seen before triggers a system notification via
 *    [RiderNotifier] and an in-app banner.
 *  - The dashboard always shows the top 3 nearest orders; the "View all"
 *    link opens the full list.
 */
class RiderDashboardActivity : RiderBaseActivity() {

    private lateinit var nearbyAdapter: NearbyOrdersAdapter

    private val pollHandler = Handler(Looper.getMainLooper())
    private val pollRunnable = object : Runnable {
        override fun run() {
            refreshDashboard()
            pollHandler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* result handled silently; polling still works */ }

    override fun contentLayoutId(): Int = R.layout.content_rider_dashboard

    override fun navigationDestination(): RiderNavDestination = RiderNavDestination.DASHBOARD

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RiderNotifier.ensureChannel(this)
        maybeAskNotificationPermission()

        val statToast = { Toast.makeText(this, R.string.rider_toast_stat, Toast.LENGTH_SHORT).show() }
        findViewById<CardView>(R.id.cardRiderStatEarnings).setOnClickListener { statToast() }
        findViewById<CardView>(R.id.cardRiderStatOnline).setOnClickListener { statToast() }

        findViewById<CardView>(R.id.cardRiderStatActive).setOnClickListener {
            navigateToRiderDestination(RiderNavDestination.ASSIGNED)
        }
        findViewById<CardView>(R.id.cardRiderStatNearby).setOnClickListener {
            navigateToRiderDestination(RiderNavDestination.AVAILABLE)
        }

        findViewById<TextView>(R.id.btnRiderDashboardViewAllNearby).setOnClickListener {
            navigateToRiderDestination(RiderNavDestination.AVAILABLE)
        }

        findViewById<View>(R.id.cardRiderNewOrdersBanner).setOnClickListener {
            navigateToRiderDestination(RiderNavDestination.AVAILABLE)
        }
        findViewById<TextView>(R.id.btnRiderNewOrdersBannerDismiss).setOnClickListener {
            findViewById<View>(R.id.cardRiderNewOrdersBanner).visibility = View.GONE
        }

        val rv = findViewById<RecyclerView>(R.id.rvRiderDashboardNearby)
        rv.layoutManager = LinearLayoutManager(this)
        nearbyAdapter = NearbyOrdersAdapter()
        rv.adapter = nearbyAdapter
    }

    override fun onResume() {
        super.onResume()
        val username = RiderSession.getRiderUsername(this)
        if (!RiderApprovalRepository.isApprovedRider(this, username)) {
            startActivity(Intent(this, RiderApplicationActivity::class.java))
            finish()
            return
        }
        pollHandler.removeCallbacks(pollRunnable)
        pollHandler.post(pollRunnable)
    }

    override fun onPause() {
        super.onPause()
        pollHandler.removeCallbacks(pollRunnable)
    }

    private fun maybeAskNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun refreshDashboard() {
        val username = RiderSession.getRiderUsername(this)
        val rider = RiderApprovalRepository.getLatestForRider(this, username)
        val serviceArea = rider?.serviceArea?.trim().orEmpty()

        findViewById<TextView>(R.id.tvRiderHeroName).text =
            rider?.name?.takeIf { it.isNotBlank() } ?: username.ifBlank { getString(R.string.rider_hero_name) }

        findViewById<TextView>(R.id.tvRiderHeroArea).text =
            if (serviceArea.isEmpty()) {
                getString(R.string.rider_drawer_no_service_area)
            } else {
                getString(R.string.rider_drawer_service_area, serviceArea)
            }

        val activeCount = OrderRepository.listAssignedToRider(this, username).size
        findViewById<TextView>(R.id.tvRiderStatActiveValue).text = activeCount.toString()
        findViewById<TextView>(R.id.tvRiderStatActiveHint).text =
            if (activeCount == 1) "1 delivery in progress" else "$activeCount deliveries in progress"

        val nearbyOrders = if (serviceArea.isEmpty()) {
            emptyList()
        } else {
            OrderRepository.listAwaitingRiderInArea(this, serviceArea)
        }
        val nearbyCount = nearbyOrders.size
        findViewById<TextView>(R.id.tvRiderStatNearbyValue).text = nearbyCount.toString()
        findViewById<TextView>(R.id.tvRiderStatNearbyHint).text =
            if (nearbyCount == 1) "1 order to accept" else "$nearbyCount orders to accept"

        val subtitle = findViewById<TextView>(R.id.tvRiderDashboardNearbySubtitle)
        val empty = findViewById<TextView>(R.id.tvRiderDashboardNearbyEmpty)
        val rv = findViewById<RecyclerView>(R.id.rvRiderDashboardNearby)

        if (serviceArea.isEmpty()) {
            subtitle.text = getString(R.string.rider_dashboard_nearby_empty_no_area)
            empty.visibility = View.VISIBLE
            empty.text = getString(R.string.rider_dashboard_nearby_empty_no_area)
            rv.visibility = View.GONE
            nearbyAdapter.update(emptyList())
            findViewById<View>(R.id.cardRiderNewOrdersBanner).visibility = View.GONE
            return
        }

        subtitle.text = getString(R.string.rider_dashboard_nearby_subtitle_area, serviceArea)
        val preview = nearbyOrders.take(DASHBOARD_NEARBY_LIMIT)
        nearbyAdapter.update(preview)

        if (preview.isEmpty()) {
            empty.visibility = View.VISIBLE
            empty.text = getString(R.string.rider_dashboard_nearby_empty)
            rv.visibility = View.GONE
        } else {
            empty.visibility = View.GONE
            rv.visibility = View.VISIBLE
        }

        val freshlyNotified = RiderNotifier.notifyNewNearbyOrders(this, username, nearbyOrders)
        updateNewOrdersBanner(freshlyNotified.size)
    }

    private fun updateNewOrdersBanner(newCount: Int) {
        val banner = findViewById<View>(R.id.cardRiderNewOrdersBanner)
        val text = findViewById<TextView>(R.id.tvRiderNewOrdersBanner)
        if (newCount <= 0) {
            // Don't auto-hide a banner the user dismissed manually; only when
            // there's nothing fresh to advertise.
            if (banner.visibility != View.GONE) return
            return
        }
        text.text = if (newCount == 1) {
            getString(R.string.rider_banner_new_orders, newCount)
        } else {
            getString(R.string.rider_banner_new_orders_plural, newCount)
        }
        banner.visibility = View.VISIBLE
    }

    private inner class NearbyOrdersAdapter : RecyclerView.Adapter<NearbyOrdersAdapter.VH>() {
        private var rows: List<Order> = emptyList()

        fun update(list: List<Order>) {
            rows = list
            notifyDataSetChanged()
        }

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val id: TextView = view.findViewById(R.id.tvRiderRowId)
            val status: TextView = view.findViewById(R.id.tvRiderRowStatus)
            val merchant: TextView = view.findViewById(R.id.tvRiderRowMerchant)
            val destination: TextView = view.findViewById(R.id.tvRiderRowDestination)
            val summary: TextView = view.findViewById(R.id.tvRiderRowSummary)
            val action: TextView = view.findViewById(R.id.btnRiderRowAction)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_rider_order, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val order = rows[position]
            holder.id.visibility = View.GONE
            holder.status.visibility = View.GONE
            holder.merchant.text = "From: ${order.merchantName}"
            holder.destination.text =
                "To: ${order.customerName} · ${order.deliveryAddress} (${order.deliveryArea})"
            val itemSummary = order.items.joinToString(", ") { "${it.qty}× ${it.name}" }
            holder.summary.text = "$itemSummary · PHP ${order.totalPhp}"

            holder.action.visibility = View.VISIBLE
            holder.action.text = getString(R.string.rider_accept_delivery)
            holder.action.setOnClickListener {
                val outcome = OrderRepository.riderAccept(
                    context = this@RiderDashboardActivity,
                    orderId = order.id,
                    callerRiderUsername = RiderSession.getRiderUsername(this@RiderDashboardActivity),
                )
                when (outcome) {
                    is Outcome.Ok -> {
                        Toast.makeText(
                            this@RiderDashboardActivity,
                            R.string.rider_accept_success,
                            Toast.LENGTH_LONG,
                        ).show()
                        refreshDashboard()
                    }
                    is Outcome.Err -> {
                        Toast.makeText(this@RiderDashboardActivity, outcome.message, Toast.LENGTH_LONG).show()
                        refreshDashboard()
                    }
                }
            }
        }

        override fun getItemCount(): Int = rows.size
    }

    companion object {
        private const val DASHBOARD_NEARBY_LIMIT = 3
        private const val POLL_INTERVAL_MS = 5_000L
    }
}
