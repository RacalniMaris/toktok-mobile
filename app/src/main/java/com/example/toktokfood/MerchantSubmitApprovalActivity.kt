package com.example.toktokfood

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.google.firebase.auth.FirebaseAuth
import java.io.File

/**
 * Merchant application page.
 *
 * Doubles as the "waiting" page per the spec: while a merchant is unapproved
 * (no application, Pending, or Rejected) the login routes them here. A status
 * banner shows their current state. Once approved they're routed to the
 * dashboard instead.
 */
class MerchantSubmitApprovalActivity : AppCompatActivity() {

    private lateinit var containerRows: LinearLayout
    private lateinit var ivLogo: ImageView
    private var pickedLogoUri: Uri? = null
    private var rowAwaitingItemImage: View? = null

    private val pickLogo = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pickedLogoUri = uri
            ivLogo.load(uri) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
            }
        }
    }

    private val pickItemImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val row = rowAwaitingItemImage ?: return@registerForActivityResult
        val iv = row.findViewById<ImageView>(R.id.ivItemImagePick)
        if (uri != null) {
            iv.tag = uri
            iv.load(uri) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
            }
        }
        rowAwaitingItemImage = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!MerchantSession.isLoggedIn(this)) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        setContentView(R.layout.activity_merchant_submit_approval)

        ivLogo = findViewById(R.id.ivMerchantLogoPick)
        containerRows = findViewById(R.id.containerMenuItemRows)

        findViewById<TextView>(R.id.btnSubmitApprovalBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.btnApprovalLogout).setOnClickListener {
            MerchantSession.logOut(this)
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
            startActivity(
                Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                },
            )
            finish()
        }
        findViewById<TextView>(R.id.btnApprovalOpenDashboard).setOnClickListener {
            startActivity(Intent(this, MerchantDashboardActivity::class.java))
            finish()
        }
        ivLogo.setOnClickListener { pickLogo.launch("image/*") }

        findViewById<TextView>(R.id.btnAddMenuItemRow).setOnClickListener { addItemRow() }
        findViewById<TextView>(R.id.btnSubmitApproval).setOnClickListener { submit() }

        // Pre-fill latest application's text fields so the merchant doesn't
        // have to retype everything when re-submitting after a rejection.
        val username = MerchantSession.getMerchantAccountId(this)
        val latest = MerchantApprovalRepository.getLatestForMerchant(this, username)
        if (latest != null) {
            findViewById<EditText>(R.id.etMerchantStoreName).setText(latest.merchantName)
            findViewById<EditText>(R.id.etMerchantPartnershipType).setText(latest.partnershipType)
            findViewById<EditText>(R.id.etMerchantContactName).setText(latest.contactName)
            findViewById<EditText>(R.id.etMerchantContactPhone).setText(latest.contactPhone)
            findViewById<EditText>(R.id.etMerchantContactEmail).setText(latest.contactEmail)
            findViewById<EditText>(R.id.etMerchantCity).setText(latest.city)
            findViewById<EditText>(R.id.etMerchantAddress).setText(latest.address)
            findViewById<EditText>(R.id.etMerchantNumOutlets).setText(latest.numOutlets.toString())
            findViewById<EditText>(R.id.etMerchantDeliveryArea).setText(latest.deliveryArea)
            val logoFile = File(latest.logoFilePath)
            if (logoFile.exists()) {
                ivLogo.load(logoFile) {
                    crossfade(true)
                    placeholder(R.drawable.ic_food)
                    error(R.drawable.ic_food)
                }
            }
        }
        if (containerRows.childCount == 0) {
            addItemRow()
        }
        bindAuthenticatedEmail()
    }

    override fun onResume() {
        super.onResume()
        renderStatusBanner()
    }

    /** Show "Pending review", "Rejected — reason", or "Approved → open dashboard". */
    private fun renderStatusBanner() {
        val banner = findViewById<TextView>(R.id.tvApprovalStatusBanner)
        val bannerCard = findViewById<View>(R.id.cardApprovalStatusBanner)
        val openDash = findViewById<TextView>(R.id.btnApprovalOpenDashboard)
        val submitBtn = findViewById<TextView>(R.id.btnSubmitApproval)

        val username = MerchantSession.getMerchantAccountId(this)
        val latest = MerchantApprovalRepository.getLatestForMerchant(this, username)
        when (latest?.status) {
            null -> {
                bannerCard.visibility = View.GONE
                openDash.visibility = View.GONE
                submitBtn.text = getString(R.string.merchant_submit_send)
            }
            MerchantApprovalStatus.PENDING -> {
                bannerCard.visibility = View.VISIBLE
                banner.text = "Pending admin review. You cannot use the dashboard yet."
                openDash.visibility = View.GONE
                submitBtn.text = "Submit again (replaces current)"
            }
            MerchantApprovalStatus.REJECTED -> {
                bannerCard.visibility = View.VISIBLE
                val note = latest.adminNote.ifBlank { "(no note)" }
                banner.text = "Application rejected. Admin note: $note\nUpdate your details and submit again."
                openDash.visibility = View.GONE
                submitBtn.text = "Re-submit application"
            }
            MerchantApprovalStatus.APPROVED -> {
                bannerCard.visibility = View.VISIBLE
                banner.text = "Your store is approved. Customers can find you in Food delivery."
                openDash.visibility = View.VISIBLE
                submitBtn.text = "Submit updated info"
            }
        }
    }

    private fun addItemRow() {
        val row = LayoutInflater.from(this).inflate(R.layout.item_merchant_submit_item_row, containerRows, false)
        row.findViewById<TextView>(R.id.btnRemoveItemRow).setOnClickListener {
            containerRows.removeView(row)
        }
        val openPicker = {
            rowAwaitingItemImage = row
            pickItemImage.launch("image/*")
        }
        row.findViewById<FrameLayout>(R.id.flItemImagePick).setOnClickListener { openPicker() }
        row.findViewById<ImageView>(R.id.ivItemImagePick).setOnClickListener { openPicker() }
        containerRows.addView(row)
    }

    private data class PendingMenuRow(
        val name: String,
        val description: String,
        val pricePhp: Int,
        val imageUri: Uri,
    )

    private fun submit() {
        val storeName = findViewById<EditText>(R.id.etMerchantStoreName).text?.toString().orEmpty().trim()
        if (storeName.isEmpty()) {
            Toast.makeText(this, R.string.merchant_submit_err_name, Toast.LENGTH_SHORT).show()
            return
        }
        val partnershipType = findViewById<EditText>(R.id.etMerchantPartnershipType).text?.toString().orEmpty().trim()
        val contactName = findViewById<EditText>(R.id.etMerchantContactName).text?.toString().orEmpty().trim()
        val contactPhone = findViewById<EditText>(R.id.etMerchantContactPhone).text?.toString().orEmpty().trim()
        val contactEmail = resolveAuthenticatedEmail()
            ?: findViewById<EditText>(R.id.etMerchantContactEmail).text?.toString().orEmpty().trim()
        val city = findViewById<EditText>(R.id.etMerchantCity).text?.toString().orEmpty().trim()
        val address = findViewById<EditText>(R.id.etMerchantAddress).text?.toString().orEmpty().trim()
        val outletsRaw = findViewById<EditText>(R.id.etMerchantNumOutlets).text?.toString().orEmpty().trim()
        val outlets = outletsRaw.toIntOrNull() ?: 1
        val deliveryArea = findViewById<EditText>(R.id.etMerchantDeliveryArea).text?.toString().orEmpty().trim()

        if (contactName.isEmpty() || contactPhone.isEmpty() || city.isEmpty() || address.isEmpty()) {
            Toast.makeText(this, "Fill in contact, city, and address fields.", Toast.LENGTH_SHORT).show()
            return
        }

        val username = MerchantSession.getMerchantAccountId(this)
        val previous = MerchantApprovalRepository.getLatestForMerchant(this, username)

        // Logo is only mandatory on the very first submission.
        if (pickedLogoUri == null && previous == null) {
            Toast.makeText(this, R.string.merchant_submit_err_logo, Toast.LENGTH_SHORT).show()
            return
        }

        val pendingRows = mutableListOf<PendingMenuRow>()
        for (i in 0 until containerRows.childCount) {
            val row = containerRows.getChildAt(i)
            val name = row.findViewById<EditText>(R.id.etItemName).text?.toString().orEmpty().trim()
            val desc = row.findViewById<EditText>(R.id.etItemDescription).text?.toString().orEmpty().trim()
            val priceRaw = row.findViewById<EditText>(R.id.etItemPrice).text?.toString().orEmpty().trim()
            val imageUri = row.findViewById<ImageView>(R.id.ivItemImagePick).tag as? Uri
            // Skip blank rows entirely.
            if (name.isEmpty() && priceRaw.isEmpty() && imageUri == null) continue
            if (name.isEmpty()) {
                Toast.makeText(this, R.string.merchant_submit_err_item_name, Toast.LENGTH_SHORT).show()
                return
            }
            val price = priceRaw.toIntOrNull() ?: -1
            if (price < 0) {
                Toast.makeText(this, R.string.merchant_submit_err_item_price, Toast.LENGTH_SHORT).show()
                return
            }
            if (imageUri == null) {
                Toast.makeText(this, R.string.merchant_submit_err_item_image, Toast.LENGTH_SHORT).show()
                return
            }
            pendingRows.add(PendingMenuRow(name, desc, price, imageUri))
        }

        if (previous?.status == MerchantApprovalStatus.APPROVED) {
            // Re-submission while approved updates the merchant's profile in
            // place; we don't reset their approved status. The dashboard
            // remains unlocked.
            val updated = previous.copy(
                merchantName = storeName,
                partnershipType = partnershipType,
                contactName = contactName,
                contactPhone = contactPhone,
                contactEmail = contactEmail,
                city = city,
                address = address,
                numOutlets = outlets,
                deliveryArea = deliveryArea,
                logoFilePath = pickedLogoUri?.let { copyLogoFile(previous.id, it) } ?: previous.logoFilePath,
            )
            MerchantApprovalRepository.updateRequest(this, updated)
            Toast.makeText(this, "Profile updated.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val id = MerchantApprovalRepository.newId()
        val logoPath = pickedLogoUri?.let { copyLogoFile(id, it) }
            ?: previous?.logoFilePath
            ?: ""

        val items = pendingRows.mapIndexed { index, p ->
            val path = copyStreamToFile(
                File(filesDir, "merchant_item_images").apply { mkdirs() },
                "${id}_$index.jpg",
                p.imageUri,
            )
            MerchantMenuItemDraft(
                name = p.name,
                description = p.description,
                pricePhp = p.pricePhp,
                imageFilePath = path,
            )
        }

        val request = MerchantApprovalRequest(
            id = id,
            merchantAccountId = username,
            merchantName = storeName,
            logoFilePath = logoPath,
            items = items,
            status = MerchantApprovalStatus.PENDING,
            submittedAtMillis = System.currentTimeMillis(),
            adminNote = "",
            partnershipType = partnershipType,
            contactName = contactName,
            contactPhone = contactPhone,
            contactEmail = contactEmail,
            city = city,
            address = address,
            numOutlets = outlets,
            deliveryArea = deliveryArea,
        )
        MerchantApprovalRepository.addRequest(this, request)
        // Stay on the application page so the merchant can see the pending
        // status banner and re-edit if needed. Do NOT navigate back.
        pickedLogoUri = null
        Toast.makeText(this, "Submission is pending admin review.", Toast.LENGTH_LONG).show()
        renderStatusBanner()
    }

    private fun copyLogoFile(id: String, source: Uri): String =
        copyStreamToFile(File(filesDir, "merchant_logos").apply { mkdirs() }, "$id.jpg", source)

    private fun bindAuthenticatedEmail() {
        val authEmail = resolveAuthenticatedEmail() ?: return
        findViewById<EditText>(R.id.etMerchantContactEmail).setText(authEmail)
    }

    private fun resolveAuthenticatedEmail(): String? =
        FirebaseAuth.getInstance().currentUser?.email?.trim()?.takeIf { it.isNotBlank() }

    private fun copyStreamToFile(dir: File, fileName: String, source: Uri): String {
        val outFile = File(dir, fileName)
        contentResolver.openInputStream(source)?.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        }
        return outFile.absolutePath
    }
}
