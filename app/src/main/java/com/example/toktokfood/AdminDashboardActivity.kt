package com.example.toktokfood

import android.os.Bundle
import android.widget.Toast
import androidx.cardview.widget.CardView

class AdminDashboardActivity : AdminBaseActivity() {

    override fun contentLayoutId(): Int = R.layout.content_admin_dashboard

    override fun navigationDestination(): AdminNavDestination = AdminNavDestination.DASHBOARD

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val statToast = { Toast.makeText(this, R.string.admin_toast_stat, Toast.LENGTH_SHORT).show() }
        findViewById<CardView>(R.id.cardStatOrders).setOnClickListener { statToast() }
        findViewById<CardView>(R.id.cardStatRevenue).setOnClickListener { statToast() }

        findViewById<CardView>(R.id.cardStatMerchants).setOnClickListener {
            navigateToAdminDestination(AdminNavDestination.MERCHANTS)
        }
        findViewById<CardView>(R.id.cardStatAlerts).setOnClickListener {
            navigateToAdminDestination(AdminNavDestination.RIDERS)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshApprovalCounts()
    }

    private fun refreshApprovalCounts() {
        val merchantPending = MerchantApprovalRepository.pendingCount(this)
        val riderPending = RiderApprovalRepository.pendingCount(this)

        findViewById<android.widget.TextView>(R.id.tvAdminStatMerchantsValue).text =
            merchantPending.toString()
        findViewById<android.widget.TextView>(R.id.tvAdminStatMerchantsHint).text =
            if (merchantPending == 1) "1 pending review" else "$merchantPending pending reviews"

        findViewById<android.widget.TextView>(R.id.tvAdminStatAlertsValue).text =
            riderPending.toString()
        findViewById<android.widget.TextView>(R.id.tvAdminStatAlertsHint).text =
            if (riderPending == 1) "1 rider to approve" else "$riderPending riders to approve"
    }
}
