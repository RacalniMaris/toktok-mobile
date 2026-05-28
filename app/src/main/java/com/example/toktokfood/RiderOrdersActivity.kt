package com.example.toktokfood

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/**
 * Single screen used for three rider views:
 *
 *   MODE_AVAILABLE  → orders matching the rider's service area (accept here).
 *   MODE_ASSIGNED   → orders currently on_the_way for this rider (complete).
 *   MODE_HISTORY    → delivered orders, with a summary header.
 *
 * AVAILABLE and ASSIGNED poll [OrderRepository] so a rider sees status changes
 * (and new nearby orders) without manual refresh.
 */
class RiderOrdersActivity : RiderBaseActivity() {

    enum class Mode { AVAILABLE, ASSIGNED, HISTORY }

    private lateinit var mode: Mode
    private lateinit var adapter: RiderOrdersAdapter

    private val pollHandler = Handler(Looper.getMainLooper())
    private val pollRunnable = object : Runnable {
        override fun run() {
            refresh()
            pollHandler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun contentLayoutId(): Int = R.layout.activity_rider_orders

    override fun navigationDestination(): RiderNavDestination = when (mode) {
        Mode.AVAILABLE -> RiderNavDestination.AVAILABLE
        Mode.ASSIGNED -> RiderNavDestination.ASSIGNED
        Mode.HISTORY -> RiderNavDestination.HISTORY
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        mode = Mode.valueOf(intent.getStringExtra(EXTRA_MODE) ?: Mode.AVAILABLE.name)
        super.onCreate(savedInstanceState)

        findViewById<TextView>(R.id.tvRiderOrdersTitle).text = when (mode) {
            Mode.AVAILABLE -> getString(R.string.rider_nav_nearby)
            Mode.ASSIGNED -> getString(R.string.rider_nav_active)
            Mode.HISTORY -> getString(R.string.rider_nav_history)
        }

        val rv = findViewById<RecyclerView>(R.id.rvRiderOrders)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = RiderOrdersAdapter()
        rv.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        val username = RiderSession.getRiderUsername(this)
        if (!RiderApprovalRepository.isApprovedRider(this, username)) {
            Toast.makeText(this, R.string.rider_toast_need_approval, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        pollHandler.removeCallbacks(pollRunnable)
        // History doesn't change while you're staring at it; poll only the
        // live screens.
        if (mode == Mode.HISTORY) {
            refresh()
        } else {
            pollHandler.post(pollRunnable)
        }
    }

    override fun onPause() {
        super.onPause()
        pollHandler.removeCallbacks(pollRunnable)
    }

    private fun refresh() {
        val username = RiderSession.getRiderUsername(this)
        if (!RiderApprovalRepository.isApprovedRider(this, username)) {
            finish()
            return
        }
        val rider = RiderApprovalRepository.getLatestForRider(this, username)

        val header = findViewById<TextView>(R.id.tvRiderOrdersHeader)
        val empty = findViewById<TextView>(R.id.tvRiderOrdersEmpty)
        val summary = findViewById<View>(R.id.cardRiderHistorySummary)
        summary.visibility = View.GONE

        val rows: List<Order> = when (mode) {
            Mode.AVAILABLE -> {
                val serviceArea = rider?.serviceArea?.trim().orEmpty()
                if (serviceArea.isEmpty()) {
                    header.visibility = View.VISIBLE
                    header.text = getString(R.string.rider_dashboard_nearby_empty_no_area)
                    adapter.update(emptyList())
                    empty.visibility = View.VISIBLE
                    empty.text = getString(R.string.rider_dashboard_nearby_empty)
                    return
                }
                header.visibility = View.VISIBLE
                header.text = getString(R.string.rider_drawer_service_area, serviceArea)
                val list = OrderRepository.listAwaitingRiderInArea(this, serviceArea)
                // Mirror the dashboard's notification behavior so a rider
                // browsing the nearby list also gets alerted on new orders.
                RiderNotifier.notifyNewNearbyOrders(this, username, list)
                list
            }
            Mode.ASSIGNED -> {
                header.visibility = View.GONE
                OrderRepository.listAssignedToRider(this, username)
            }
            Mode.HISTORY -> {
                header.visibility = View.GONE
                val list = OrderRepository.listHistoryForRider(this, username)
                renderHistorySummary(list)
                list
            }
        }
        adapter.update(rows)
        empty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        empty.text = when (mode) {
            Mode.AVAILABLE -> getString(R.string.rider_dashboard_nearby_empty)
            Mode.ASSIGNED -> getString(R.string.rider_active_empty)
            Mode.HISTORY -> getString(R.string.rider_history_empty)
        }
    }

    private fun renderHistorySummary(history: List<Order>) {
        val summary = findViewById<View>(R.id.cardRiderHistorySummary)
        summary.visibility = View.VISIBLE

        val total = history.size
        val lifetimeEarnings = history.sumOf { it.totalPhp }

        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val today = history.count { it.updatedAtMillis >= startOfDay }

        findViewById<TextView>(R.id.tvRiderHistoryCount).text = total.toString()
        findViewById<TextView>(R.id.tvRiderHistoryEarnings).text = "PHP $lifetimeEarnings"
        findViewById<TextView>(R.id.tvRiderHistoryToday).text = today.toString()
    }

    private inner class RiderOrdersAdapter : RecyclerView.Adapter<RiderOrdersAdapter.VH>() {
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
            holder.id.visibility = View.VISIBLE
            holder.status.visibility = View.VISIBLE
            holder.id.text = order.id
            holder.status.text = order.status.wire.replace('_', ' ').replaceFirstChar { it.uppercase() }
            val (bg, fg) = statusColors(order.status)
            holder.status.setBackgroundColor(bg)
            holder.status.setTextColor(fg)
            holder.merchant.text = "From: ${order.merchantName}"
            holder.destination.text = "To: ${order.customerName} · ${order.contactPhone}\n${order.deliveryAddress} (${order.deliveryArea})"
            val itemSummary = order.items.joinToString(", ") { "${it.qty}× ${it.name}" }

            holder.summary.text = if (mode == Mode.HISTORY) {
                val df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                "$itemSummary · PHP ${order.totalPhp}\nDelivered ${df.format(Date(order.updatedAtMillis))}"
            } else {
                "$itemSummary · PHP ${order.totalPhp}"
            }

            when (mode) {
                Mode.AVAILABLE -> {
                    holder.action.visibility = View.VISIBLE
                    holder.action.text = getString(R.string.rider_accept_delivery)
                    holder.action.setOnClickListener {
                        val outcome = OrderRepository.riderAccept(
                            context = this@RiderOrdersActivity,
                            orderId = order.id,
                            callerRiderUsername = RiderSession.getRiderUsername(this@RiderOrdersActivity),
                        )
                        when (outcome) {
                            is Outcome.Ok -> {
                                Toast.makeText(
                                    this@RiderOrdersActivity,
                                    R.string.rider_accept_success,
                                    Toast.LENGTH_LONG,
                                ).show()
                                refresh()
                            }
                            is Outcome.Err -> {
                                Toast.makeText(this@RiderOrdersActivity, outcome.message, Toast.LENGTH_LONG).show()
                                refresh()
                            }
                        }
                    }
                }
                Mode.ASSIGNED -> {
                    holder.action.visibility = View.VISIBLE
                    holder.action.text = getString(R.string.rider_mark_delivered)
                    holder.action.setOnClickListener {
                        val outcome = OrderRepository.riderComplete(
                            context = this@RiderOrdersActivity,
                            orderId = order.id,
                            callerRiderUsername = RiderSession.getRiderUsername(this@RiderOrdersActivity),
                        )
                        when (outcome) {
                            is Outcome.Ok -> {
                                Toast.makeText(
                                    this@RiderOrdersActivity,
                                    R.string.rider_complete_success,
                                    Toast.LENGTH_LONG,
                                ).show()
                                refresh()
                            }
                            is Outcome.Err -> {
                                Toast.makeText(this@RiderOrdersActivity, outcome.message, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
                Mode.HISTORY -> {
                    holder.action.visibility = View.GONE
                    holder.action.setOnClickListener(null)
                }
            }
        }

        override fun getItemCount(): Int = rows.size

        private fun statusColors(status: OrderStatus): Pair<Int, Int> = when (status) {
            OrderStatus.PENDING_MERCHANT -> Color.parseColor("#FFF3E0") to Color.parseColor("#E65100")
            OrderStatus.AWAITING_RIDER -> Color.parseColor("#E3F2FD") to Color.parseColor("#1565C0")
            OrderStatus.ON_THE_WAY -> Color.parseColor("#E8F5E9") to Color.parseColor("#2E7D32")
            OrderStatus.DELIVERED -> Color.parseColor("#ECEFF1") to Color.parseColor("#37474F")
        }
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        private const val POLL_INTERVAL_MS = 5_000L
    }
}
