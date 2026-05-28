package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MerchantCreateAccountActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_merchant_create_account)

        findViewById<TextView>(R.id.tvMerchantCreateBack).setOnClickListener { finish() }

        val etUser = findViewById<EditText>(R.id.etMerchantCreateUsername)
        val etPass = findViewById<EditText>(R.id.etMerchantCreatePassword)
        val etConfirm = findViewById<EditText>(R.id.etMerchantCreateConfirmPassword)
        val btn = findViewById<Button>(R.id.btnMerchantCreateAccount)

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
            val result = MerchantAccountRepository.register(this, user, pass)
            val msg = when (result) {
                MerchantRegisterResult.SUCCESS -> {
                    setResult(
                        RESULT_OK,
                        Intent().putExtra(EXTRA_MERCHANT_USERNAME, user),
                    )
                    Toast.makeText(this, R.string.merchant_create_success, Toast.LENGTH_LONG).show()
                    finish()
                    return@setOnClickListener
                }
                MerchantRegisterResult.USERNAME_TOO_SHORT ->
                    R.string.merchant_create_err_username_short
                MerchantRegisterResult.USERNAME_INVALID ->
                    R.string.merchant_create_err_username_invalid
                MerchantRegisterResult.PASSWORD_TOO_SHORT ->
                    R.string.auth_err_weak_password
                MerchantRegisterResult.USERNAME_TAKEN ->
                    R.string.merchant_create_err_username_taken
            }
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        const val EXTRA_MERCHANT_USERNAME = "com.example.toktokfood.EXTRA_MERCHANT_USERNAME"
    }
}
