package com.example.toktokfood

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.DateFormat
import java.util.Date

class AdminAllOrdersActivity : AdminBaseActivity() {

    private lateinit var adapter: AllOrdersAdapter

    override fun contentLayoutId(): Int = R.layout.activity_admin_all_orders

    override fun navigationDestination(): AdminNavDestination = AdminNavDestination.ALL_ORDERS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rv = findViewById<RecyclerView>(R.id.rvAllOrders)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = AllOrdersAdapter()
        rv.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        val rows = OrderRepository.listAll(this)
        adapter.update(rows)
        findViewById<TextView>(R.id.tvAllOrdersEmpty).visibility =
            if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private inner class AllOrdersAdapter : RecyclerView.Adapter<AllOrdersAdapter.VH>() {
        private var rows: List<Order> = emptyList()
        fun update(list: List<Order>) {
            rows = list
            notifyDataSetChanged()
        }

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val id: TextView = view.findViewById(R.id.tvAllOrderId)
            val status: TextView = view.findViewById(R.id.tvAllOrderStatus)
            val details: TextView = view.findViewById(R.id.tvAllOrderDetails)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_admin_all_order, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val o = rows[position]
            val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            holder.id.text = o.id
            holder.status.text = o.status.wire.replace('_', ' ').replaceFirstChar { it.uppercase() }
            val (bg, fg) = when (o.status) {
                OrderStatus.PENDING_MERCHANT -> Color.parseColor("#FFF3E0") to Color.parseColor("#E65100")
                OrderStatus.AWAITING_RIDER -> Color.parseColor("#E3F2FD") to Color.parseColor("#1565C0")
                OrderStatus.ON_THE_WAY -> Color.parseColor("#E8F5E9") to Color.parseColor("#2E7D32")
                OrderStatus.DELIVERED -> Color.parseColor("#ECEFF1") to Color.parseColor("#37474F")
            }
            holder.status.setBackgroundColor(bg)
            holder.status.setTextColor(fg)
            val rider = o.assignedRiderUsername?.let { "@$it" } ?: "—"
            holder.details.text = buildString {
                append("${df.format(Date(o.createdAtMillis))} · PHP ${o.totalPhp}\n")
                append("Merchant @${o.merchantUsername} → ${o.customerName}\n")
                append("${o.deliveryAddress} (${o.deliveryArea})\n")
                append("Rider: $rider")
            }
        }

        override fun getItemCount(): Int = rows.size
    }
}
