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

/**
 * Incoming orders for the signed-in merchant.
 *
 *  - Lets the merchant confirm a new (pending_merchant) order, moving it to
 *    awaiting_rider so nearby riders can accept.
 *  - Polls [OrderRepository] every [POLL_INTERVAL_MS] so the merchant sees a
 *    rider accept and mark-delivered without a manual refresh.
 */
class MerchantOrdersActivity : MerchantBaseActivity() {

    private lateinit var adapter: OrdersAdapter

    private val pollHandler = Handler(Looper.getMainLooper())
    private val pollRunnable = object : Runnable {
        override fun run() {
            refresh()
            pollHandler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun contentLayoutId(): Int = R.layout.activity_merchant_orders

    override fun navigationDestination(): MerchantNavDestination = MerchantNavDestination.ORDERS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rv = findViewById<RecyclerView>(R.id.rvMerchantOrders)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = OrdersAdapter()
        rv.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        val username = MerchantSession.getMerchantAccountId(this)
        if (!MerchantApprovalRepository.canMerchantSell(this, username)) {
            Toast.makeText(this, R.string.merchant_toast_need_approval, Toast.LENGTH_LONG).show()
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

    private fun refresh() {
        val username = MerchantSession.getMerchantAccountId(this)
        val list = OrderRepository.listForMerchant(this, username)
        adapter.update(list)
        findViewById<TextView>(R.id.tvOrdersEmpty).visibility =
            if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private inner class OrdersAdapter : RecyclerView.Adapter<OrdersAdapter.VH>() {
        private var rows: List<Order> = emptyList()
        fun update(list: List<Order>) {
            rows = list
            notifyDataSetChanged()
        }

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val tvOrderId: TextView = view.findViewById(R.id.tvOrderRowId)
            val tvOrderStatus: TextView = view.findViewById(R.id.tvOrderRowStatus)
            val tvOrderCustomer: TextView = view.findViewById(R.id.tvOrderRowCustomer)
            val tvOrderItems: TextView = view.findViewById(R.id.tvOrderRowItems)
            val tvOrderTotal: TextView = view.findViewById(R.id.tvOrderRowTotal)
            val btnConfirm: TextView = view.findViewById(R.id.btnOrderRowConfirm)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_merchant_order, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val order = rows[position]
            holder.tvOrderId.text = order.id
            holder.tvOrderStatus.text = statusLabel(order)
            val rider = order.assignedRiderUsername?.takeIf { it.isNotBlank() }
            holder.tvOrderCustomer.text = if (rider != null) {
                "${order.customerName} · ${order.contactPhone} · Rider @$rider"
            } else {
                "${order.customerName} · ${order.contactPhone}"
            }
            holder.tvOrderItems.text = order.items.joinToString { "${it.qty}× ${it.name}" }
            holder.tvOrderTotal.text = "PHP ${order.totalPhp}"

            val canConfirm = order.status == OrderStatus.PENDING_MERCHANT
            holder.btnConfirm.visibility = if (canConfirm) View.VISIBLE else View.GONE
            holder.btnConfirm.setOnClickListener {
                when (val res = OrderRepository.merchantConfirm(
                    this@MerchantOrdersActivity,
                    order.id,
                    MerchantSession.getMerchantAccountId(this@MerchantOrdersActivity),
                )) {
                    is Outcome.Ok -> {
                        val msg = getString(
                            R.string.merchant_order_confirmed_nearby,
                            res.value.nearbyRiderCount,
                        )
                        Toast.makeText(this@MerchantOrdersActivity, msg, Toast.LENGTH_LONG).show()
                        refresh()
                    }
                    is Outcome.Err -> {
                        Toast.makeText(this@MerchantOrdersActivity, res.message, Toast.LENGTH_LONG).show()
                    }
                }
            }

            holder.tvOrderStatus.setTextColor(statusColor(order.status))
        }

        override fun getItemCount(): Int = rows.size

        private fun statusLabel(order: Order): String = when (order.status) {
            OrderStatus.PENDING_MERCHANT -> "Awaiting your confirmation"
            OrderStatus.AWAITING_RIDER -> "Notifying nearby riders…"
            OrderStatus.ON_THE_WAY -> "Rider picked up · on the way"
            OrderStatus.DELIVERED -> "Delivered"
        }

        private fun statusColor(status: OrderStatus): Int = when (status) {
            OrderStatus.PENDING_MERCHANT -> Color.parseColor("#F9A825")
            OrderStatus.AWAITING_RIDER -> Color.parseColor("#FF7A1A")
            OrderStatus.ON_THE_WAY -> Color.parseColor("#1976D2")
            OrderStatus.DELIVERED -> Color.parseColor("#2E7D32")
        }
    }

    companion object {
        private const val POLL_INTERVAL_MS = 5_000L
    }
}
