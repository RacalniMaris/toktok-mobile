package com.example.toktokfood

import android.content.Intent
import android.location.Geocoder
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import java.util.Locale

/**
 * Temporary customer "change location" screen.
 *
 * Flow:
 *  1) user types -> show suggestions list
 *  2) user taps suggestion -> show map + drop-off details
 *  3) user taps Confirm -> returns selected address to caller
 *
 * Notes:
 *  - Suggestions are powered by [Geocoder.getFromLocationName] (best-effort).
 *  - Map is a real Google Map; panning updates the selected address via reverse geocode.
 */
class AddressChangeActivity : AppCompatActivity(), OnMapReadyCallback {

    companion object {
        const val EXTRA_INITIAL_ADDRESS = "extra_initial_address"
        const val EXTRA_RESULT_ADDRESS = "extra_result_address"
    }

    private val recipientName = "Vincent Arias"
    private val recipientPhone = "+63 9924593311"

    private val recentSearches = listOf(
        "Cebu City, Cebu, Philippines",
        "Cebu City, Banilad Campus, Gov. M. Cuenco Avenue, Cebu City, Cebu, Philippines",
    )

    private val savedAddresses = listOf(
        "Home\nPulharpabh Bridge Road, Cebu City, Cebu, Philippines, Cebu City, Cebu, Philippines"
    )

    private lateinit var etSearch: EditText
    private lateinit var llRecent: LinearLayout
    private lateinit var llSaved: LinearLayout
    private lateinit var llSuggestions: LinearLayout
    private lateinit var tvRecentTitle: TextView
    private lateinit var tvSavedTitle: TextView

    private lateinit var llSearchStep: View
    private lateinit var llMapStep: View

    private var selectedAddress: String = ""
    private var selectedLatLng: LatLng? = null
    private var map: GoogleMap? = null
    @Volatile private var reverseGeocodeInFlight = false

