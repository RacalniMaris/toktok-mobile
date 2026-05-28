package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class RestaurantListActivity : AppCompatActivity() {

    private val staticRestaurants = listOf(
        Restaurant(
            "McDonald's", "Burgers · Fast Food", 4.5, "1.2 km", "~20 min", 0,
            RestaurantImageSamples.FAST_FOOD,
        ),
        Restaurant(
            "Jollibee", "Chicken · Filipino", 4.7, "0.8 km", "~15 min", 0,
            RestaurantImageSamples.FRIED_CHICKEN,
        ),
        Restaurant(
            "Pizza Hut", "Pizza · Pasta", 4.3, "2.1 km", "~30 min", 39,
            RestaurantImageSamples.PIZZA_PLACE,
        ),
        Restaurant(
            "Mang Inasal", "Grilled Chicken · Rice", 4.6, "1.5 km", "~18 min", 0,
            RestaurantImageSamples.GRILL,
        ),
        Restaurant(
            "KFC", "Fried Chicken · Meals", 4.2, "1.8 km", "~22 min", 29,
            RestaurantImageSamples.CHICKEN_BUCKET,
        ),
        Restaurant(
            "Starbucks", "Coffee · Drinks · Pastries", 4.4, "0.5 km", "~10 min", 49,
            RestaurantImageSamples.CAFE,
        ),
        Restaurant(
            "Chowking", "Chinese · Dimsum · Noodles", 4.1, "2.3 km", "~25 min", 0,
            RestaurantImageSamples.CHINESE,
        ),
        Restaurant(
            "Subway", "Sandwiches · Healthy", 4.3, "1.0 km", "~12 min", 35,
            RestaurantImageSamples.SANDWICH_SHOP,
        ),
    )

    private lateinit var adapter: RestaurantAdapter
    private lateinit var rvRestaurants: RecyclerView
    private var lastQuery: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_restaurant_list)

        rvRestaurants = findViewById(R.id.rvRestaurants)
        val etSearch = findViewById<EditText>(R.id.etSearch)

        rvRestaurants.layoutManager = LinearLayoutManager(this)
        adapter = RestaurantAdapter(mergedRestaurants()) { restaurant ->
            val intent = Intent(this, MenuActivity::class.java)
            intent.putExtra("EXTRA_RESTAURANT", restaurant.name)
            intent.putExtra("EXTRA_CUISINE", restaurant.cuisine)
            intent.putExtra("EXTRA_RATING", restaurant.rating)
            intent.putExtra("EXTRA_DISTANCE", restaurant.distance)
            intent.putExtra("EXTRA_DELIVERY_TIME", restaurant.deliveryTime)
            intent.putExtra("EXTRA_DELIVERY_FEE", restaurant.deliveryFee)
            restaurant.partnerAccountId?.let {
                intent.putExtra(MenuActivity.EXTRA_PARTNER_ACCOUNT, it)
            }
            startActivity(intent)
        }
        rvRestaurants.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filterRestaurants(s.toString())
            }
        })
    }

    override fun onResume() {
        super.onResume()
        filterRestaurants(lastQuery)
    }

    private fun mergedRestaurants(): List<Restaurant> {
        val list = staticRestaurants.toMutableList()
        val partners = MerchantApprovalRepository.allApprovedPartnerRestaurants(this)
        partners.forEach { partner ->
            list.removeAll { it.partnerAccountId == partner.partnerAccountId }
        }
        partners.reversed().forEach { list.add(0, it) }
        return list
    }

    private fun filterRestaurants(query: String) {
        lastQuery = query
        val all = mergedRestaurants()
        val filtered = if (query.isEmpty()) {
            all
        } else {
            all.filter {
                it.name.lowercase().contains(query.lowercase()) ||
                    it.cuisine.lowercase().contains(query.lowercase())
            }
        }
        adapter.updateData(filtered)
    }
}
