package com.example.toktokfood

import android.content.Context
import com.example.toktokfood.firebase.FirebaseSync
import com.google.firebase.auth.FirebaseAuth

/**
 * Session-level cart stored in Firebase Realtime Database (per Firebase Auth uid).
 */
object CartSession {
    data class CartLine(
        val productId: String,
        val productName: String,
        val pricePhp: Int,
        val qty: Int,
        val merchantUsername: String,
        val merchantName: String,
        val notes: String = "",
        val addedAtMillis: Long = System.currentTimeMillis(),
    )

    private fun ownerKey(context: Context): String? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        return uid?.takeIf { it.isNotBlank() }
    }

    /** Guest carts stay on device only until the user signs in. */
    private const val GUEST_PREFS = "tt_cart_session_guest"
    private const val GUEST_KEY = "items"

    fun lines(context: Context): List<CartLine> {
        val uid = ownerKey(context)
        if (uid != null) return FirebaseSync.cartLines(uid)
        return readGuestCart(context)
    }

    private fun save(context: Context, lines: List<CartLine>) {
        val uid = ownerKey(context)
        if (uid != null) {
            FirebaseSync.saveCart(uid, lines)
        } else {
            writeGuestCart(context, lines)
        }
    }

    fun add(context: Context, line: CartLine) {
        val existing = lines(context)
        val current = if (existing.isNotEmpty() &&
            existing.first().merchantUsername != line.merchantUsername
        ) {
            emptyList()
        } else {
            existing
        }

        val mergedKey = (line.productId.ifBlank { line.productName }).trim()

        val updated = current.map { existingLine ->
            val existingKey =
                existingLine.productId.ifBlank { existingLine.productName }.trim()
            if (existingLine.merchantUsername == line.merchantUsername && existingKey == mergedKey) {
                existingLine.copy(
                    qty = existingLine.qty + line.qty,
                    notes = if (line.notes.isNotBlank()) line.notes else existingLine.notes,
                    addedAtMillis = System.currentTimeMillis(),
                )
            } else existingLine
        }.toMutableList()

        if (updated.none {
                it.merchantUsername == line.merchantUsername &&
                    (it.productId.ifBlank { it.productName }.trim() == mergedKey)
            }
        ) {
            updated.add(line)
        }

        save(context, updated)
    }

    fun count(context: Context): Int = lines(context).size

    fun subtotalPhp(context: Context): Int =
        lines(context).sumOf { it.pricePhp * it.qty }

    fun removeAt(context: Context, index: Int) {
        val current = lines(context).toMutableList()
        if (index !in current.indices) return
        current.removeAt(index)
        save(context, current)
    }

    fun setQtyAt(context: Context, index: Int, qty: Int) {
        val current = lines(context).toMutableList()
        if (index !in current.indices) return
        val newQty = qty.coerceAtLeast(0)
        if (newQty == 0) {
            current.removeAt(index)
        } else {
            val old = current[index]
            current[index] = old.copy(qty = newQty)
        }
        save(context, current)
    }

    fun clear(context: Context) {
        save(context, emptyList())
    }

    private fun readGuestCart(context: Context): List<CartLine> {
        val raw = context.applicationContext.getSharedPreferences(GUEST_PREFS, Context.MODE_PRIVATE)
            .getString(GUEST_KEY, null) ?: return emptyList()
        return try {
            org.json.JSONArray(raw).let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            CartLine(
                                productId = obj.optString("productId"),
                                productName = obj.optString("productName"),
                                pricePhp = obj.optInt("pricePhp"),
                                qty = obj.optInt("qty"),
                                merchantUsername = obj.optString("merchantUsername"),
                                merchantName = obj.optString("merchantName"),
                                notes = obj.optString("notes"),
                                addedAtMillis = obj.optLong("addedAtMillis"),
                            ),
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeGuestCart(context: Context, lines: List<CartLine>) {
        val arr = org.json.JSONArray()
        lines.forEach { line ->
            arr.put(
                org.json.JSONObject().apply {
                    put("productId", line.productId)
                    put("productName", line.productName)
                    put("pricePhp", line.pricePhp)
                    put("qty", line.qty)
                    put("merchantUsername", line.merchantUsername)
                    put("merchantName", line.merchantName)
                    put("notes", line.notes)
                    put("addedAtMillis", line.addedAtMillis)
                },
            )
        }
        context.applicationContext.getSharedPreferences(GUEST_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(GUEST_KEY, arr.toString())
            .apply()
    }
}
