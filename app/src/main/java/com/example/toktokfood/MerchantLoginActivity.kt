package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MerchantLoginActivity : AppCompatActivity() {

    private val openCreateAccount = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val username = result.data?.getStringExtra(MerchantCreateAccountActivity.EXTRA_MERCHANT_USERNAME)
            ?: return@registerForActivityResult
        findViewById<EditText>(R.id.etMerchantUsername).setText(username)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (MerchantSession.isLoggedIn(this)) {
            goAfterLogin(MerchantSession.getMerchantAccountId(this))
            return
        }
        setContentView(R.layout.activity_merchant_login)

        val etUser = findViewById<EditText>(R.id.etMerchantUsername)
        val etPass = findViewById<EditText>(R.id.etMerchantPassword)
        val btn = findViewById<Button>(R.id.btnMerchantSignIn)
        findViewById<TextView>(R.id.tvMerchantBackCustomer).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvMerchantCreateAccount).setOnClickListener {
            openCreateAccount.launch(Intent(this, MerchantCreateAccountActivity::class.java))
        }

        btn.setOnClickListener {
            val user = etUser.text?.toString().orEmpty().trim()
            val pass = etPass.text?.toString().orEmpty()
            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, R.string.auth_fill_all_fields, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val canonical = MerchantAccountRepository.verify(this, user, pass)
            if (canonical != null) {
                MerchantSession.logIn(this, canonical)
                UserDirectory.assignRole(this, canonical, UserRole.MERCHANT)
                goAfterLogin(canonical)
            } else {
                Toast.makeText(this, R.string.merchant_invalid_credentials, Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Route per the spec: Approved → dashboard; otherwise (no application,
     * pending, or rejected) → the application page where they can submit
     * (or read their status banner).
     */
    private fun goAfterLogin(username: String) {
        val approved = MerchantApprovalRepository.canMerchantSell(this, username)
        val target = if (approved) {
            MerchantDashboardActivity::class.java
        } else {
            MerchantSubmitApprovalActivity::class.java
        }
        startActivity(Intent(this, target))
        finish()
    }
}
