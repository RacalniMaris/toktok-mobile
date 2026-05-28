package com.example.toktokfood.firebase

import android.content.Context
import com.example.toktokfood.MerchantApprovalRequest
import com.example.toktokfood.MerchantApprovalStatus
import com.example.toktokfood.MerchantMenuItemDraft
import com.example.toktokfood.Order
import com.example.toktokfood.Product
import com.example.toktokfood.RiderApprovalRequest
import com.example.toktokfood.RiderApprovalStatus
import com.google.firebase.database.FirebaseDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

/**
 * One-time upload of legacy SharedPreferences data into Realtime Database.
 * Runs before listeners attach so migrated rows appear on the first snapshot.
 */
internal object LocalDataMigration {
    private val migrated = AtomicBoolean(false)

    fun migrateIfNeeded(context: Context) {
        if (!migrated.compareAndSet(false, true)) return
        val db = FirebaseDatabase.getInstance().reference

        migrateOrders(context, db)
        migrateMerchantApprovals(context, db)
        migrateRiderApprovals(context, db)
        migrateProducts(context, db)
        migrateMerchantAccounts(context, db)
        migrateRiderAccounts(context, db)
    }

    private fun migrateOrders(context: Context, db: com.google.firebase.database.DatabaseReference) {
        val local = readLocalOrders(context)
        if (local.isEmpty()) return
        local.forEach { order ->
            db.child(FirebasePaths.ORDERS).child(order.id).setValue(FirebaseMappers.orderToMap(order))
        }
    }

    private fun migrateMerchantApprovals(context: Context, db: com.google.firebase.database.DatabaseReference) {
        val local = readLocalMerchantApprovals(context)
        if (local.isEmpty()) return
        local.forEach { req ->
            db.child(FirebasePaths.MERCHANT_APPROVALS).child(req.id)
                .setValue(FirebaseMappers.merchantApprovalToMap(req))
        }
    }

    private fun migrateRiderApprovals(context: Context, db: com.google.firebase.database.DatabaseReference) {
        val local = readLocalRiderApprovals(context)
        if (local.isEmpty()) return
        local.forEach { req ->
            db.child(FirebasePaths.RIDER_APPROVALS).child(req.id)
                .setValue(FirebaseMappers.riderApprovalToMap(req))
        }
    }

    private fun migrateProducts(context: Context, db: com.google.firebase.database.DatabaseReference) {
        val local = readLocalProducts(context)
        if (local.isEmpty()) return
        local.forEach { product ->
            db.child(FirebasePaths.PRODUCTS).child(product.id)
                .setValue(FirebaseMappers.productToMap(product))
        }
    }

