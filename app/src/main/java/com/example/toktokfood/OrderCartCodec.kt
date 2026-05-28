package com.example.toktokfood

import org.json.JSONArray
import org.json.JSONObject

/**
 * Light JSON codec for serializing the customer's selected cart through
 * Intent extras (Menu → Cart → Checkout → OrderRepository.createOrder).
 */
object OrderCartCodec {
    const val EXTRA_CART_JSON = "extra_cart_json"
    const val EXTRA_PARTNER_USERNAME = "extra_partner_username"
    const val EXTRA_PARTNER_NAME = "extra_partner_name"
    const val EXTRA_PARTNER_AREA = "extra_partner_area"

    fun encode(items: List<OrderItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("name", item.name)
                    .put("pricePhp", item.pricePhp)
                    .put("qty", item.qty),
            )
        }
        return arr.toString()
    }

    fun decode(json: String?): List<OrderItem> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        OrderItem(
                            name = o.optString("name"),
                            pricePhp = o.optInt("pricePhp", 0),
                            qty = o.optInt("qty", 1),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
