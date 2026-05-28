package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.CircleCropTransformation
import java.io.File

class MenuActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PARTNER_ACCOUNT = "extra_partner_account"
    }

    private lateinit var foodAdapter: FoodAdapter

    // Per-restaurant menus — each restaurant has its own food items (imageUrl = remote HTTPS)
    private val restaurantMenus = mapOf(
        "McDonald's" to listOf(
            FoodItem("Big Mac", 150, FoodImageSamples.BURGER),
            FoodItem("McChicken", 89, FoodImageSamples.CHICKEN),
            FoodItem("Quarter Pounder", 165, FoodImageSamples.BURGER),
            FoodItem("French Fries (L)", 64, FoodImageSamples.FRIES),
            FoodItem("McNuggets (6pc)", 95, FoodImageSamples.NUGGETS),
            FoodItem("McFlurry Oreo", 75, FoodImageSamples.ICE_CREAM)
        ),
        "Jollibee" to listOf(
            FoodItem("Chickenjoy 1pc", 99, FoodImageSamples.CHICKEN),
            FoodItem("Chickenjoy Bucket (6pc)", 449, FoodImageSamples.CHICKEN),
            FoodItem("Jolly Spaghetti", 75, FoodImageSamples.SPAGHETTI),
            FoodItem("Burger Steak (2pc)", 110, FoodImageSamples.BOWL),
            FoodItem("Yum Burger", 45, FoodImageSamples.BURGER),
            FoodItem("Peach Mango Pie", 39, FoodImageSamples.PIE)
        ),
        "Pizza Hut" to listOf(
            FoodItem("Pepperoni Pizza (M)", 399, FoodImageSamples.PIZZA),
            FoodItem("Hawaiian Pizza (M)", 379, FoodImageSamples.PIZZA),
            FoodItem("Supreme Pizza (M)", 449, FoodImageSamples.PIZZA),
            FoodItem("Garlic Bread", 89, FoodImageSamples.GARLIC_BREAD),
            FoodItem("Carbonara Pasta", 189, FoodImageSamples.SPAGHETTI),
            FoodItem("Chicken Wings (6pc)", 199, FoodImageSamples.WINGS)
        ),
        "Mang Inasal" to listOf(
            FoodItem("Chicken Inasal (Paa)", 139, FoodImageSamples.CHICKEN),
            FoodItem("Chicken Inasal (Pecho)", 149, FoodImageSamples.CHICKEN),
            FoodItem("Pork BBQ", 119, FoodImageSamples.BBQ),
            FoodItem("Extra Rice", 15, FoodImageSamples.RICE),
            FoodItem("Halo-Halo", 85, FoodImageSamples.HALO_HALO),
            FoodItem("Bangus Sisig", 129, FoodImageSamples.SEAFOOD)
        ),
        "KFC" to listOf(
            FoodItem("Original Recipe (1pc)", 89, FoodImageSamples.CHICKEN),
            FoodItem("Zinger Burger", 139, FoodImageSamples.BURGER),
            FoodItem("Famous Bowl", 149, FoodImageSamples.BOWL),
            FoodItem("Chicken Bucket (8pc)", 549, FoodImageSamples.CHICKEN),
            FoodItem("Coleslaw", 49, FoodImageSamples.COLESLAW),
            FoodItem("Mashed Potato", 55, FoodImageSamples.MASHED)
        ),
        "Starbucks" to listOf(
            FoodItem("Caffe Latte (Grande)", 185, FoodImageSamples.LATTE),
            FoodItem("Caramel Macchiato (Grande)", 195, FoodImageSamples.LATTE),
            FoodItem("Java Chip Frappuccino", 205, FoodImageSamples.FRAPPE),
            FoodItem("Matcha Latte (Grande)", 195, FoodImageSamples.MATCHA),
            FoodItem("Chocolate Croissant", 125, FoodImageSamples.CROISSANT),
            FoodItem("Ham & Cheese Panini", 165, FoodImageSamples.PANINI)
        ),
        "Chowking" to listOf(
            FoodItem("Chao Fan (Pork)", 89, FoodImageSamples.FRIED_RICE),
            FoodItem("Lauriat (Soy Chicken)", 149, FoodImageSamples.CHICKEN),
            FoodItem("Siomai (4pc)", 69, FoodImageSamples.DUMPLINGS),
            FoodItem("Wonton Noodles", 95, FoodImageSamples.NOODLES),
            FoodItem("Halo-Halo", 79, FoodImageSamples.HALO_HALO),
            FoodItem("Beef Mami", 109, FoodImageSamples.BEEF_SOUP)
        ),
        "Subway" to listOf(
            FoodItem("Italian BMT (Footlong)", 269, FoodImageSamples.SUB),
            FoodItem("Tuna Sub (Footlong)", 249, FoodImageSamples.TUNA),
            FoodItem("Chicken Teriyaki (6in)", 159, FoodImageSamples.SUB),
            FoodItem("Veggie Delite (6in)", 129, FoodImageSamples.VEGGIE),
            FoodItem("Cookie (2pc)", 79, FoodImageSamples.COOKIE),
            FoodItem("Iced Tea (22oz)", 69, FoodImageSamples.ICED_TEA)
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)

        val restaurantName = intent.getStringExtra("EXTRA_RESTAURANT") ?: "Restaurant"
        val distance = intent.getStringExtra("EXTRA_DISTANCE").orEmpty()
        val deliveryTime = intent.getStringExtra("EXTRA_DELIVERY_TIME").orEmpty()
        val partnerAccount = intent.getStringExtra(EXTRA_PARTNER_ACCOUNT)

        findViewById<TextView>(R.id.btnMenuBack).setOnClickListener { finish() }

        findViewById<TextView>(R.id.tvMenuBrandBanner).text = restaurantName

        bindMerchantHeader(restaurantName, deliveryTime, distance, partnerAccount)

        val menuItems = if (partnerAccount != null) {
            when (val res = CustomerFeed.getApprovedMerchantMenu(this, partnerAccount)) {
                is Outcome.Ok -> res.value.products.map { p ->
                    val path = p.imageFilePath.trim()
                    val image =
                        if (path.isNotEmpty() && File(path).isFile) path
                        else FoodImageSamples.GENERIC_MEAL
                    FoodItem(
                        id = p.id,
                        name = p.name,
                        price = p.pricePhp,
                        imageUrl = image,
                        description = p.description.trim().takeIf { it.isNotEmpty() },
                    )
                }
                is Outcome.Err -> {
                    Toast.makeText(this, R.string.partner_menu_unavailable, Toast.LENGTH_SHORT).show()
                    finish()
                    return
                }
            }
        } else {
            restaurantMenus[restaurantName] ?: listOf(
                FoodItem("House Special", 120, FoodImageSamples.GENERIC_MEAL),
                FoodItem("Combo Meal", 180, FoodImageSamples.GENERIC_MEAL),
                FoodItem("Drink", 45, FoodImageSamples.DRINK),
            )
        }

        if (partnerAccount != null && menuItems.isEmpty()) {
            Toast.makeText(this, R.string.partner_menu_unavailable, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val rvFoodItems = findViewById<RecyclerView>(R.id.rvFoodItems)
        rvFoodItems.layoutManager = LinearLayoutManager(this)
        foodAdapter = FoodAdapter(menuItems) { item ->
            openProductDetail(item, partnerAccount, restaurantName)
        }
        rvFoodItems.adapter = foodAdapter

        findViewById<TextView>(R.id.btnMenuViewCart).setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshCartBar()
    }

    /**
     * Show the bottom "View Cart" bar only when at least one menu item is in
     * the cart. The count is the number of distinct cart lines (matching the
     * badge semantics on the product detail page); the subtotal is the sum
     * of `price × qty` across every line.
     */
    private fun refreshCartBar() {
        val bar = findViewById<LinearLayout>(R.id.llMenuCartBar)
        val tvCount = findViewById<TextView>(R.id.tvMenuCartCount)
        val tvSubtotal = findViewById<TextView>(R.id.tvMenuCartSubtotal)

        val count = CartSession.count(this)
        if (count <= 0) {
            bar.visibility = View.GONE
            return
        }
        bar.visibility = View.VISIBLE
        tvCount.text = if (count == 1) "1 item" else "$count items"
        val subtotal = CartSession.subtotalPhp(this).toDouble()
        tvSubtotal.text = "Subtotal: ₱%.2f".format(subtotal)
    }

    /**
     * Launch the product detail screen with full product info. Static demo
     * restaurants get a synthetic merchant key (`demo:<name>`) so cart state
     * still separates between brands but won't collide with real approved
     * merchant accounts.
     */
    private fun openProductDetail(
        item: FoodItem,
        partnerAccount: String?,
        restaurantName: String,
    ) {
        val merchantKey = partnerAccount ?: "demo:$restaurantName"
        val intent = Intent(this, ProductDetailActivity::class.java).apply {
            putExtra(ProductDetailActivity.EXTRA_PRODUCT_ID, item.id.ifBlank { item.name })
            putExtra(ProductDetailActivity.EXTRA_PRODUCT_NAME, item.name)
            putExtra(ProductDetailActivity.EXTRA_PRODUCT_DESCRIPTION, item.description.orEmpty())
            putExtra(ProductDetailActivity.EXTRA_PRODUCT_PRICE, item.price)
            putExtra(ProductDetailActivity.EXTRA_PRODUCT_IMAGE, item.imageUrl)
            putExtra(ProductDetailActivity.EXTRA_MERCHANT_USERNAME, merchantKey)
            putExtra(ProductDetailActivity.EXTRA_MERCHANT_NAME, restaurantName)
        }
        startActivity(intent)
    }

    /**
     * Fills the merchant info row (logo, title + address, time + distance).
     * For approved-partner accounts we pull the live business profile from
     * [MerchantApprovalRepository] so the screen reflects what the merchant
     * just submitted. For static demo stores we fall back to the intent
     * extras provided by the caller.
     */
    private fun bindMerchantHeader(
        restaurantName: String,
        deliveryTime: String,
        distance: String,
        partnerAccount: String?,
    ) {
        val logo = findViewById<ImageView>(R.id.ivMenuMerchantLogo)
        val title = findViewById<TextView>(R.id.tvMenuMerchantTitle)
        val subtitle = findViewById<TextView>(R.id.tvMenuMerchantSubtitle)
        val timeStat = findViewById<TextView>(R.id.tvMenuTimeStat)
        val distanceStat = findViewById<TextView>(R.id.tvMenuDistanceStat)

        val merchant = partnerAccount?.let {
            MerchantApprovalRepository.approvedMerchantByUsername(this, it)
        }

        val displayName = merchant?.merchantName?.ifBlank { restaurantName } ?: restaurantName
        val addressLine = listOfNotNull(
            merchant?.address?.takeIf { it.isNotBlank() },
            merchant?.city?.takeIf { it.isNotBlank() },
        ).joinToString(", ")
        title.text = if (addressLine.isNotBlank()) {
            "$displayName - $addressLine"
        } else {
            displayName
        }
        subtitle.text = "Available for delivery only"

        timeStat.text = deliveryTime.ifBlank { "~20 min" }
        distanceStat.text = distance.ifBlank { "0.9 km" }

        val logoPath = merchant?.logoFilePath.orEmpty().trim()
        val logoFile = if (logoPath.isNotEmpty()) File(logoPath) else null
        if (logoFile != null && logoFile.isFile) {
            logo.load(logoFile) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
                transformations(CircleCropTransformation())
            }
        } else {
            logo.load(R.drawable.ic_food) {
                crossfade(true)
                transformations(CircleCropTransformation())
            }
        }
    }
}
