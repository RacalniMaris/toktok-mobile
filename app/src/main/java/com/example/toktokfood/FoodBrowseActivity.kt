package com.example.toktokfood

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load

class FoodBrowseActivity : AppCompatActivity() {

    private lateinit var adapter: FoodGridAdapter
    private lateinit var etSearch: EditText
    private lateinit var chipNearYou: TextView
    private lateinit var chipPromos: TextView

    private var filterPromos = false
    private var searchQuery: String = ""

    private val defaultBrowseAddress = "Banilad, Cebu City, Cebu, Philippines"
    private val altBrowseAddress =
        "Talamban Times Square, Gov. M. Cuenco Avenue, Cebu City, Cebu, Philippines"

    private val addressChangeLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK) return@registerForActivityResult
            val newAddress =
                result.data?.getStringExtra(AddressChangeActivity.EXTRA_RESULT_ADDRESS).orEmpty()
            if (newAddress.isNotBlank()) {
                DeliveryLocationSession.setAddress(this, newAddress)
                findViewById<TextView>(R.id.tvDeliverAddress).text = newAddress
            }
        }

    private val allRestaurants = listOf(
        Restaurant(
            "Jollibee Asiatown IT Park", "Chicken · Filipino", 4.7, "2.58 km", "~24 min", 0,
            RestaurantImageSamples.FRIED_CHICKEN, "Opens at 08:00 AM"
        ),
        Restaurant(
            "Starbucks Central Bloc", "Coffee · Pastries", 4.4, "1.05 km", "~18 min", 49,
            RestaurantImageSamples.CAFE, "Opens at 07:00 AM"
        ),
        Restaurant(
            "Mang Inasal Ayala Mall", "Grilled Chicken · Rice", 4.6, "3.1 km", "~22 min", 0,
            RestaurantImageSamples.GRILL, "Opens at 09:00 AM"
        ),
        Restaurant(
            "Happy Lemon Cebu IT Park", "Milk Tea · Drinks", 4.5, "0.9 km", "~15 min", 35,
            FoodImageSamples.FRAPPE, "Opens at 10:00 AM"
        ),
        Restaurant(
            "McDonald's Cebu Business Park", "Burgers · Fast Food", 4.5, "2.2 km", "~26 min", 0,
            RestaurantImageSamples.FAST_FOOD, "Opens at 08:00 AM"
        ),
        Restaurant(
            "Pizza Hut Mango Square", "Pizza · Pasta", 4.3, "4.0 km", "~32 min", 39,
            RestaurantImageSamples.PIZZA_PLACE, "Opens at 10:30 AM"
        ),
        Restaurant(
            "Chowking Fuente", "Chinese · Dimsum", 4.1, "3.6 km", "~28 min", 0,
            RestaurantImageSamples.CHINESE, "Opens at 08:30 AM"
        ),
        Restaurant(
            "KFC SM Cebu", "Fried Chicken · Meals", 4.2, "2.9 km", "~25 min", 29,
            RestaurantImageSamples.CHICKEN_BUCKET, "Opens at 09:00 AM"
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_food_browse)

        findViewById<TextView>(R.id.tvFoodBrowseBack).setOnClickListener { finish() }
        findViewById<View>(R.id.foodCartIconContainer).setOnClickListener {
            if (CartSession.count(this) <= 0) {
                Toast.makeText(this, R.string.cart_empty_message, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            startActivity(Intent(this, CartActivity::class.java))
        }

        findViewById<ImageView>(R.id.imgCatAll).load(FoodImageSamples.BURGER) { crossfade(true) }
        findViewById<ImageView>(R.id.imgCatBev1).load(FoodImageSamples.ICED_TEA) { crossfade(true) }
        findViewById<ImageView>(R.id.imgCatBev2).load(FoodImageSamples.FRAPPE) { crossfade(true) }

        etSearch = findViewById(R.id.etFoodSearch)
        chipNearYou = findViewById(R.id.chipNearYou)
        chipPromos = findViewById(R.id.chipPromos)

        val tvDeliverAddress = findViewById<TextView>(R.id.tvDeliverAddress)
        tvDeliverAddress.text = DeliveryLocationSession.getAddress(this, defaultBrowseAddress)
        findViewById<LinearLayout>(R.id.rowDeliverTo).setOnClickListener {
            onDeliverToClicked(tvDeliverAddress)
        }

        val rv = findViewById<RecyclerView>(R.id.rvFoodGrid)
        rv.layoutManager = GridLayoutManager(this, 2)
        adapter = FoodGridAdapter(filteredList()) { restaurant ->
            startActivity(Intent(this, MenuActivity::class.java).apply {
                putExtra("EXTRA_RESTAURANT", restaurant.name)
                putExtra("EXTRA_CUISINE", restaurant.cuisine)
                putExtra("EXTRA_RATING", restaurant.rating)
                putExtra("EXTRA_DISTANCE", restaurant.distance)
                putExtra("EXTRA_DELIVERY_TIME", restaurant.deliveryTime)
                putExtra("EXTRA_DELIVERY_FEE", restaurant.deliveryFee)
                restaurant.partnerAccountId?.let {
                    putExtra(MenuActivity.EXTRA_PARTNER_ACCOUNT, it)
                }
            })
        }
        rv.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString().orEmpty().trim()
                refreshGrid()
            }
        })

        chipNearYou.setOnClickListener {
            filterPromos = false
            updateChipStyles()
            refreshGrid()
        }
        chipPromos.setOnClickListener {
            filterPromos = true
            updateChipStyles()
            refreshGrid()
        }
        updateChipStyles()

        val comingSoon = {
            Toast.makeText(this, R.string.dashboard_coming_soon, Toast.LENGTH_SHORT).show()
        }
        findViewById<LinearLayout>(R.id.foodNavHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            })
        }
        findViewById<LinearLayout>(R.id.foodNavActivities).setOnClickListener {
            startActivity(Intent(this, ActivitiesActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.foodNavNotifications).setOnClickListener { comingSoon() }
        findViewById<LinearLayout>(R.id.foodNavMe).setOnClickListener {
            startActivity(Intent(this, AccountMenuActivity::class.java))
        }
    }

    /**
     * Merge admin-approved partner merchants with the static demo list.
     *
     * Approved partners come from [MerchantApprovalRepository.allApprovedPartnerRestaurants]
     * (already filtered to APPROVED only) and are prepended so the merchant
     * sees their store appear here right after admin approval.
     */
    private fun mergedRestaurants(): List<Restaurant> {
        val list = allRestaurants.toMutableList()
        val partners = MerchantApprovalRepository.allApprovedPartnerRestaurants(this)
        // De-dup by partner id (in case a demo entry shares a name), then
        // prepend partners so they appear first in the "Near You" grid.
        partners.forEach { partner ->
            list.removeAll { it.partnerAccountId == partner.partnerAccountId }
        }
        partners.reversed().forEach { list.add(0, it) }
        return list
    }

    private fun filteredList(): List<Restaurant> {
        var list = mergedRestaurants()
        if (filterPromos) {
            list = list.filter { it.deliveryFee > 0 }
        }
        if (searchQuery.isNotEmpty()) {
            val q = searchQuery.lowercase()
            list = list.filter {
                it.name.lowercase().contains(q) || it.cuisine.lowercase().contains(q)
            }
        }
        return list
    }

    private fun refreshGrid() {
        adapter.updateData(filteredList())
    }

    override fun onResume() {
        super.onResume()
        // Pick up any merchants that were approved while we were away.
        if (::adapter.isInitialized) refreshGrid()
        // Refresh displayed address if it changed elsewhere.
        findViewById<TextView>(R.id.tvDeliverAddress).text =
            DeliveryLocationSession.getAddress(this, defaultBrowseAddress)
        refreshCartBadge()
    }

    /**
     * Shows the number of distinct menu items in the cart on the header icon.
     * Hidden when the cart is empty (same rule as the product detail badge).
     */
    private fun refreshCartBadge() {
        val badge = findViewById<TextView>(R.id.tvFoodCartBadge)
        val count = CartSession.count(this)
        if (count <= 0) {
            badge.visibility = View.GONE
        } else {
            badge.text = if (count > 9) "9+" else count.toString()
            badge.visibility = View.VISIBLE
        }
    }

    private fun onDeliverToClicked(tvDeliverAddress: TextView) {
        val view = layoutInflater.inflate(R.layout.dialog_change_location, null)
        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .create()

        view.findViewById<TextView>(R.id.btnChangeLocationCancel).setOnClickListener {
            dialog.dismiss()
        }
        view.findViewById<TextView>(R.id.btnChangeLocationProceed).setOnClickListener {
            // Clear cart first (changing location invalidates cart),
            // then open the address search + map confirmation screen.
            CartSession.clear(this)
            dialog.dismiss()

            val nextIntent = Intent(this, AddressChangeActivity::class.java).apply {
                putExtra(AddressChangeActivity.EXTRA_INITIAL_ADDRESS, tvDeliverAddress.text.toString())
            }
            addressChangeLauncher.launch(nextIntent)
        }

        dialog.show()
    }

    private fun updateChipStyles() {
        val white = ContextCompat.getColor(this, R.color.white)
        val black = ContextCompat.getColor(this, R.color.black)
        if (filterPromos) {
            chipPromos.setBackgroundResource(R.drawable.bg_chip_near_you)
            chipPromos.setTextColor(white)
            chipPromos.setTypeface(null, Typeface.BOLD)
            chipNearYou.setBackgroundResource(R.drawable.bg_chip_promos_outline)
            chipNearYou.setTextColor(black)
            chipNearYou.setTypeface(null, Typeface.NORMAL)
        } else {
            chipNearYou.setBackgroundResource(R.drawable.bg_chip_near_you)
            chipNearYou.setTextColor(white)
            chipNearYou.setTypeface(null, Typeface.BOLD)
            chipPromos.setBackgroundResource(R.drawable.bg_chip_promos_outline)
            chipPromos.setTextColor(black)
            chipPromos.setTypeface(null, Typeface.NORMAL)
        }
    }
}
