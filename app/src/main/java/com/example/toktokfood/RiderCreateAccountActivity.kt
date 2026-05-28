package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class RiderCreateAccountActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rider_create_account)

        findViewById<TextView>(R.id.tvRiderCreateBack).setOnClickListener { finish() }

        val etUser = findViewById<EditText>(R.id.etRiderCreateUsername)
        val etPass = findViewById<EditText>(R.id.etRiderCreatePassword)
        val etConfirm = findViewById<EditText>(R.id.etRiderCreateConfirmPassword)
        val btn = findViewById<Button>(R.id.btnRiderCreateAccount)

        btn.setOnClickListener {
            val user = etUser.text?.toString().orEmpty().trim()
            val pass = etPass.text?.toString().orEmpty()
            val confirm = etConfirm.text?.toString().orEmpty()
            if (user.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, R.string.auth_fill_all_fields, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (pass != confirm) {
                Toast.makeText(this, R.string.auth_passwords_mismatch, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val result = RiderAccountRepository.register(this, user, pass)
            val msg = when (result) {
                RiderRegisterResult.SUCCESS -> {
                    UserDirectory.assignRole(this, user, UserRole.RIDER)
                    setResult(
                        RESULT_OK,
                        Intent().putExtra(EXTRA_RIDER_USERNAME, user),
                    )
                    Toast.makeText(this, R.string.rider_create_success, Toast.LENGTH_LONG).show()
                    finish()
                    return@setOnClickListener
                }
                RiderRegisterResult.USERNAME_TOO_SHORT ->
                    R.string.rider_create_err_username_short
                RiderRegisterResult.USERNAME_INVALID ->
                    R.string.rider_create_err_username_invalid
                RiderRegisterResult.PASSWORD_TOO_SHORT ->
                    R.string.auth_err_weak_password
                RiderRegisterResult.USERNAME_TAKEN ->
                    R.string.rider_create_err_username_taken
            }
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        const val EXTRA_RIDER_USERNAME = "com.example.toktokfood.EXTRA_RIDER_USERNAME"
    }
}
