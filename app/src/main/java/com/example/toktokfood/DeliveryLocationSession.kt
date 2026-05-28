package com.example.toktokfood

import android.content.Context
import com.example.toktokfood.firebase.FirebaseSync
import com.google.firebase.auth.FirebaseAuth

/**
 * Delivery location for the signed-in customer, stored in Firebase Realtime Database.
 */
object DeliveryLocationSession {
    private const val LOCAL_PREFS = "tt_delivery_location"
    private const val LOCAL_KEY = "address"

    private fun uid(): String? =
        FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() }

    fun getAddress(context: Context, fallback: String): String {
        val id = uid()
        if (id != null) {
            return FirebaseSync.deliveryAddress(id) ?: fallback
        }
        val prefs = context.applicationContext.getSharedPreferences(LOCAL_PREFS, Context.MODE_PRIVATE)
        return prefs.getString(LOCAL_KEY, null) ?: fallback
    }

    fun setAddress(context: Context, address: String) {
        val id = uid()
        if (id != null) {
            FirebaseSync.saveDeliveryAddress(id, address)
        } else {
            context.applicationContext.getSharedPreferences(LOCAL_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(LOCAL_KEY, address)
                .apply()
        }
    }
}
