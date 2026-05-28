package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.toktokfood.firebase.FirebaseSync

class AdminLoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (AdminSession.isLoggedIn(this)) {
            startActivity(Intent(this, AdminDashboardActivity::class.java))
            finish()
            return
        }
        setContentView(R.layout.activity_admin_login)

        val etUser = findViewById<EditText>(R.id.etAdminUsername)
        val etPass = findViewById<EditText>(R.id.etAdminPassword)
        val btn = findViewById<Button>(R.id.btnAdminSignIn)
        findViewById<TextView>(R.id.tvAdminBackCustomer).setOnClickListener { finish() }

        btn.setOnClickListener {
            val user = etUser.text?.toString().orEmpty().trim()
            val pass = etPass.text?.toString().orEmpty()
            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, R.string.auth_fill_all_fields, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (FirebaseSync.verifyAdmin(user, pass)) {
                AdminSession.setLoggedIn(this, true)
                startActivity(Intent(this, AdminDashboardActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, R.string.admin_invalid_credentials, Toast.LENGTH_LONG).show()
            }
        }
    }
}
