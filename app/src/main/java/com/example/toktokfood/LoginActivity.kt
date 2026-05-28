package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.toktokfood.firebase.FirebaseSync
import com.example.toktokfood.firebase.FirebaseUserProfileSync
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private val openCreateAccount = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val email = result.data?.getStringExtra(CreateAccountActivity.EXTRA_REGISTERED_EMAIL)
            ?: return@registerForActivityResult
        findViewById<EditText>(R.id.etLoginEmail).setText(email)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth.currentUser?.let { user ->
            FirebaseUserProfileSync.upsert(user, user.email)
            routeForEmail(user.email.orEmpty())
            return
        }

        val etEmail = findViewById<EditText>(R.id.etLoginEmail)
        val etPassword = findViewById<EditText>(R.id.etLoginPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvCreateAccount = findViewById<TextView>(R.id.tvCreateAccount)

        btnLogin.setOnClickListener {
            val email = etEmail.text?.toString().orEmpty().trim()
            val password = etPassword.text?.toString().orEmpty()
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, R.string.auth_fill_all_fields, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (FirebaseSync.verifyAdmin(email, password)) {
                AdminSession.setLoggedIn(this, true)
                startActivity(
                    Intent(this, AdminDashboardActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    },
                )
                finish()
                return@setOnClickListener
            }
            if (!isAllowedGmail(email)) {
                Toast.makeText(this, R.string.auth_err_gmail_only, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnLogin.isEnabled = false
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    btnLogin.isEnabled = true
                    if (task.isSuccessful) {
                        auth.currentUser?.let { FirebaseUserProfileSync.upsert(it, email) }
                        Toast.makeText(this, R.string.auth_welcome, Toast.LENGTH_SHORT).show()
                        routeForEmail(email)
                    } else {
                        Toast.makeText(
                            this,
                            task.exception.toAuthUserMessage(this),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        tvCreateAccount.setOnClickListener {
            openCreateAccount.launch(Intent(this, CreateAccountActivity::class.java))
        }
    }

    private fun routeForEmail(emailRaw: String) {
        val email = emailRaw.trim()
        val target = when {
            email.contains("merchant", ignoreCase = true) -> {
                MerchantSession.logIn(this, email)
                if (MerchantApprovalRepository.canMerchantSell(this, email)) {
                    MerchantDashboardActivity::class.java
                } else {
                    MerchantSubmitApprovalActivity::class.java
                }
            }
            email.contains("rider", ignoreCase = true) -> {
                RiderSession.logIn(this, email)
                if (RiderApprovalRepository.isApprovedRider(this, email)) {
                    RiderDashboardActivity::class.java
                } else {
                    RiderApplicationActivity::class.java
                }
            }
            else -> HomeActivity::class.java
        }
        startActivity(Intent(this, target).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun isAllowedGmail(email: String): Boolean {
        val normalized = email.trim().lowercase()
        return normalized.endsWith("@gmail.com") && normalized.indexOf('@') == normalized.lastIndexOf('@')
    }
}
