package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

/**
 * Rider application + waiting page.
 *
 * Unapproved riders (no application, Pending, or Rejected) land here from
 * [RiderLoginActivity]. Approved riders are routed straight to the dashboard
 * but may visit here to update their service area.
 */
class RiderApplicationActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!RiderSession.isLoggedIn(this)) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        setContentView(R.layout.activity_rider_application)

        findViewById<TextView>(R.id.btnRiderApplyBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.btnRiderApplyLogout).setOnClickListener {
            RiderSession.logOut(this)
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
            startActivity(
                Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                },
            )
            finish()
        }
        findViewById<TextView>(R.id.btnRiderApplyOpenDashboard).setOnClickListener {
            startActivity(Intent(this, RiderDashboardActivity::class.java))
            finish()
        }

        findViewById<TextView>(R.id.btnRiderSaveServiceArea).setOnClickListener { saveServiceAreaOnly() }
        findViewById<TextView>(R.id.btnRiderSubmitApplication).setOnClickListener { submit() }

        prefillFromLatest()
        bindAuthenticatedEmail()
    }

    override fun onResume() {
        super.onResume()
        renderStatusBanner()
    }

    private fun prefillFromLatest() {
        val username = RiderSession.getRiderUsername(this)
        val latest = RiderApprovalRepository.getLatestForRider(this, username) ?: return
        findViewById<EditText>(R.id.etRiderName).setText(latest.name)
        findViewById<EditText>(R.id.etRiderPhone).setText(latest.phone)
        findViewById<EditText>(R.id.etRiderEmail).setText(latest.email)
        findViewById<EditText>(R.id.etRiderVehicleType).setText(latest.vehicleType)
        findViewById<EditText>(R.id.etRiderPlate).setText(latest.plateNumber)
        findViewById<EditText>(R.id.etRiderColor).setText(latest.vehicleColor)
        findViewById<EditText>(R.id.etRiderServiceArea).setText(latest.serviceArea)
    }

    private fun renderStatusBanner() {
        val banner = findViewById<TextView>(R.id.tvRiderStatusBanner)
        val bannerCard = findViewById<View>(R.id.cardRiderStatusBanner)
        val openDash = findViewById<TextView>(R.id.btnRiderApplyOpenDashboard)
        val saveArea = findViewById<TextView>(R.id.btnRiderSaveServiceArea)
        val submitBtn = findViewById<TextView>(R.id.btnRiderSubmitApplication)

        val username = RiderSession.getRiderUsername(this)
        val latest = RiderApprovalRepository.getLatestForRider(this, username)
        when (latest?.status) {
            null -> {
                bannerCard.visibility = View.GONE
                openDash.visibility = View.GONE
                saveArea.visibility = View.GONE
                submitBtn.text = getString(R.string.rider_apply_submit)
            }
            RiderApprovalStatus.PENDING -> {
                bannerCard.visibility = View.VISIBLE
                banner.text = getString(R.string.rider_apply_status_pending)
                openDash.visibility = View.GONE
                saveArea.visibility = View.VISIBLE
                submitBtn.text = getString(R.string.rider_apply_submit_again)
            }
            RiderApprovalStatus.REJECTED -> {
                bannerCard.visibility = View.VISIBLE
                val note = latest.adminNote.ifBlank { getString(R.string.rider_apply_note_fallback) }
                banner.text = getString(R.string.rider_apply_status_rejected, note)
                openDash.visibility = View.GONE
                saveArea.visibility = View.GONE
                submitBtn.text = getString(R.string.rider_apply_resubmit)
            }
            RiderApprovalStatus.APPROVED -> {
                bannerCard.visibility = View.VISIBLE
                banner.text = getString(R.string.rider_apply_status_approved)
                openDash.visibility = View.VISIBLE
                saveArea.visibility = View.VISIBLE
                submitBtn.text = getString(R.string.rider_apply_update_profile)
            }
        }
    }

    private fun readForm(): RiderApprovalRequest? {
        val name = findViewById<EditText>(R.id.etRiderName).text?.toString().orEmpty().trim()
        val phone = findViewById<EditText>(R.id.etRiderPhone).text?.toString().orEmpty().trim()
        val email = resolveAuthenticatedEmail()
            ?: findViewById<EditText>(R.id.etRiderEmail).text?.toString().orEmpty().trim()
        val vehicleType = findViewById<EditText>(R.id.etRiderVehicleType).text?.toString().orEmpty().trim()
        val plate = findViewById<EditText>(R.id.etRiderPlate).text?.toString().orEmpty().trim()
        val color = findViewById<EditText>(R.id.etRiderColor).text?.toString().orEmpty().trim()
        val area = findViewById<EditText>(R.id.etRiderServiceArea).text?.toString().orEmpty().trim()
        if (name.isEmpty() || phone.isEmpty() || vehicleType.isEmpty() || plate.isEmpty()) {
            Toast.makeText(this, R.string.rider_apply_err_required, Toast.LENGTH_SHORT).show()
            return null
        }
        val username = RiderSession.getRiderUsername(this)
        return RiderApprovalRequest(
            id = RiderApprovalRepository.newId(),
            riderUsername = username,
            name = name,
            phone = phone,
            email = email,
            vehicleType = vehicleType,
            plateNumber = plate,
            vehicleColor = color,
            serviceArea = area,
            status = RiderApprovalStatus.PENDING,
            submittedAtMillis = System.currentTimeMillis(),
            adminNote = "",
        )
    }

    private fun submit() {
        val request = readForm() ?: return
        val username = RiderSession.getRiderUsername(this)
        val previous = RiderApprovalRepository.getLatestForRider(this, username)
        if (previous?.status == RiderApprovalStatus.APPROVED) {
            // Update in place — keep approval intact.
            val updated = previous.copy(
                name = request.name,
                phone = request.phone,
                email = request.email,
                vehicleType = request.vehicleType,
                plateNumber = request.plateNumber,
                vehicleColor = request.vehicleColor,
                serviceArea = request.serviceArea,
            )
            RiderApprovalRepository.updateRequest(this, updated)
            Toast.makeText(this, R.string.rider_apply_toast_profile_updated, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        if (previous?.status == RiderApprovalStatus.PENDING ||
            previous?.status == RiderApprovalStatus.REJECTED
        ) {
            // Replace the existing application row so admin sees one entry per rider.
            val updated = request.copy(
                id = previous.id,
                submittedAtMillis = System.currentTimeMillis(),
            )
            RiderApprovalRepository.updateRequest(this, updated)
        } else {
            RiderApprovalRepository.addRequest(this, request)
        }
        // Stay on the application page so the rider sees the pending banner
        // and can still update their service area. Do NOT navigate back.
        Toast.makeText(this, R.string.rider_apply_toast_pending, Toast.LENGTH_LONG).show()
        renderStatusBanner()
    }

    private fun saveServiceAreaOnly() {
        val area = findViewById<EditText>(R.id.etRiderServiceArea).text?.toString().orEmpty().trim()
        val username = RiderSession.getRiderUsername(this)
        when (val outcome = RiderApprovalRepository.updateServiceArea(this, username, area)) {
            is Outcome.Ok -> Toast.makeText(this, R.string.rider_apply_toast_area_saved, Toast.LENGTH_SHORT).show()
            is Outcome.Err -> Toast.makeText(this, outcome.message, Toast.LENGTH_LONG).show()
        }
    }

    private fun bindAuthenticatedEmail() {
        val authEmail = resolveAuthenticatedEmail() ?: return
        findViewById<EditText>(R.id.etRiderEmail).setText(authEmail)
    }

    private fun resolveAuthenticatedEmail(): String? =
        FirebaseAuth.getInstance().currentUser?.email?.trim()?.takeIf { it.isNotBlank() }
}
