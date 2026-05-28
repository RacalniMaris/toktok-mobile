package com.example.toktokfood

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import java.text.DateFormat
import java.util.Date

/**
 * Customer "Activities" tab — lists every order the signed-in customer placed,
 * with live status updates. Tapping a row opens [TrackingActivity].
 */
class ActivitiesActivity : AppCompatActivity() {

    private lateinit var adapter: ActivitiesAdapter
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private val pollHandler = Handler(Looper.getMainLooper())
    private val pollRunnable = object : Runnable {
        override fun run() {
            refresh()
            pollHandler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_activities)

        val rv = findViewById<RecyclerView>(R.id.rvActivitiesOrders)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = ActivitiesAdapter()
        rv.adapter = adapter

        val comingSoon = { Toast.makeText(this, R.string.dashboard_coming_soon, Toast.LENGTH_SHORT).show() }

        findViewById<View>(R.id.navHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
            finish()
        }
        findViewById<View>(R.id.navActivities).setOnClickListener {
            // Already here
        }
        findViewById<View>(R.id.navNotifications).setOnClickListener { comingSoon() }
        findViewById<View>(R.id.navMenu).setOnClickListener {
            startActivity(Intent(this, AccountMenuActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        pollHandler.removeCallbacks(pollRunnable)
        pollHandler.post(pollRunnable)
    }

    override fun onPause() {
        super.onPause()
        pollHandler.removeCallbacks(pollRunnable)
    }

    private fun refresh() {
        val email = auth.currentUser?.email?.trim().orEmpty()
        if (email.isEmpty()) {
            adapter.update(emptyList())
            findViewById<TextView>(R.id.tvActivitiesEmpty).visibility = View.VISIBLE
            return
        }

        val orders = OrderRepository.listForCustomer(this, email)
        adapter.update(orders)
        findViewById<TextView>(R.id.tvActivitiesEmpty).visibility =
            if (orders.isEmpty()) View.VISIBLE else View.GONE
    }

    private inner class ActivitiesAdapter : RecyclerView.Adapter<ActivitiesAdapter.VH>() {
        private var rows: List<Order> = emptyList()

        fun update(list: List<Order>) {
            rows = list
            notifyDataSetChanged()
        }

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val id: TextView = view.findViewById(R.id.tvActivityOrderId)
            val status: TextView = view.findViewById(R.id.tvActivityOrderStatus)
            val merchant: TextView = view.findViewById(R.id.tvActivityOrderMerchant)
            val meta: TextView = view.findViewById(R.id.tvActivityOrderMeta)
            val items: TextView = view.findViewById(R.id.tvActivityOrderItems)
            val total: TextView = view.findViewById(R.id.tvActivityOrderTotal)
            val track: TextView = view.findViewById(R.id.btnActivityTrackOrder)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_customer_activity_order, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val order = rows[position]
            val df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)

            holder.id.text = order.id
            holder.status.text = statusLabel(order.status)
            val (bg, fg) = statusColors(order.status)
            holder.status.setBackgroundColor(bg)
            holder.status.setTextColor(fg)

            holder.merchant.text = order.merchantName
            holder.meta.text = buildString {
                append(df.format(Date(order.createdAtMillis)))
                append(" · ${order.deliveryAddress}")
                if (order.deliveryArea.isNotBlank()) append(" (${order.deliveryArea})")
                order.assignedRiderUsername?.takeIf { it.isNotBlank() }?.let { rider ->
                    append("\nRider: @$rider")
                }
            }
            holder.items.text = order.items.joinToString { "${it.qty}× ${it.name}" }
            holder.total.text = "PHP ${order.totalPhp}"

            val openTracking = {
                startActivity(
                    Intent(this@ActivitiesActivity, TrackingActivity::class.java).apply {
                        putExtra("EXTRA_ORDER_ID", order.id)
                        putExtra("EXTRA_RESTAURANT", order.merchantName)
                    },
                )
            }
            holder.itemView.setOnClickListener { openTracking() }
            holder.track.setOnClickListener { openTracking() }
        }

        override fun getItemCount(): Int = rows.size

        private fun statusLabel(status: OrderStatus): String = when (status) {
            OrderStatus.PENDING_MERCHANT -> getString(R.string.activities_status_pending_merchant)
            OrderStatus.AWAITING_RIDER -> getString(R.string.activities_status_awaiting_rider)
            OrderStatus.ON_THE_WAY -> getString(R.string.activities_status_on_the_way)
            OrderStatus.DELIVERED -> getString(R.string.activities_status_delivered)
        }

        private fun statusColors(status: OrderStatus): Pair<Int, Int> = when (status) {
            OrderStatus.PENDING_MERCHANT -> Color.parseColor("#FFF3E0") to Color.parseColor("#E65100")
            OrderStatus.AWAITING_RIDER -> Color.parseColor("#E3F2FD") to Color.parseColor("#1565C0")
            OrderStatus.ON_THE_WAY -> Color.parseColor("#E8F5E9") to Color.parseColor("#2E7D32")
            OrderStatus.DELIVERED -> Color.parseColor("#ECEFF1") to Color.parseColor("#37474F")
        }
    }

    companion object {
        private const val POLL_INTERVAL_MS = 5_000L
    }
}
