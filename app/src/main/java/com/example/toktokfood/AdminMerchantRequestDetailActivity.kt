package com.example.toktokfood

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import coil.load
import coil.transform.RoundedCornersTransformation
import java.io.File
import java.text.DateFormat
import java.util.Date

class AdminMerchantRequestDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AdminSession.isLoggedIn(this)) {
            startActivity(Intent(this, AdminLoginActivity::class.java))
            finish()
            return
        }
        setContentView(R.layout.activity_admin_merchant_request_detail)

        val id = intent.getStringExtra(EXTRA_REQUEST_ID) ?: run {
            finish()
            return
        }
        val req = MerchantApprovalRepository.getRequestById(this, id) ?: run {
            Toast.makeText(this, R.string.admin_request_missing, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        findViewById<TextView>(R.id.btnDetailBack).setOnClickListener { finish() }

        val tvStatus = findViewById<TextView>(R.id.tvDetailStatus)
        tvStatus.text = when (req.status) {
            MerchantApprovalStatus.PENDING ->
                getString(R.string.admin_request_status_line, getString(R.string.status_pending))
            MerchantApprovalStatus.APPROVED ->
                getString(R.string.admin_request_status_line, getString(R.string.status_approved))
            MerchantApprovalStatus.REJECTED ->
                getString(R.string.admin_request_status_line, getString(R.string.status_rejected))
        }

        val iv = findViewById<ImageView>(R.id.ivDetailLogo)
        val radiusPx = 12f * resources.displayMetrics.density
        val f = File(req.logoFilePath)
        if (f.exists()) {
            iv.load(f) {
                crossfade(true)
                transformations(RoundedCornersTransformation(radiusPx))
                error(R.drawable.ic_food)
            }
        } else {
            iv.setImageResource(R.drawable.ic_food)
        }

        findViewById<TextView>(R.id.tvDetailAccount).text = req.merchantAccountId
        findViewById<TextView>(R.id.tvDetailStoreName).text = req.merchantName

        val df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        val itemsText = buildString {
            append(getString(R.string.admin_request_submitted, df.format(Date(req.submittedAtMillis))))
            append("\n\n")
            append("Partnership: ${req.partnershipType.ifBlank { "—" }}\n")
            append("Contact: ${req.contactName.ifBlank { "—" }} · ${req.contactPhone.ifBlank { "—" }}\n")
            if (req.contactEmail.isNotBlank()) append("Email: ${req.contactEmail}\n")
            append("City: ${req.city.ifBlank { "—" }}\n")
            append("Address: ${req.address.ifBlank { "—" }}\n")
            append("Outlets: ${req.numOutlets}\n")
            val area = req.deliveryArea.ifBlank { req.city.ifBlank { "—" } }
            append("Delivery area: $area\n")
            if (req.items.isNotEmpty()) {
                append("\nInitial menu (seeded into products on approve):\n")
                req.items.forEachIndexed { index, item ->
                    append("${index + 1}. ${item.name} — PHP ${item.pricePhp}\n")
                    if (item.description.isNotBlank()) {
                        append("   ")
                        append(item.description)
                        append("\n")
                    }
                }
            }
            if (req.adminNote.isNotBlank()) {
                append("\n")
                append(getString(R.string.admin_request_prior_note, req.adminNote))
            }
        }
        findViewById<TextView>(R.id.tvDetailItems).text = itemsText.trim()

        val scrollItemPhotos = findViewById<HorizontalScrollView>(R.id.scrollItemPhotos)
        val llItemPhotos = findViewById<LinearLayout>(R.id.llRequestItemPhotos)
        llItemPhotos.removeAllViews()
        val thumb = (72 * resources.displayMetrics.density).toInt()
        val gap = (8 * resources.displayMetrics.density).toInt()
        req.items.forEach { menuItem ->
            val path = menuItem.imageFilePath.trim()
            if (path.isEmpty()) return@forEach
            val file = File(path)
            if (!file.exists()) return@forEach
            val ivThumb = ImageView(this)
            val lp = LinearLayout.LayoutParams(thumb, thumb)
            lp.marginEnd = gap
            ivThumb.layoutParams = lp
            ivThumb.scaleType = ImageView.ScaleType.CENTER_CROP
            ivThumb.load(file) {
                crossfade(true)
                transformations(RoundedCornersTransformation(8f * resources.displayMetrics.density))
                error(R.drawable.ic_food)
            }
            llItemPhotos.addView(ivThumb)
        }
        scrollItemPhotos.visibility = if (llItemPhotos.childCount > 0) View.VISIBLE else View.GONE

        val etNote = findViewById<EditText>(R.id.etAdminNote)
        if (req.adminNote.isNotBlank() && req.status == MerchantApprovalStatus.PENDING) {
            etNote.setText(req.adminNote)
        }

        val btnApprove = findViewById<TextView>(R.id.btnApprove)
        val btnReject = findViewById<TextView>(R.id.btnReject)
        val btnDelete = findViewById<TextView>(R.id.btnDelete)

        btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete this application?")
                .setMessage("This removes the application from the queue.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ ->
                    MerchantApprovalRepository.deleteRequest(this, req.id)
                    Toast.makeText(this, "Application deleted.", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .show()
        }

        if (req.status != MerchantApprovalStatus.PENDING) {
            btnApprove.isEnabled = false
            btnReject.isEnabled = false
            btnApprove.alpha = 0.45f
            btnReject.alpha = 0.45f
            etNote.isEnabled = false
            return
        }

        btnApprove.setOnClickListener {
            val note = etNote.text?.toString().orEmpty().trim()
            val updated = req.copy(
                status = MerchantApprovalStatus.APPROVED,
                adminNote = note,
            )
            MerchantApprovalRepository.updateRequest(this, updated)
            // Seed the initial menu draft into the merchant's persistent
            // Products table so customers see them immediately.
            MerchantApprovalRepository.seedProductsFromApprovalIfNeeded(this, updated)
            Toast.makeText(this, R.string.admin_request_saved_approved, Toast.LENGTH_SHORT).show()
            finish()
        }

        btnReject.setOnClickListener {
            val note = etNote.text?.toString().orEmpty().trim()
            if (note.isEmpty()) {
                Toast.makeText(this, R.string.admin_request_note_required_reject, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val updated = req.copy(
                status = MerchantApprovalStatus.REJECTED,
                adminNote = note,
            )
            MerchantApprovalRepository.updateRequest(this, updated)
            Toast.makeText(this, R.string.admin_request_saved_rejected, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    companion object {
        const val EXTRA_REQUEST_ID = "extra_request_id"
    }
}
