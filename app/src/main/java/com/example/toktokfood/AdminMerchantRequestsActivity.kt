package com.example.toktokfood

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AdminMerchantRequestsActivity : AdminBaseActivity() {

    override fun contentLayoutId(): Int = R.layout.activity_admin_merchant_requests

    override fun navigationDestination(): AdminNavDestination = AdminNavDestination.MERCHANTS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rv = findViewById<RecyclerView>(R.id.rvAdminMerchantRequests)
        rv.layoutManager = LinearLayoutManager(this)

        val adapter = AdminMerchantRequestsAdapter(emptyList()) { req ->
            startActivity(
                Intent(this, AdminMerchantRequestDetailActivity::class.java)
                    .putExtra(AdminMerchantRequestDetailActivity.EXTRA_REQUEST_ID, req.id),
            )
        }
        rv.adapter = adapter

        findViewById<TextView>(R.id.btnAdminRequestsClearAll).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Clear all merchant applications?")
                .setMessage("This removes every merchant application from the queue.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Clear all") { _, _ ->
                    MerchantApprovalRepository.clearAll(this)
                    refresh()
                }
                .show()
        }
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val rv = findViewById<RecyclerView>(R.id.rvAdminMerchantRequests)
        val empty = findViewById<TextView>(R.id.tvAdminRequestsEmpty)
        val list = MerchantApprovalRepository.getAllRequests(this)
        (rv.adapter as? AdminMerchantRequestsAdapter)?.update(list)
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }
}
