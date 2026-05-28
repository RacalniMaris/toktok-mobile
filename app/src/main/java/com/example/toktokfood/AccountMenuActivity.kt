package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class AccountMenuActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_account_menu)

        findViewById<TextView>(R.id.tvAppVersion).text = getString(R.string.account_menu_version)

        val comingSoon = { Toast.makeText(this, R.string.dashboard_coming_soon, Toast.LENGTH_SHORT).show() }

        val menuRows = listOf(
            R.id.rowSavedAddresses,
            R.id.rowPersonalInfo,
            R.id.rowAccountSecurity,
            R.id.rowAnnouncements,
            R.id.rowVouchers,
            R.id.rowTickets,
            R.id.rowContactUs,
            R.id.rowPrivacyPolicy,
            R.id.rowSpecialDiscount
        )
        for (id in menuRows) {
            findViewById<LinearLayout>(id).setOnClickListener { comingSoon() }
        }

        findViewById<LinearLayout>(R.id.rowLogOut).setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }

        findViewById<LinearLayout>(R.id.accountNavHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
        }
        findViewById<LinearLayout>(R.id.accountNavActivities).setOnClickListener {
            startActivity(Intent(this, ActivitiesActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.accountNavNotifications).setOnClickListener { comingSoon() }
        findViewById<LinearLayout>(R.id.accountNavMenu).setOnClickListener {
            // Already on Menu
        }
    }
}
