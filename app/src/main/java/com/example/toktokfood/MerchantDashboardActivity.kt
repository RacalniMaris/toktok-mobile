package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import coil.load
import coil.transform.RoundedCornersTransformation
import java.io.File
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class MerchantDashboardActivity : MerchantBaseActivity() {

    override fun contentLayoutId(): Int = R.layout.content_merchant_dashboard

    override fun navigationDestination(): MerchantNavDestination = MerchantNavDestination.DASHBOARD

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        findViewById<TextView>(R.id.btnMerchantOpenApprovalForm).setOnClickListener {
            startActivity(Intent(this, MerchantSubmitApprovalActivity::class.java))
        }

        val statToast = { Toast.makeText(this, R.string.merchant_toast_stat, Toast.LENGTH_SHORT).show() }
        findViewById<CardView>(R.id.cardMerchantStatPending).setOnClickListener { statToast() }
        findViewById<CardView>(R.id.cardMerchantStatSales).setOnClickListener { statToast() }
        findViewById<CardView>(R.id.cardMerchantStatRating).setOnClickListener { statToast() }
        findViewById<CardView>(R.id.cardMerchantStatPrep).setOnClickListener { statToast() }
    }

    override fun onResume() {
        super.onResume()
        val username = MerchantSession.getMerchantAccountId(this)
        if (!MerchantApprovalRepository.canMerchantSell(this, username)) {
            startActivity(Intent(this, MerchantSubmitApprovalActivity::class.java))
            finish()
            return
        }

        val latest = MerchantApprovalRepository.getLatestForMerchant(this, username)
        findViewById<TextView>(R.id.tvMerchantApprovalStatus).text =
            getString(R.string.merchant_approval_status_approved)

        val heroName = findViewById<TextView>(R.id.tvMerchantHeroStoreName)
        heroName.text = latest?.merchantName?.takeIf { it.isNotBlank() }
            ?: getString(R.string.merchant_hero_store_name)

        val heroLogo = findViewById<ImageView>(R.id.ivMerchantHeroLogo)
        val radius = 12f * resources.displayMetrics.density
        val logoFile = latest?.logoFilePath?.takeIf { it.isNotBlank() }?.let { File(it) }
        if (logoFile != null && logoFile.isFile) {
            heroLogo.load(logoFile) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
                transformations(RoundedCornersTransformation(radius))
            }
        } else {
            heroLogo.setImageResource(R.drawable.ic_food)
        }

        val pendingCount = OrderRepository.listForMerchant(this, username)
            .count { it.status == OrderStatus.PENDING_MERCHANT }
        findViewById<TextView>(R.id.tvMerchantStatPendingValue).text = pendingCount.toString()

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfDayMillis = calendar.timeInMillis

        val todayDelivered = OrderRepository.listForMerchant(this, username)
            .filter { it.status == OrderStatus.DELIVERED && it.updatedAtMillis >= startOfDayMillis }
        val salesToday = todayDelivered.sumOf { it.totalPhp }
        val php = NumberFormat.getCurrencyInstance(Locale("en", "PH"))

        findViewById<TextView>(R.id.tvMerchantStatSalesValue).text = php.format(salesToday)
        findViewById<TextView>(R.id.tvMerchantStatSalesHint).text =
            if (todayDelivered.size == 1) "1 delivered today" else "${todayDelivered.size} delivered today"
    }
}
