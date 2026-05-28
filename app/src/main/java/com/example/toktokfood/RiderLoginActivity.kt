package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class RiderLoginActivity : AppCompatActivity() {

    private val openCreateAccount = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val username = result.data?.getStringExtra(RiderCreateAccountActivity.EXTRA_RIDER_USERNAME)
            ?: return@registerForActivityResult
        findViewById<EditText>(R.id.etRiderUsername).setText(username)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (RiderSession.isLoggedIn(this)) {
            goAfterLogin(RiderSession.getRiderUsername(this))
            return
        }
        setContentView(R.layout.activity_rider_login)

        val etUser = findViewById<EditText>(R.id.etRiderUsername)
        val etPass = findViewById<EditText>(R.id.etRiderPassword)
        val btn = findViewById<Button>(R.id.btnRiderSignIn)
        findViewById<TextView>(R.id.tvRiderBackCustomer).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvRiderCreateAccount)?.setOnClickListener {
            openCreateAccount.launch(Intent(this, RiderCreateAccountActivity::class.java))
        }

        btn.setOnClickListener {
            val user = etUser.text?.toString().orEmpty().trim()
            val pass = etPass.text?.toString().orEmpty()
            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, R.string.auth_fill_all_fields, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val canonical = RiderAccountRepository.verify(this, user, pass)
            if (canonical != null) {
                RiderSession.logIn(this, canonical)
                UserDirectory.assignRole(this, canonical, UserRole.RIDER)
                goAfterLogin(canonical)
            } else {
                Toast.makeText(this, R.string.rider_invalid_credentials, Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Approved → dashboard. Anyone else (no application, pending, rejected)
     * → the rider application / waiting page.
     */
    private fun goAfterLogin(username: String) {
        val approved = RiderApprovalRepository.isApprovedRider(this, username)
        val target = if (approved) {
            RiderDashboardActivity::class.java
        } else {
            RiderApplicationActivity::class.java
        }
        startActivity(Intent(this, target))
        finish()
    }
}
