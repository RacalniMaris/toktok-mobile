package com.example.toktokfood

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.DateFormat
import java.util.Date

class AdminMerchantRequestsAdapter(
    private var items: List<MerchantApprovalRequest>,
    private val onClick: (MerchantApprovalRequest) -> Unit,
) : RecyclerView.Adapter<AdminMerchantRequestsAdapter.VH>() {

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvRequestMerchantName)
        val tvMeta: TextView = view.findViewById(R.id.tvRequestMeta)
        val tvStatus: TextView = view.findViewById(R.id.tvRequestStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_merchant_request_row, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = items[position]
        holder.tvName.text = r.merchantName
        val df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        holder.tvMeta.text = holder.itemView.context.getString(
            R.string.admin_requests_row_meta,
            r.merchantAccountId,
            df.format(Date(r.submittedAtMillis)),
            r.items.size,
        )
        holder.tvStatus.text = when (r.status) {
            MerchantApprovalStatus.PENDING -> holder.itemView.context.getString(R.string.status_pending)
            MerchantApprovalStatus.APPROVED -> holder.itemView.context.getString(R.string.status_approved)
            MerchantApprovalStatus.REJECTED -> holder.itemView.context.getString(R.string.status_rejected)
        }
        val ctx = holder.itemView.context
        val (bg, fg) = when (r.status) {
            MerchantApprovalStatus.PENDING -> Pair(Color.parseColor("#FFF3E0"), Color.parseColor("#E65100"))
            MerchantApprovalStatus.APPROVED -> Pair(Color.parseColor("#E8F5E9"), Color.parseColor("#2E7D32"))
            MerchantApprovalStatus.REJECTED -> Pair(Color.parseColor("#FFEBEE"), Color.parseColor("#C62828"))
        }
        holder.tvStatus.setBackgroundColor(bg)
        holder.tvStatus.setTextColor(fg)
        holder.itemView.setOnClickListener { onClick(r) }
    }

    override fun getItemCount(): Int = items.size

    fun update(newItems: List<MerchantApprovalRequest>) {
        items = newItems
        notifyDataSetChanged()
    }
}
