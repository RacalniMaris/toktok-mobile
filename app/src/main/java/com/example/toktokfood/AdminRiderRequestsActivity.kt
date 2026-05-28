package com.example.toktokfood

import android.app.AlertDialog
import android.content.Intent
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

class AdminRiderRequestsActivity : AdminBaseActivity() {

    private lateinit var adapter: RidersAdapter

    override fun contentLayoutId(): Int = R.layout.activity_admin_rider_requests

    override fun navigationDestination(): AdminNavDestination = AdminNavDestination.RIDERS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        findViewById<TextView>(R.id.btnAdminRiderRequestsClearAll).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Clear all rider applications?")
                .setMessage("This removes every rider application from the queue.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Clear all") { _, _ ->
                    RiderApprovalRepository.clearAll(this)
                    refresh()
                }
                .show()
        }

        val rv = findViewById<RecyclerView>(R.id.rvAdminRiderRequests)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = RidersAdapter()
        rv.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val list = RiderApprovalRepository.getAllRequests(this)
            .sortedWith(
                compareBy<RiderApprovalRequest> {
                    when (it.status) {
                        RiderApprovalStatus.PENDING -> 0
                        RiderApprovalStatus.REJECTED -> 1
                        RiderApprovalStatus.APPROVED -> 2
                    }
                }.thenByDescending { it.submittedAtMillis },
            )
        adapter.update(list)
        findViewById<TextView>(R.id.tvAdminRiderRequestsEmpty).visibility =
            if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private inner class RidersAdapter : RecyclerView.Adapter<RidersAdapter.VH>() {
        private var rows: List<RiderApprovalRequest> = emptyList()
        fun update(list: List<RiderApprovalRequest>) {
            rows = list
            notifyDataSetChanged()
        }

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView = view.findViewById(R.id.tvRiderRequestName)
            val status: TextView = view.findViewById(R.id.tvRiderRequestStatus)
            val meta: TextView = view.findViewById(R.id.tvRiderRequestMeta)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_admin_rider_request, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val r = rows[position]
            holder.name.text = r.name.ifBlank { r.riderUsername }
            val df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            val area = r.serviceArea.ifBlank { "—" }
            holder.meta.text = "@${r.riderUsername} · ${r.vehicleType.ifBlank { "—" }} · area: $area\n${df.format(Date(r.submittedAtMillis))}"
            holder.status.text = when (r.status) {
                RiderApprovalStatus.PENDING -> "Pending"
                RiderApprovalStatus.APPROVED -> "Approved"
                RiderApprovalStatus.REJECTED -> "Rejected"
            }
            val (bg, fg) = when (r.status) {
                RiderApprovalStatus.PENDING -> Color.parseColor("#FFF3E0") to Color.parseColor("#E65100")
                RiderApprovalStatus.APPROVED -> Color.parseColor("#E8F5E9") to Color.parseColor("#2E7D32")
                RiderApprovalStatus.REJECTED -> Color.parseColor("#FFEBEE") to Color.parseColor("#C62828")
            }
            holder.status.setBackgroundColor(bg)
            holder.status.setTextColor(fg)
            holder.itemView.setOnClickListener {
                startActivity(
                    Intent(this@AdminRiderRequestsActivity, AdminRiderRequestDetailActivity::class.java)
                        .putExtra(AdminRiderRequestDetailActivity.EXTRA_REQUEST_ID, r.id),
                )
            }
        }

        override fun getItemCount(): Int = rows.size
    }
}
