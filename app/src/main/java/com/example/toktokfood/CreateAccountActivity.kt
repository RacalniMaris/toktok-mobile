package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.toktokfood.firebase.FirebaseUserProfileSync
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class CreateAccountActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_account)

        findViewById<TextView>(R.id.tvSignInInstead).setOnClickListener { finish() }

        val etName = findViewById<EditText>(R.id.etRegisterName)
        val etEmail = findViewById<EditText>(R.id.etRegisterEmail)
        val etPassword = findViewById<EditText>(R.id.etRegisterPassword)
        val etConfirm = findViewById<EditText>(R.id.etRegisterConfirmPassword)
        val btnCreate = findViewById<Button>(R.id.btnCreateAccount)

        btnCreate.setOnClickListener {
            val name = etName.text?.toString().orEmpty().trim()
            val email = etEmail.text?.toString().orEmpty().trim()
            val password = etPassword.text?.toString().orEmpty()
            val confirm = etConfirm.text?.toString().orEmpty()
            if (name.isEmpty() || email.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, R.string.auth_fill_all_fields, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!isAllowedGmail(email)) {
                Toast.makeText(this, R.string.auth_err_gmail_only, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password != confirm) {
                Toast.makeText(this, R.string.auth_passwords_mismatch, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.length < 6) {
                Toast.makeText(this, R.string.auth_err_weak_password, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnCreate.isEnabled = false
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (!task.isSuccessful) {
                        btnCreate.isEnabled = true
                        Toast.makeText(
                            this,
                            task.exception.toAuthUserMessage(this),
                            Toast.LENGTH_LONG
                        ).show()
                        return@addOnCompleteListener
                    }
                    val user = auth.currentUser
                    fun completeAndReturnToLogin() {
                        user?.let { FirebaseUserProfileSync.upsert(it, email) }
                        auth.signOut()
                        btnCreate.isEnabled = true
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(EXTRA_REGISTERED_EMAIL, email)
                        )
                        Toast.makeText(
                            this,
                            R.string.auth_account_created_now_sign_in,
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                    }
                    if (user != null && name.isNotEmpty()) {
                        val profile = UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build()
                        user.updateProfile(profile)
                            .addOnCompleteListener { completeAndReturnToLogin() }
                    } else {
                        completeAndReturnToLogin()
                    }
                }
        }
    }

    companion object {
        const val EXTRA_REGISTERED_EMAIL =
            "com.example.toktokfood.EXTRA_REGISTERED_EMAIL"
    }

    private fun isAllowedGmail(email: String): Boolean {
        val normalized = email.trim().lowercase()
        return normalized.endsWith("@gmail.com") && normalized.indexOf('@') == normalized.lastIndexOf('@')
    }
}
