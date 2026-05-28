package com.example.toktokfood

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import coil.load
import coil.transform.RoundedCornersTransformation
import java.io.File

/**
 * Product detail page launched when a menu row is tapped.
 *
 * Coffee-specific customisations (variation, hot/iced, syrups, sauces, ...)
 * are intentionally omitted — the data model only carries the product's
 * basic info (name, description, price, image), so we just present that
 * info, optional "Special Instructions", and a working add-to-cart bottom
 * bar that pushes lines into [CartSession].
 */
class ProductDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PRODUCT_ID = "extra_product_id"
        const val EXTRA_PRODUCT_NAME = "extra_product_name"
        const val EXTRA_PRODUCT_DESCRIPTION = "extra_product_description"
        const val EXTRA_PRODUCT_PRICE = "extra_product_price"
        const val EXTRA_PRODUCT_IMAGE = "extra_product_image"
        const val EXTRA_MERCHANT_USERNAME = "extra_merchant_username"
        const val EXTRA_MERCHANT_NAME = "extra_merchant_name"
    }

    private var qty: Int = 1
    private var pricePhp: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_detail)

        val productId = intent.getStringExtra(EXTRA_PRODUCT_ID).orEmpty()
        val productName = intent.getStringExtra(EXTRA_PRODUCT_NAME).orEmpty()
        val productDescription = intent.getStringExtra(EXTRA_PRODUCT_DESCRIPTION).orEmpty()
        pricePhp = intent.getIntExtra(EXTRA_PRODUCT_PRICE, 0)
        val productImage = intent.getStringExtra(EXTRA_PRODUCT_IMAGE).orEmpty()
        val merchantUsername = intent.getStringExtra(EXTRA_MERCHANT_USERNAME).orEmpty()
        val merchantName = intent.getStringExtra(EXTRA_MERCHANT_NAME).orEmpty()

        findViewById<TextView>(R.id.btnProductDetailBack).setOnClickListener { finish() }

        findViewById<TextView>(R.id.tvProductName).text = productName
        findViewById<TextView>(R.id.tvProductPrice).text = "PHP %.2f".format(pricePhp.toDouble())

        val tvDesc = findViewById<TextView>(R.id.tvProductDescription)
        if (productDescription.isNotBlank()) {
            tvDesc.text = productDescription
        } else {
            tvDesc.visibility = View.GONE
        }

        bindProductImage(productImage)
        renderProductInfo(productName, merchantName, productDescription)

        bindQtyControls()
        updateTotal()
        refreshCartBadge()

        findViewById<EditText>(R.id.etSpecialInstructions).also { /* hint comes from layout */ }

        findViewById<TextView>(R.id.btnAddToCart).setOnClickListener {
            if (productName.isBlank() || merchantUsername.isBlank()) {
                Toast.makeText(this, R.string.partner_menu_unavailable, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val notes = findViewById<EditText>(R.id.etSpecialInstructions).text.toString().trim()
            CartSession.add(
                this,
                CartSession.CartLine(
                    productId = productId.ifBlank { productName },
                    productName = productName,
                    pricePhp = pricePhp,
                    qty = qty,
                    merchantUsername = merchantUsername,
                    merchantName = merchantName,
                    notes = notes,
                )
            )
            Toast.makeText(this, R.string.product_added_to_cart, Toast.LENGTH_SHORT).show()
            // Return to the menu page so the bottom "View Cart" bar updates.
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshCartBadge()
    }

    private fun bindProductImage(productImage: String) {
        val iv = findViewById<ImageView>(R.id.ivProductImage)
        val radiusPx = 0f
        val trimmed = productImage.trim()
        val local = if (trimmed.isNotEmpty()) File(trimmed) else null
        if (local != null && local.isFile) {
            iv.load(local) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
                if (radiusPx > 0f) transformations(RoundedCornersTransformation(radiusPx))
            }
        } else if (trimmed.isNotEmpty()) {
            iv.load(trimmed) {
                crossfade(true)
                placeholder(R.drawable.ic_food)
                error(R.drawable.ic_food)
            }
        } else {
            iv.setImageResource(R.drawable.ic_food)
        }
    }

    /**
     * Builds a small key/value table beneath the description. Only rows with
     * a value are appended so products without extra info just collapse the
     * section gracefully.
     */
    private fun renderProductInfo(
        productName: String,
        merchantName: String,
        productDescription: String,
    ) {
        val container = findViewById<LinearLayout>(R.id.llProductInfoRows)
        val title = findViewById<TextView>(R.id.tvProductInfoTitle)
        val divider = findViewById<View>(R.id.dividerAboveInstructions)
        container.removeAllViews()

        val rows = buildList<Pair<String, String>> {
            add("Item" to productName)
            if (merchantName.isNotBlank()) add("Sold by" to merchantName)
            add("Unit price" to "PHP %.2f".format(pricePhp.toDouble()))
            add("Customisations" to "None")
            if (productDescription.isNotBlank()) add("Notes" to productDescription)
        }.filter { it.first.isNotBlank() && it.second.isNotBlank() }

        if (rows.isEmpty()) {
            title.visibility = View.GONE
            container.visibility = View.GONE
            divider.visibility = View.GONE
            return
        }

        rows.forEach { (label, value) -> container.addView(buildInfoRow(label, value)) }
    }

    private fun buildInfoRow(label: String, value: String): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(6) }
        }
        val labelView = TextView(this).apply {
            text = label
            setTextColor(resources.getColor(R.color.text_secondary, theme))
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val valueView = TextView(this).apply {
            text = value
            setTextColor(resources.getColor(R.color.text_primary, theme))
            textSize = 13f
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f)
        }
        row.addView(labelView)
        row.addView(valueView)
        return row
    }

    private fun bindQtyControls() {
        val tvQty = findViewById<TextView>(R.id.tvQty)
        tvQty.text = qty.toString()
        findViewById<TextView>(R.id.btnQtyMinus).setOnClickListener {
            if (qty > 1) {
                qty--
                tvQty.text = qty.toString()
                updateTotal()
            }
        }
        findViewById<TextView>(R.id.btnQtyPlus).setOnClickListener {
            qty++
            tvQty.text = qty.toString()
            updateTotal()
        }
    }

    private fun updateTotal() {
        val total = (pricePhp * qty).toDouble()
        findViewById<TextView>(R.id.tvTotal).text = "Total: PHP %.2f".format(total)
    }

    private fun refreshCartBadge() {
        val badge = findViewById<TextView>(R.id.tvCartBadge)
        val count = CartSession.count(this)
        if (count <= 0) {
            badge.visibility = View.GONE
        } else {
            badge.text = if (count > 9) "9+" else count.toString()
            badge.visibility = View.VISIBLE
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
