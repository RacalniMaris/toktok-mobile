package com.example.toktokfood

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Order tracking screen.
 *
 * For real partner orders the screen subscribes to the order's [OrderStatus]
 * via short polling of [OrderRepository]. The four visual steps map to:
 *
 *   1. Order placed         (always lit on entry)
 *   2. Merchant confirmed   (status >= AWAITING_RIDER)
 *   3. Rider on the way     (status >= ON_THE_WAY)
 *   4. Delivered            (status == DELIVERED)
 */
class TrackingActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var runnable: Runnable

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tracking)

        val orderId = intent.getStringExtra("EXTRA_ORDER_ID") ?: "N/A"
        Toast.makeText(this, "Tracking: $orderId", Toast.LENGTH_SHORT).show()

        renderForOrder(orderId)
        runnable = object : Runnable {
            override fun run() {
                renderForOrder(orderId)
                handler.postDelayed(this, 5_000)
            }
        }
        handler.postDelayed(runnable, 5_000)

        findViewById<Button>(R.id.btnBackToMenu).setOnClickListener {
            startActivity(
                Intent(this, HomeActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                },
            )
            finish()
        }
    }

    private fun renderForOrder(orderId: String) {
        val order = OrderRepository.getById(this, orderId)
        val tvETA = findViewById<TextView>(R.id.tvETA)

        val dot1 = findViewById<View>(R.id.dot1)
        val dot2 = findViewById<View>(R.id.dot2)
        val dot3 = findViewById<View>(R.id.dot3)
        val dot4 = findViewById<View>(R.id.dot4)
        val tvStep1 = findViewById<TextView>(R.id.tvStep1)
        val tvStep2 = findViewById<TextView>(R.id.tvStep2)
        val tvStep3 = findViewById<TextView>(R.id.tvStep3)
        val tvStep4 = findViewById<TextView>(R.id.tvStep4)
        val tvStep1Time = findViewById<TextView>(R.id.tvStep1Time)
        val tvStep2Time = findViewById<TextView>(R.id.tvStep2Time)
        val tvStep3Time = findViewById<TextView>(R.id.tvStep3Time)
        val tvStep4Time = findViewById<TextView>(R.id.tvStep4Time)
        val line1 = findViewById<View>(R.id.line1)
        val line2 = findViewById<View>(R.id.line2)
        val line3 = findViewById<View>(R.id.line3)

        val activeStep = when (order?.status) {
            OrderStatus.PENDING_MERCHANT -> 1
            OrderStatus.AWAITING_RIDER -> 2
            OrderStatus.ON_THE_WAY -> 3
            OrderStatus.DELIVERED -> 4
            null -> 1
        }
        val eta = when (order?.status) {
            OrderStatus.PENDING_MERCHANT -> "Waiting for merchant"
            OrderStatus.AWAITING_RIDER -> "Finding a rider"
            OrderStatus.ON_THE_WAY -> "On the way"
            OrderStatus.DELIVERED -> "Delivered"
            null -> "~25 min"
        }
        tvETA.text = eta

        val dots = listOf(dot1, dot2, dot3, dot4)
        val labels = listOf(tvStep1, tvStep2, tvStep3, tvStep4)
        val times = listOf(tvStep1Time, tvStep2Time, tvStep3Time, tvStep4Time)
        val lines = listOf(line1, line2, line3)
        val greenColor = ContextCompat.getColor(this, R.color.green_success)

        for (i in dots.indices) {
            val on = i + 1 <= activeStep
            dots[i].setBackgroundResource(if (on) R.drawable.bg_dot_green else R.drawable.bg_dot_grey)
            labels[i].setTextColor(if (on) greenColor else ContextCompat.getColor(this, R.color.text_secondary))
            labels[i].setTypeface(null, if (on) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            times[i].text = if (on) "Done" else "Waiting"
            times[i].setTextColor(if (on) greenColor else ContextCompat.getColor(this, R.color.grey_mid))
        }
        for (i in lines.indices) {
            val on = i + 2 <= activeStep
            lines[i].setBackgroundColor(
                if (on) greenColor else ContextCompat.getColor(this, R.color.divider),
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(runnable)
    }
}