    private fun migrateMerchantAccounts(context: Context, db: com.google.firebase.database.DatabaseReference) {
        val raw = context.getSharedPreferences("toktok_merchant_accounts_v1", Context.MODE_PRIVATE)
            .getString("rows", null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val login = o.optString("login")
                if (login.isBlank()) continue
                db.child(FirebasePaths.MERCHANT_ACCOUNTS).child(login.lowercase()).setValue(
                    mapOf(
                        "login" to login,
                        "password" to o.optString("password"),
                        "role" to "Merchant",
                    ),
                )
            }
        } catch (_: Exception) {
            Unit
        }
    }

    private fun migrateRiderAccounts(context: Context, db: com.google.firebase.database.DatabaseReference) {
        val raw = context.getSharedPreferences("toktok_rider_accounts_v1", Context.MODE_PRIVATE)
            .getString("rows", null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val login = o.optString("login")
                if (login.isBlank()) continue
                db.child(FirebasePaths.RIDER_ACCOUNTS).child(login.lowercase()).setValue(
                    mapOf(
                        "login" to login,
                        "password" to o.optString("password"),
                        "role" to "Rider",
                    ),
                )
            }
        } catch (_: Exception) {
            Unit
        }
    }

    // Read legacy prefs directly (same shape as old repositories).
    private fun readLocalOrders(context: Context): List<Order> {
        val raw = context.getSharedPreferences("toktok_orders", Context.MODE_PRIVATE)
            .getString("rows", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val itemsArr = o.optJSONArray("items") ?: JSONArray()
                    val items = buildList {
                        for (j in 0 until itemsArr.length()) {
                            val it = itemsArr.optJSONObject(j) ?: continue
                            add(
                                com.example.toktokfood.OrderItem(
                                    name = it.optString("name"),
                                    pricePhp = it.optInt("pricePhp", 0),
                                    qty = it.optInt("qty", 1),
                                ),
                            )
                        }
                    }
                    add(
                        Order(
                            id = o.getString("id"),
                            customerEmail = o.optString("customerEmail"),
                            customerName = o.optString("customerName"),
                            deliveryAddress = o.optString("deliveryAddress"),
                            deliveryArea = o.optString("deliveryArea"),
                            contactPhone = o.optString("contactPhone"),
                            paymentMethod = o.optString("paymentMethod"),
                            merchantUsername = o.optString("merchantUsername"),
                            merchantName = o.optString("merchantName"),
                            items = items,
                            subtotalPhp = o.optInt("subtotalPhp", 0),
                            deliveryFeePhp = o.optInt("deliveryFeePhp", 0),
                            totalPhp = o.optInt("totalPhp", 0),
                            status = com.example.toktokfood.OrderStatus.fromWire(o.optString("status")),
                            assignedRiderUsername = o.optString("assignedRiderUsername").takeIf { it.isNotBlank() },
                            createdAtMillis = o.optLong("createdAtMillis"),
                            updatedAtMillis = o.optLong("updatedAtMillis"),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun readLocalMerchantApprovals(context: Context): List<MerchantApprovalRequest> {
        val raw = context.getSharedPreferences("toktok_merchant_approvals", Context.MODE_PRIVATE)
            .getString("requests", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    fromMerchantJson(arr.optJSONObject(i) ?: continue)?.let { add(it) }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun readLocalRiderApprovals(context: Context): List<RiderApprovalRequest> {
        val raw = context.getSharedPreferences("toktok_rider_approvals", Context.MODE_PRIVATE)
            .getString("requests", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    fromRiderJson(arr.optJSONObject(i) ?: continue)?.let { add(it) }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fromMerchantJson(o: JSONObject): MerchantApprovalRequest? = try {
        val itemsJson = o.getJSONArray("items")
        val items = buildList {
            for (i in 0 until itemsJson.length()) {
                val it = itemsJson.optJSONObject(i) ?: continue
                add(
                    MerchantMenuItemDraft(
                        name = it.optString("name"),
                        description = it.optString("description"),
                        pricePhp = it.optInt("pricePhp", 99),
                        imageFilePath = it.optString("imageFilePath"),
                    ),
                )
            }
        }
        MerchantApprovalRequest(
            id = o.getString("id"),
            merchantAccountId = o.getString("merchantAccountId"),
            merchantName = o.getString("merchantName"),
            logoFilePath = o.optString("logoFilePath"),
            items = items,
            status = MerchantApprovalStatus.fromRaw(o.optString("status")),
            submittedAtMillis = o.optLong("submittedAtMillis"),
            adminNote = o.optString("adminNote"),
            partnershipType = o.optString("partnershipType"),
            contactName = o.optString("contactName"),
            contactPhone = o.optString("contactPhone"),
            contactEmail = o.optString("contactEmail"),
            city = o.optString("city"),
            address = o.optString("address"),
            numOutlets = o.optInt("numOutlets", 1),
            deliveryArea = o.optString("deliveryArea"),
        )
    } catch (_: Exception) {
        null
    }

    private fun fromRiderJson(o: JSONObject): RiderApprovalRequest? = try {
        RiderApprovalRequest(
            id = o.getString("id"),
            riderUsername = o.optString("riderUsername"),
            name = o.optString("name"),
            phone = o.optString("phone"),
            email = o.optString("email"),
            vehicleType = o.optString("vehicleType"),
            plateNumber = o.optString("plateNumber"),
            vehicleColor = o.optString("vehicleColor"),
            serviceArea = o.optString("serviceArea"),
            status = RiderApprovalStatus.fromRaw(o.optString("status")),
            submittedAtMillis = o.optLong("submittedAtMillis"),
            adminNote = o.optString("adminNote"),
        )
    } catch (_: Exception) {
        null
    }

    private fun readLocalProducts(context: Context): List<Product> {
        val raw = context.getSharedPreferences("toktok_products", Context.MODE_PRIVATE)
            .getString("rows", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        Product(
                            id = o.getString("id"),
                            merchantUsername = o.optString("merchantUsername"),
                            name = o.optString("name"),
                            pricePhp = o.optInt("pricePhp", 0),
                            description = o.optString("description"),
                            imageFilePath = o.optString("imageFilePath"),
                            updatedAtMillis = o.optLong("updatedAtMillis"),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
