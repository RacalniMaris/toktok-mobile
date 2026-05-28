package com.example.toktokfood

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.DateFormat
import java.util.Date

class AdminRiderRequestDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AdminSession.isLoggedIn(this)) {
            startActivity(Intent(this, AdminLoginActivity::class.java))
            finish()
            return
        }
        setContentView(R.layout.activity_admin_rider_request_detail)

        val id = intent.getStringExtra(EXTRA_REQUEST_ID) ?: run { finish(); return }
        val req = RiderApprovalRepository.getRequestById(this, id) ?: run {
            Toast.makeText(this, "Application not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        findViewById<TextView>(R.id.btnRiderDetailBack).setOnClickListener { finish() }

        findViewById<TextView>(R.id.tvRiderDetailStatus).text = "Status: ${
            when (req.status) {
                RiderApprovalStatus.PENDING -> "Pending"
                RiderApprovalStatus.APPROVED -> "Approved"
                RiderApprovalStatus.REJECTED -> "Rejected"
            }
        }"

        val df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        findViewById<TextView>(R.id.tvRiderDetailContent).text = buildString {
            append("Submitted: ${df.format(Date(req.submittedAtMillis))}\n\n")
            append("Username: @${req.riderUsername}\n")
            append("Name: ${req.name.ifBlank { "—" }}\n")
            append("Phone: ${req.phone.ifBlank { "—" }}\n")
            if (req.email.isNotBlank()) append("Email: ${req.email}\n")
            append("Vehicle: ${req.vehicleType.ifBlank { "—" }} (${req.vehicleColor.ifBlank { "—" }})\n")
            append("Plate: ${req.plateNumber.ifBlank { "—" }}\n")
            append("Service area: ${req.serviceArea.ifBlank { "—" }}\n")
            if (req.adminNote.isNotBlank()) append("\nPrior admin note: ${req.adminNote}")
        }.trim()

        val etNote = findViewById<EditText>(R.id.etRiderAdminNote)
        if (req.adminNote.isNotBlank() && req.status == RiderApprovalStatus.PENDING) {
            etNote.setText(req.adminNote)
        }

        val btnApprove = findViewById<TextView>(R.id.btnRiderApprove)
        val btnReject = findViewById<TextView>(R.id.btnRiderReject)
        val btnDelete = findViewById<TextView>(R.id.btnRiderDelete)

        btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete this rider application?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ ->
                    RiderApprovalRepository.deleteRequest(this, req.id)
                    Toast.makeText(this, "Application deleted.", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .show()
        }

        if (req.status != RiderApprovalStatus.PENDING) {
            btnApprove.isEnabled = false
            btnReject.isEnabled = false
            btnApprove.alpha = 0.45f
            btnReject.alpha = 0.45f
            etNote.isEnabled = false
            return
        }

        btnApprove.setOnClickListener {
            val note = etNote.text?.toString().orEmpty().trim()
            RiderApprovalRepository.updateRequest(
                this,
                req.copy(status = RiderApprovalStatus.APPROVED, adminNote = note),
            )
            Toast.makeText(this, "Rider approved.", Toast.LENGTH_SHORT).show()
            finish()
        }

        btnReject.setOnClickListener {
            val note = etNote.text?.toString().orEmpty().trim()
            if (note.isEmpty()) {
                Toast.makeText(this, "Add a short note so the rider knows what to fix.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            RiderApprovalRepository.updateRequest(
                this,
                req.copy(status = RiderApprovalStatus.REJECTED, adminNote = note),
            )
            Toast.makeText(this, "Rider rejected.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    companion object {
        const val EXTRA_REQUEST_ID = "extra_rider_request_id"
    }
}
