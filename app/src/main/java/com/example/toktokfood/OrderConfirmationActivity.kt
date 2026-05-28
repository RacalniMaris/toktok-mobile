package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class OrderConfirmationActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_confirmation)

        // Find all TextViews
        val tvOrderId = findViewById<TextView>(R.id.tvOrderId)
        val tvName = findViewById<TextView>(R.id.tvName)
        val tvAddress = findViewById<TextView>(R.id.tvAddress)
        val tvContact = findViewById<TextView>(R.id.tvContact)
        val tvPayment = findViewById<TextView>(R.id.tvPayment)
        val tvRestaurant = findViewById<TextView>(R.id.tvRestaurant)
        val tvTotal = findViewById<TextView>(R.id.tvTotal)

        // Receive ALL data from CheckOutActivity via Intent extras
        val orderId = intent.getStringExtra("EXTRA_ORDER_ID") ?: "N/A"
        val name = intent.getStringExtra("EXTRA_NAME") ?: "N/A"
        val address = intent.getStringExtra("EXTRA_ADDRESS") ?: "N/A"
        val contact = intent.getStringExtra("EXTRA_CONTACT") ?: "N/A"
        val payment = intent.getStringExtra("EXTRA_PAYMENT") ?: "N/A"
        val restaurantName = intent.getStringExtra("EXTRA_RESTAURANT") ?: "N/A"
        val orderTotal = intent.getStringExtra("EXTRA_TOTAL") ?: "N/A"

        // Display the received data on screen
        tvOrderId.text = orderId
        tvName.text = name
        tvAddress.text = address
        tvContact.text = contact
        tvPayment.text = payment
        tvRestaurant.text = restaurantName
        tvTotal.text = orderTotal

        // Track My Order button → go to TrackingActivity, pass data via Intent extras
        val btnTrackOrder = findViewById<Button>(R.id.btnTrackOrder)
        btnTrackOrder.setOnClickListener {
            val intent = Intent(this, TrackingActivity::class.java)
            intent.putExtra("EXTRA_ORDER_ID", orderId)
            intent.putExtra("EXTRA_RESTAURANT", restaurantName)
            startActivity(intent)
        }
    }
}