    private fun addSuggestionRow(container: LinearLayout, rowText: String, latLng: LatLng?) {
        val tv = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            this.text = rowText
            textSize = 13f
            setTextColor(getColorCompat(R.color.text_primary))
            setPadding(0, 12, 0, 12)
            setOnClickListener {
                selectedAddress = rowText
                selectedLatLng = latLng
                showMapStep()
            }
        }
        container.addView(tv)
    }

    private fun showMapStep() {
        llSearchStep.visibility = View.GONE
        llMapStep.visibility = View.VISIBLE

        val tvDropOffAddress = findViewById<TextView>(R.id.tvDropOffAddress)
        tvDropOffAddress.text = selectedAddress

        findViewById<TextView>(R.id.tvDropOffRecipientName).text = recipientName
        findViewById<TextView>(R.id.tvDropOffPhone).text = recipientPhone

        // Ensure the map is ready and centered on the selected location.
        val target = selectedLatLng ?: LatLng(10.3157, 123.8854) // Cebu fallback
        map?.let {
            it.moveCamera(CameraUpdateFactory.newLatLngZoom(target, 16f))
        }

        findViewById<TextView>(R.id.btnConfirmAddressDetails).setOnClickListener {
            val data = Intent().apply { putExtra(EXTRA_RESULT_ADDRESS, selectedAddress) }
            setResult(RESULT_OK, data)
            finish()
        }
    }

    private fun getColorCompat(resId: Int): Int = getResources().getColor(resId, theme)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_address_change)

        llSearchStep = findViewById(R.id.llAddressSearchStep)
        llMapStep = findViewById(R.id.llAddressMapStep)

        val btnBack = findViewById<TextView>(R.id.btnAddressBack)
        btnBack.setOnClickListener { finish() }

        etSearch = findViewById(R.id.etAddressSearch)
        llRecent = findViewById(R.id.llRecentSearchList)
        llSaved = findViewById(R.id.llSavedAddressesList)
        tvRecentTitle = findViewById(R.id.tvRecentSearchTitle)
        tvSavedTitle = findViewById(R.id.tvSavedAddressesTitle)
        llSuggestions = findViewById(R.id.llSuggestionsList)

        renderRecentAndSaved()
        renderSuggestions("") // empty -> suggestions hidden

        // Initialize map fragment early; it will be visible only in map step.
        (supportFragmentManager.findFragmentById(R.id.mapContainer) as? SupportMapFragment)
            ?.getMapAsync(this)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderSuggestions(s?.toString().orEmpty())
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // If user taps search button, just show suggestions from current text.
        findViewById<TextView>(R.id.btnAddressSearch).setOnClickListener {
            renderSuggestions(etSearch.text?.toString().orEmpty())
            Toast.makeText(this, "Showing suggestions.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderRecentAndSaved() {
        llRecent.removeAllViews()
        recentSearches.forEach { addr ->
            addSuggestionRow(llRecent, addr, null)
        }

        llSaved.removeAllViews()
        savedAddresses.forEach { saved ->
            // saved contains a multi-line string; show as-is but still clickable
            addSuggestionRow(llSaved, saved, null)
        }
    }

    private fun renderSuggestions(queryRaw: String) {
        val q = queryRaw.trim()
        llSuggestions.removeAllViews()

        if (q.isEmpty()) {
            llSuggestions.visibility = View.GONE
            tvRecentTitle.visibility = View.VISIBLE
            tvSavedTitle.visibility = View.VISIBLE
            llRecent.visibility = View.VISIBLE
            llSaved.visibility = View.VISIBLE
            // Default selected address for confirm flow:
            selectedAddress = DeliveryLocationSession.getAddress(
                this,
                "Talamban Times Square, Gov. M. Cuenco Avenue, Cebu City, Cebu, Philippines"
            )
            return
        }

        // When user types, show only suggestions (hide recent/saved blocks).
        tvRecentTitle.visibility = View.GONE
        tvSavedTitle.visibility = View.GONE
        llRecent.visibility = View.GONE
        llSaved.visibility = View.GONE

        llSuggestions.visibility = View.VISIBLE

        // Geocode in background so typing stays smooth.
        Thread {
            val geocoder = Geocoder(this@AddressChangeActivity, Locale.getDefault())
            val results = try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(q, 6)
            } catch (_: Exception) {
                emptyList()
            }.orEmpty()

            runOnUiThread {
                llSuggestions.removeAllViews()
                if (results.isEmpty()) {
                    addSuggestionRow(llSuggestions, "No results for \"$q\"", null)
                    return@runOnUiThread
                }
                results.forEach { addr ->
                    val line = (0..addr.maxAddressLineIndex)
                        .mapNotNull { i -> addr.getAddressLine(i) }
                        .joinToString(", ")
                        .ifBlank { addr.featureName ?: q }
                    val latLng = LatLng(addr.latitude, addr.longitude)
                    addSuggestionRow(llSuggestions, line, latLng)
                }
                val first = results.first()
                selectedAddress = (0..first.maxAddressLineIndex)
                    .mapNotNull { i -> first.getAddressLine(i) }
                    .joinToString(", ")
                    .ifBlank { first.featureName ?: q }
                selectedLatLng = LatLng(first.latitude, first.longitude)
            }
        }.start()
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        googleMap.uiSettings.isMapToolbarEnabled = false
        googleMap.uiSettings.isMyLocationButtonEnabled = false

        googleMap.setOnCameraIdleListener {
            val center = googleMap.cameraPosition.target
            reverseGeocodeCenter(center)
        }
    }

    private fun reverseGeocodeCenter(center: LatLng) {
        if (reverseGeocodeInFlight) return
        reverseGeocodeInFlight = true
        Thread {
            val geocoder = Geocoder(this@AddressChangeActivity, Locale.getDefault())
            val best = try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(center.latitude, center.longitude, 1)
            } catch (_: Exception) {
                emptyList()
            }.orEmpty().firstOrNull()

            val line = best?.let { a ->
                (0..a.maxAddressLineIndex).mapNotNull { i -> a.getAddressLine(i) }.joinToString(", ")
            }.orEmpty()

            runOnUiThread {
                reverseGeocodeInFlight = false
                if (line.isNotBlank()) {
                    selectedAddress = line
                    selectedLatLng = center
                    findViewById<TextView>(R.id.tvDropOffAddress).text = line
                }
            }
        }.start()
    }
}

