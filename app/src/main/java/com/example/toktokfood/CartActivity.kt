package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.text.SpannableString
import android.text.Spannable
import android.text.style.ForegroundColorSpan
import android.text.style.UnderlineSpan
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth

/**
 * Cart screen — driven by [CartSession]. Shows the cart's merchant, a
 * (temporary) delivery address, every cart line with edit/remove, vouchers
 * placeholder, payment method, summary, and a sticky "Place Order" bar.
 *
 * Delivery address follows the same change flow used by FoodBrowse "Deliver To".
 */
class CartActivity : AppCompatActivity() {

    private val defaultDeliveryAddress = "Banilad, Cebu City, Cebu, Philippines"
    private val tempDeliveryName = "Vincent Arias"
    private val tempDeliveryPhone = "9924593311"

    /** Static fees for now; revisit when fee rules land. */
    private val serviceFeePhp = 30
    private val deliveryFeePhp = 74

    private val addressChangeLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK) return@registerForActivityResult
            val newAddress =
                result.data?.getStringExtra(AddressChangeActivity.EXTRA_RESULT_ADDRESS).orEmpty()
            if (newAddress.isNotBlank()) {
                DeliveryLocationSession.setAddress(this, newAddress)
                findViewById<TextView>(R.id.tvCartDeliveryAddressLine).text = newAddress
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        findViewById<TextView>(R.id.btnCartBack).setOnClickListener { finish() }

        findViewById<TextView>(R.id.tvCartDeliveryAddressLine).text =
            DeliveryLocationSession.getAddress(this, defaultDeliveryAddress)
        findViewById<TextView>(R.id.tvCartDeliveryRecipient).text = tempDeliveryName
        findViewById<TextView>(R.id.tvCartDeliveryPhone).text = tempDeliveryPhone

        findViewById<View>(R.id.llDeliveryAddressRow).setOnClickListener {
            onDeliveryAddressClicked()
        }
        findViewById<View>(R.id.llCartDeliveryMethodRow).setOnClickListener {
            Toast.makeText(this, R.string.cart_delivery_method_not_supported, Toast.LENGTH_SHORT).show()
        }
        findViewById<TextView>(R.id.btnCartAddItems).setOnClickListener { finish() }
        findViewById<TextView>(R.id.btnCartVoucherApply).setOnClickListener {
            Toast.makeText(this, R.string.cart_voucher_not_supported, Toast.LENGTH_SHORT).show()
        }
        findViewById<TextView>(R.id.btnCartSeePayments).setOnClickListener {
            Toast.makeText(this, R.string.cart_payment_not_supported, Toast.LENGTH_SHORT).show()
        }
        findViewById<TextView>(R.id.btnCartPlaceOrder).setOnClickListener { onPlaceOrder() }

        renderTermsDisclaimer()
    }

    override fun onResume() {
        super.onResume()
        findViewById<TextView>(R.id.tvCartDeliveryAddressLine).text =
            DeliveryLocationSession.getAddress(this, defaultDeliveryAddress)
        renderCart()
    }

    /**
     * Re-renders every dynamic part of the cart from [CartSession]. Called on
     * resume so removing items from the [AlertDialog] or returning from
     * elsewhere always reflects the latest state.
     */
    private fun renderCart() {
        val lines = CartSession.lines(this)
        if (lines.isEmpty()) {
            Toast.makeText(this, R.string.cart_empty_message, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        renderMerchantHeader(lines.first())
        renderLines(lines)
        renderSummary(lines)
    }

    private fun renderMerchantHeader(firstLine: CartSession.CartLine) {
        val tvName = findViewById<TextView>(R.id.tvCartMerchantName)
        val tvAddress = findViewById<TextView>(R.id.tvCartMerchantAddress)
        val merchant = MerchantApprovalRepository
            .approvedMerchantByUsername(this, firstLine.merchantUsername)

        tvName.text = merchant?.merchantName?.ifBlank { firstLine.merchantName }
            ?: firstLine.merchantName
        val addressLine = listOfNotNull(
            merchant?.address?.takeIf { it.isNotBlank() },
            merchant?.city?.takeIf { it.isNotBlank() },
        ).joinToString(", ")
        if (addressLine.isNotBlank()) {
            tvAddress.text = addressLine
            tvAddress.visibility = View.VISIBLE
        } else {
            tvAddress.visibility = View.GONE
        }
    }

    private fun renderLines(lines: List<CartSession.CartLine>) {
        val container = findViewById<LinearLayout>(R.id.llCartLines)
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        lines.forEachIndexed { index, line ->
            val row = inflater.inflate(R.layout.item_cart_line, container, false)

            // Show one product row (no repetition); qty changes via +/-.
            row.findViewById<TextView>(R.id.tvCartLineName).text = line.productName

            // Unit price.
            row.findViewById<TextView>(R.id.tvCartLinePrice).text =
                "₱%.2f".format(line.pricePhp.toDouble())

            row.findViewById<TextView>(R.id.tvCartLineQty).text = line.qty.toString()

            row.findViewById<TextView>(R.id.btnCartQtyMinus).setOnClickListener {
                CartSession.setQtyAt(this, index, line.qty - 1)
                renderCart()
            }

            row.findViewById<TextView>(R.id.btnCartQtyPlus).setOnClickListener {
                CartSession.setQtyAt(this, index, line.qty + 1)
                renderCart()
            }

            container.addView(row)

            if (index < lines.size - 1) {
                val divider = View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1,
                    )
                    setBackgroundColor(ContextCompat.getColor(this@CartActivity, R.color.divider))
                }
                container.addView(divider)
            }
        }
    }

    private fun renderSummary(lines: List<CartSession.CartLine>) {
        val subtotal = lines.sumOf { it.pricePhp * it.qty }
        val total = subtotal + serviceFeePhp + deliveryFeePhp

        findViewById<TextView>(R.id.tvCartSummarySubtotal).text =
            "₱%.2f".format(subtotal.toDouble())
        findViewById<TextView>(R.id.tvCartSummaryServiceFee).text =
            "₱%.2f".format(serviceFeePhp.toDouble())
        findViewById<TextView>(R.id.tvCartSummaryDeliveryFee).text =
            "₱%.2f".format(deliveryFeePhp.toDouble())
        findViewById<TextView>(R.id.tvCartSummaryTotal).text =
            "₱%.2f".format(total.toDouble())
        findViewById<TextView>(R.id.tvCartBottomTotal).text =
            "Total: ₱%.2f".format(total.toDouble())
    }

    /**
     * Highlights "Terms & Conditions" in orange + underline inside the
     * disclaimer copy. The tap target is intentionally non-functional for
     * now — the legal page will land later.
     */
    private fun renderTermsDisclaimer() {
        val tv = findViewById<TextView>(R.id.tvCartTermsDisclaimer)
        val full = getString(R.string.cart_terms_disclaimer)
        val anchor = "Terms & Conditions"
        val span = SpannableString(full)
        val start = full.indexOf(anchor)
        if (start >= 0) {
            val end = start + anchor.length
            span.setSpan(
                ForegroundColorSpan(ContextCompat.getColor(this, R.color.auth_cta_orange)),
                start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            span.setSpan(UnderlineSpan(), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        tv.text = span
    }

    private fun onPlaceOrder() {
        val lines = CartSession.lines(this)
        if (lines.isEmpty()) {
            Toast.makeText(this, R.string.cart_empty_message, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val merchantUsername = lines.first().merchantUsername
        val merchantName = lines.first().merchantName
        if (merchantUsername.startsWith("demo:")) {
            Toast.makeText(this, R.string.cart_demo_place_order_unavailable, Toast.LENGTH_LONG).show()
            return
        }

        val customer = FirebaseAuth.getInstance().currentUser
        val customerEmail = customer?.email.orEmpty()
        val customerName = tempDeliveryName
        val deliveryAddress = DeliveryLocationSession.getAddress(this, defaultDeliveryAddress)
        val contactPhone = tempDeliveryPhone

        val merchant = MerchantApprovalRepository
            .approvedMerchantByUsername(this, merchantUsername)
        val deliveryArea = merchant?.deliveryArea?.ifBlank { merchant.city }
            ?.ifBlank { merchant.address } ?: deliveryAddress

        val noteFromDriver = findViewById<EditText>(R.id.etCartNoteToDriver).text.toString().trim()
        val orderItems = lines.map { line ->
            val name = if (noteFromDriver.isNotBlank() && line == lines.last()) {
                line.productName
            } else {
                line.productName
            }
            OrderItem(
                name = name,
                pricePhp = line.pricePhp,
                qty = line.qty,
            )
        }

        val subtotal = lines.sumOf { it.pricePhp * it.qty }
        val total = subtotal + serviceFeePhp + deliveryFeePhp

        when (val outcome = OrderRepository.createOrder(
            context = this,
            customerEmail = customerEmail,
            customerName = customerName,
            deliveryAddress = deliveryAddress,
            deliveryArea = deliveryArea,
            contactPhone = contactPhone,
            paymentMethod = "Cash",
            merchantUsername = merchantUsername,
            merchantName = merchantName,
            items = orderItems,
            deliveryFeePhp = deliveryFeePhp,
        )) {
            is Outcome.Ok -> {
                CartSession.clear(this)
                val intent = Intent(this, OrderConfirmationActivity::class.java).apply {
                    putExtra("EXTRA_ORDER_ID", outcome.value.id)
                    putExtra("EXTRA_NAME", customerName)
                    putExtra("EXTRA_ADDRESS", deliveryAddress)
                    putExtra("EXTRA_CONTACT", contactPhone)
                    putExtra("EXTRA_PAYMENT", "Cash")
                    putExtra("EXTRA_RESTAURANT", merchantName)
                    putExtra("EXTRA_TOTAL", "PHP %.2f".format(total.toDouble()))
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                startActivity(intent)
                finish()
            }
            is Outcome.Err -> {
                Toast.makeText(this, outcome.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun onDeliveryAddressClicked() {
        val view = layoutInflater.inflate(R.layout.dialog_change_location, null)
        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .create()

        view.findViewById<TextView>(R.id.btnChangeLocationCancel).setOnClickListener {
            dialog.dismiss()
        }
        view.findViewById<TextView>(R.id.btnChangeLocationProceed).setOnClickListener {
            CartSession.clear(this)
            dialog.dismiss()
            val currentAddress = findViewById<TextView>(R.id.tvCartDeliveryAddressLine).text.toString()
            val nextIntent = Intent(this, AddressChangeActivity::class.java).apply {
                putExtra(AddressChangeActivity.EXTRA_INITIAL_ADDRESS, currentAddress)
            }
            addressChangeLauncher.launch(nextIntent)
        }

        dialog.show()
    }
}
