package com.example.toktokfood

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Admin dispatch fallback. Lists every order currently AWAITING_RIDER and
 * lets the admin manually assign any approved rider to it.
 */
class AdminDispatchActivity : AdminBaseActivity() {

    private lateinit var adapter: DispatchAdapter
    private var approvedRiders: List<RiderApprovalRequest> = emptyList()

    override fun contentLayoutId(): Int = R.layout.activity_admin_dispatch

    override fun navigationDestination(): AdminNavDestination = AdminNavDestination.DISPATCH

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rv = findViewById<RecyclerView>(R.id.rvAdminDispatch)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = DispatchAdapter()
        rv.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        approvedRiders = RiderApprovalRepository.approvedRiders(this)
        val orders = OrderRepository.listAwaitingRider(this)
        adapter.update(orders)
        findViewById<TextView>(R.id.tvAdminDispatchEmpty).visibility =
            if (orders.isEmpty()) View.VISIBLE else View.GONE
    }

    private inner class DispatchAdapter : RecyclerView.Adapter<DispatchAdapter.VH>() {
        private var rows: List<Order> = emptyList()
        fun update(list: List<Order>) {
            rows = list
            notifyDataSetChanged()
        }

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val id: TextView = view.findViewById(R.id.tvDispatchOrderId)
            val summary: TextView = view.findViewById(R.id.tvDispatchOrderSummary)
            val spinner: Spinner = view.findViewById(R.id.spinnerDispatchRider)
            val assign: TextView = view.findViewById(R.id.btnDispatchAssign)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_admin_dispatch_order, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val order = rows[position]
            holder.id.text = order.id
            holder.summary.text = buildString {
                append("From ${order.merchantName} (@${order.merchantUsername})\n")
                append("To ${order.customerName} · ${order.deliveryAddress} (${order.deliveryArea})\n")
                append("Total PHP ${order.totalPhp}")
            }

            if (approvedRiders.isEmpty()) {
                holder.assign.isEnabled = false
                holder.assign.alpha = 0.5f
                holder.assign.text = "No approved riders"
                holder.spinner.adapter = ArrayAdapter(
                    this@AdminDispatchActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    listOf("(no approved riders yet)"),
                )
                holder.assign.setOnClickListener(null)
                return
            }

            val labels = approvedRiders.map { rider ->
                val area = rider.serviceArea.ifBlank { "no area" }
                "${rider.name.ifBlank { rider.riderUsername }} · @${rider.riderUsername} · $area"
            }
            holder.spinner.adapter = ArrayAdapter(
                this@AdminDispatchActivity,
                android.R.layout.simple_spinner_dropdown_item,
                labels,
            )
            holder.assign.isEnabled = true
            holder.assign.alpha = 1.0f
            holder.assign.text = "Assign rider"
            holder.assign.setOnClickListener {
                val idx = holder.spinner.selectedItemPosition.coerceIn(0, approvedRiders.lastIndex)
                val selected = approvedRiders[idx]
                val outcome = OrderRepository.adminAssignRider(
                    context = this@AdminDispatchActivity,
                    orderId = order.id,
                    riderUsername = selected.riderUsername,
                )
                when (outcome) {
                    is Outcome.Ok -> {
                        Toast.makeText(
                            this@AdminDispatchActivity,
                            "Assigned to @${selected.riderUsername}. Order is on the way.",
                            Toast.LENGTH_LONG,
                        ).show()
                        onResume()
                    }
                    is Outcome.Err -> {
                        Toast.makeText(this@AdminDispatchActivity, outcome.message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        override fun getItemCount(): Int = rows.size
    }
}
