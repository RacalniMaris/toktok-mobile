package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class CheckOutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_check_out)

        val restaurantName = intent.getStringExtra("EXTRA_RESTAURANT") ?: ""
        val subtotal = intent.getIntExtra("EXTRA_SUBTOTAL", 0)
        val deliveryFee = intent.getIntExtra("EXTRA_DELIVERY_FEE", 0)
        val total = intent.getIntExtra("EXTRA_TOTAL", 0)
        val cartItems = OrderCartCodec.decode(intent.getStringExtra(OrderCartCodec.EXTRA_CART_JSON))
        val partnerUsername = intent.getStringExtra(OrderCartCodec.EXTRA_PARTNER_USERNAME)
        val partnerName = intent.getStringExtra(OrderCartCodec.EXTRA_PARTNER_NAME) ?: restaurantName
        val partnerArea = intent.getStringExtra(OrderCartCodec.EXTRA_PARTNER_AREA).orEmpty()

        findViewById<TextView>(R.id.tvSubtotal).text = "PHP $subtotal"
        findViewById<TextView>(R.id.tvDeliveryFee).text = if (deliveryFee == 0) "FREE" else "PHP $deliveryFee"
        findViewById<TextView>(R.id.tvTotal).text = "PHP $total"
        findViewById<TextView>(R.id.tvRestaurantLabel).text = "From: $restaurantName"

        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etAddress = findViewById<EditText>(R.id.etAddress)
        val etContactNumber = findViewById<EditText>(R.id.etContactNumber)
        val rgPayment = findViewById<RadioGroup>(R.id.rgPayment)
        val btnConfirmOrder = findViewById<Button>(R.id.btnConfirmOrder)

        // Pre-fill name from the signed-in customer when we have it.
        FirebaseAuth.getInstance().currentUser?.displayName?.takeIf { it.isNotBlank() }?.let {
            etFullName.setText(it)
        }

        btnConfirmOrder.setOnClickListener {
            val name = etFullName.text.toString().trim()
            val address = etAddress.text.toString().trim()
            val contact = etContactNumber.text.toString().trim()

            if (name.isEmpty() || address.isEmpty() || contact.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedId = rgPayment.checkedRadioButtonId
            val payment = findViewById<RadioButton>(selectedId)?.text?.toString() ?: "Cash"

            val orderId: String

            if (partnerUsername != null) {
                // Real partner — push through the order repository so the
                // merchant sees pending_merchant, riders can be matched, etc.
                val customerEmail = FirebaseAuth.getInstance().currentUser?.email.orEmpty()
                val outcome = OrderRepository.createOrder(
                    context = this,
                    customerEmail = customerEmail,
                    customerName = name,
                    deliveryAddress = address,
                    deliveryArea = partnerArea.ifBlank { address },
                    contactPhone = contact,
                    paymentMethod = payment,
                    merchantUsername = partnerUsername,
                    merchantName = partnerName,
                    items = cartItems,
                    deliveryFeePhp = deliveryFee,
                )
                when (outcome) {
                    is Outcome.Ok -> orderId = outcome.value.id
                    is Outcome.Err -> {
                        Toast.makeText(this, outcome.message, Toast.LENGTH_LONG).show()
                        return@setOnClickListener
                    }
                }
            } else {
                // Demo/static restaurant — preserve legacy behavior.
                orderId = "TF-${System.currentTimeMillis()}"
            }

            val intent = Intent(this, OrderConfirmationActivity::class.java)
            intent.putExtra("EXTRA_ORDER_ID", orderId)
            intent.putExtra("EXTRA_NAME", name)
            intent.putExtra("EXTRA_ADDRESS", address)
            intent.putExtra("EXTRA_CONTACT", contact)
            intent.putExtra("EXTRA_PAYMENT", payment)
            intent.putExtra("EXTRA_RESTAURANT", restaurantName)
            intent.putExtra("EXTRA_TOTAL", "PHP $total")
            startActivity(intent)
        }
    }
}
