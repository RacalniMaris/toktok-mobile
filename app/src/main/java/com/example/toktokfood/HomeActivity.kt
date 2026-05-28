package com.example.toktokfood

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.firebase.auth.FirebaseAuth

class HomeActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val email = auth.currentUser?.email?.trim().orEmpty()
        val display = if (email.isNotEmpty()) {
            email
        } else {
            getString(R.string.dashboard_email_fallback)
        }
        findViewById<TextView>(R.id.tvGreeting).text =
            getString(R.string.dashboard_hello_email, display)

        findViewById<ImageView>(R.id.imgBanner).load(DashboardImages.BANNER_RIGHT) {
            crossfade(true)
        }
        findViewById<ImageView>(R.id.imgPromo1).load(DashboardImages.PROMO_1) { crossfade(true) }
        findViewById<ImageView>(R.id.imgPromo2).load(DashboardImages.PROMO_2) { crossfade(true) }
        findViewById<ImageView>(R.id.imgPromo3).load(DashboardImages.PROMO_3) { crossfade(true) }
        findViewById<ImageView>(R.id.imgPromo4).load(DashboardImages.PROMO_4) { crossfade(true) }

        val comingSoon = { Toast.makeText(this, R.string.dashboard_coming_soon, Toast.LENGTH_SHORT).show() }

        findViewById<LinearLayout>(R.id.actionDelivery).setOnClickListener {
            startActivity(Intent(this, RestaurantListActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.actionPabili).setOnClickListener { comingSoon() }
        findViewById<LinearLayout>(R.id.actionWallet).setOnClickListener { comingSoon() }
        findViewById<LinearLayout>(R.id.actionMore).setOnClickListener { showServicesBottomSheet() }

        findViewById<LinearLayout>(R.id.navHome).setOnClickListener {
            // Already on home
        }
        findViewById<LinearLayout>(R.id.navActivities).setOnClickListener {
            startActivity(Intent(this, ActivitiesActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.navNotifications).setOnClickListener { comingSoon() }
        findViewById<LinearLayout>(R.id.navMenu).setOnClickListener {
            startActivity(Intent(this, AccountMenuActivity::class.java))
        }
    }

    private fun showServicesBottomSheet() {
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(R.layout.bottom_sheet_services)
        dialog.setOnShowListener {
            dialog.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(Color.TRANSPARENT)
        }

        val comingSoon = {
            Toast.makeText(this, R.string.dashboard_coming_soon, Toast.LENGTH_SHORT).show()
        }
        val openRestaurants = {
            dialog.dismiss()
            startActivity(Intent(this, RestaurantListActivity::class.java))
        }

        val openFoodBrowse = {
            dialog.dismiss()
            startActivity(Intent(this, FoodBrowseActivity::class.java))
        }

        dialog.findViewById<LinearLayout>(R.id.sheetDelivery)?.setOnClickListener { openRestaurants() }
        dialog.findViewById<LinearLayout>(R.id.sheetPabili)?.setOnClickListener { comingSoon() }
        dialog.findViewById<LinearLayout>(R.id.sheetWallet)?.setOnClickListener { comingSoon() }
        dialog.findViewById<LinearLayout>(R.id.sheetGo)?.setOnClickListener { comingSoon() }
        dialog.findViewById<LinearLayout>(R.id.sheetFood)?.setOnClickListener { openFoodBrowse() }
        dialog.findViewById<LinearLayout>(R.id.sheetMall)?.setOnClickListener { comingSoon() }
        dialog.findViewById<LinearLayout>(R.id.sheetPromos)?.setOnClickListener { comingSoon() }

        dialog.show()
    }

    private object DashboardImages {
        private const val BANNER_Q = "auto=format&fit=crop&w=720&q=82"
        const val BANNER_RIGHT =
            "https://images.unsplash.com/photo-1529156069898-49953e39b3ac?$BANNER_Q"
        const val PROMO_1 = RestaurantImageSamples.FAST_FOOD
        const val PROMO_2 = RestaurantImageSamples.CAFE
        const val PROMO_3 = RestaurantImageSamples.GRILL
        const val PROMO_4 = FoodImageSamples.DUMPLINGS
    }
}
