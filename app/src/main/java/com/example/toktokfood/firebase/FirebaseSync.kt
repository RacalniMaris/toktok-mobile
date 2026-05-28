package com.example.toktokfood.firebase

import android.content.Context
import com.example.toktokfood.AdminCredentials
import com.example.toktokfood.CartSession
import com.example.toktokfood.MerchantApprovalRequest
import com.example.toktokfood.Order
import com.example.toktokfood.Product
import com.example.toktokfood.RiderApprovalRequest
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Central Realtime Database sync hub.
 *
 * Attaches [ValueEventListener]s on app start and keeps in-memory caches so
 * existing repository APIs can keep reading synchronously while every write
 * is mirrored to Firebase.
 */
object FirebaseSync {
    private val started = AtomicBoolean(false)
    private val db by lazy { FirebaseDatabase.getInstance() }

    private val orders = ConcurrentHashMap<String, Order>()
    private val merchantApprovals = ConcurrentHashMap<String, MerchantApprovalRequest>()
    private val riderApprovals = ConcurrentHashMap<String, RiderApprovalRequest>()
    private val products = ConcurrentHashMap<String, Product>()
    private val merchantAccounts = ConcurrentHashMap<String, AccountRow>()
    private val riderAccounts = ConcurrentHashMap<String, AccountRow>()
    private val carts = ConcurrentHashMap<String, List<CartSession.CartLine>>()
    private val deliveryAddresses = ConcurrentHashMap<String, String>()

    @Volatile
    private var adminUsername: String = AdminCredentials.USERNAME

    @Volatile
    private var adminPassword: String = AdminCredentials.PASSWORD

    data class AccountRow(val login: String, val password: String)

    fun start(context: Context) {
        if (!started.compareAndSet(false, true)) return

        db.getReference(FirebasePaths.ORDERS).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                orders.clear()
                snapshot.children.forEach { child ->
                    FirebaseMappers.orderFromSnapshot(child)?.let { orders[it.id] = it }
                }
            }
            override fun onCancelled(error: DatabaseError) = Unit
        })

        db.getReference(FirebasePaths.MERCHANT_APPROVALS).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                merchantApprovals.clear()
                snapshot.children.forEach { child ->
                    FirebaseMappers.merchantApprovalFromSnapshot(child)?.let { merchantApprovals[it.id] = it }
                }
            }
            override fun onCancelled(error: DatabaseError) = Unit
        })

        db.getReference(FirebasePaths.RIDER_APPROVALS).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                riderApprovals.clear()
                snapshot.children.forEach { child ->
                    FirebaseMappers.riderApprovalFromSnapshot(child)?.let { riderApprovals[it.id] = it }
                }
            }
            override fun onCancelled(error: DatabaseError) = Unit
        })

        db.getReference(FirebasePaths.PRODUCTS).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                products.clear()
                snapshot.children.forEach { child ->
                    FirebaseMappers.productFromSnapshot(child)?.let { products[it.id] = it }
                }
            }
            override fun onCancelled(error: DatabaseError) = Unit
        })

        db.getReference(FirebasePaths.MERCHANT_ACCOUNTS).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                merchantAccounts.clear()
                snapshot.children.forEach { child ->
                    val login = child.child("login").getValue(String::class.java) ?: child.key ?: return@forEach
                    val password = child.child("password").getValue(String::class.java).orEmpty()
                    val key = login.lowercase()
                    if (key == LEGACY_MERCHANT_LOGIN) {
                        child.ref.removeValue()
                        return@forEach
                    }
                    merchantAccounts[key] = AccountRow(login, password)
                }
            }
            override fun onCancelled(error: DatabaseError) = Unit
        })

        db.getReference(FirebasePaths.RIDER_ACCOUNTS).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                riderAccounts.clear()
                snapshot.children.forEach { child ->
                    val login = child.child("login").getValue(String::class.java) ?: child.key ?: return@forEach
                    val password = child.child("password").getValue(String::class.java).orEmpty()
                    val key = login.lowercase()
                    if (key == LEGACY_RIDER_LOGIN) {
                        child.ref.removeValue()
                        return@forEach
                    }
                    riderAccounts[key] = AccountRow(login, password)
                }
            }
            override fun onCancelled(error: DatabaseError) = Unit
        })

        db.getReference(FirebasePaths.ADMIN_CONFIG).child("default").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    seedAdminConfig()
                    return
                }
                adminUsername = snapshot.child("username").getValue(String::class.java) ?: AdminCredentials.USERNAME
                adminPassword = snapshot.child("password").getValue(String::class.java) ?: AdminCredentials.PASSWORD
            }
            override fun onCancelled(error: DatabaseError) = Unit
        })

        db.getReference(FirebasePaths.CARTS).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                carts.clear()
                snapshot.children.forEach { child ->
                    val uid = child.key ?: return@forEach
                    carts[uid] = FirebaseMappers.cartLinesFromSnapshot(child)
                }
            }
            override fun onCancelled(error: DatabaseError) = Unit
        })

        db.getReference(FirebasePaths.DELIVERY_LOCATIONS).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                deliveryAddresses.clear()
                snapshot.children.forEach { child ->
                    val uid = child.key ?: return@forEach
                    val address = child.child("address").getValue(String::class.java).orEmpty()
                    if (address.isNotBlank()) deliveryAddresses[uid] = address
                }
            }
            override fun onCancelled(error: DatabaseError) = Unit
        })
    }

    // -----------------------------------------------------------------------
    // Orders
    // -----------------------------------------------------------------------

    fun allOrders(): List<Order> = orders.values.sortedByDescending { it.createdAtMillis }

    fun getOrder(id: String): Order? = orders[id]

    fun saveOrder(order: Order) {
        orders[order.id] = order
        db.getReference(FirebasePaths.ORDERS).child(order.id).setValue(FirebaseMappers.orderToMap(order))
    }

    fun replaceOrder(order: Order) = saveOrder(order)

    // -----------------------------------------------------------------------
    // Merchant approvals
    // -----------------------------------------------------------------------

    fun allMerchantApprovals(): List<MerchantApprovalRequest> =
        merchantApprovals.values.sortedByDescending { it.submittedAtMillis }

    fun getMerchantApproval(id: String): MerchantApprovalRequest? = merchantApprovals[id]

    fun saveMerchantApproval(request: MerchantApprovalRequest) {
        merchantApprovals[request.id] = request
        db.getReference(FirebasePaths.MERCHANT_APPROVALS)
            .child(request.id)
            .setValue(FirebaseMappers.merchantApprovalToMap(request))
    }

    fun saveAllMerchantApprovals(list: List<MerchantApprovalRequest>) {
        merchantApprovals.clear()
        list.forEach { merchantApprovals[it.id] = it }
        val updates = list.associate { it.id to FirebaseMappers.merchantApprovalToMap(it) }
        db.getReference(FirebasePaths.MERCHANT_APPROVALS).setValue(updates)
    }

    fun deleteMerchantApproval(id: String) {
        merchantApprovals.remove(id)
        db.getReference(FirebasePaths.MERCHANT_APPROVALS).child(id).removeValue()
    }

    // -----------------------------------------------------------------------
    // Rider approvals
    // -----------------------------------------------------------------------

    fun allRiderApprovals(): List<RiderApprovalRequest> =
        riderApprovals.values.sortedByDescending { it.submittedAtMillis }

    fun getRiderApproval(id: String): RiderApprovalRequest? = riderApprovals[id]

    fun saveRiderApproval(request: RiderApprovalRequest) {
        riderApprovals[request.id] = request
        db.getReference(FirebasePaths.RIDER_APPROVALS)
            .child(request.id)
            .setValue(FirebaseMappers.riderApprovalToMap(request))
    }

    fun saveAllRiderApprovals(list: List<RiderApprovalRequest>) {
        riderApprovals.clear()
        list.forEach { riderApprovals[it.id] = it }
        val updates = list.associate { it.id to FirebaseMappers.riderApprovalToMap(it) }
        db.getReference(FirebasePaths.RIDER_APPROVALS).setValue(updates)
    }

    fun deleteRiderApproval(id: String) {
        riderApprovals.remove(id)
        db.getReference(FirebasePaths.RIDER_APPROVALS).child(id).removeValue()
    }

    // -----------------------------------------------------------------------
    // Products
    // -----------------------------------------------------------------------

    fun allProducts(): List<Product> = products.values.toList()

    fun getProduct(id: String): Product? = products[id]

    fun saveProduct(product: Product) {
        products[product.id] = product
        db.getReference(FirebasePaths.PRODUCTS)
            .child(product.id)
            .setValue(FirebaseMappers.productToMap(product))
    }

    fun deleteProduct(id: String) {
        products.remove(id)
        db.getReference(FirebasePaths.PRODUCTS).child(id).removeValue()
    }

    // -----------------------------------------------------------------------
    // Portal accounts (merchant / rider / admin — not Firebase Auth)
    // -----------------------------------------------------------------------

    fun verifyMerchant(login: String, password: String): String? {
        val row = merchantAccounts[login.trim().lowercase()] ?: return null
        return if (row.password == password) row.login else null
    }

    fun registerMerchant(login: String, password: String): Boolean {
        val key = login.trim().lowercase()
        if (merchantAccounts.containsKey(key)) return false
        val row = AccountRow(login.trim(), password)
        merchantAccounts[key] = row
        db.getReference(FirebasePaths.MERCHANT_ACCOUNTS).child(key).setValue(
            mapOf(
                "login" to row.login,
                "password" to row.password,
                "role" to "Merchant",
            ),
        )
        return true
    }

    fun verifyRider(login: String, password: String): String? {
        val row = riderAccounts[login.trim().lowercase()] ?: return null
        return if (row.password == password) row.login else null
    }

    fun registerRider(login: String, password: String): Boolean {
        val key = login.trim().lowercase()
        if (riderAccounts.containsKey(key)) return false
        val row = AccountRow(login.trim(), password)
        riderAccounts[key] = row
        db.getReference(FirebasePaths.RIDER_ACCOUNTS).child(key).setValue(
            mapOf(
                "login" to row.login,
                "password" to row.password,
                "role" to "Rider",
            ),
        )
        return true
    }

    fun verifyAdmin(login: String, password: String): Boolean =
        adminUsername.equals(login.trim(), ignoreCase = true) && adminPassword == password

    // -----------------------------------------------------------------------
    // Customer cart + delivery location (keyed by Firebase Auth uid)
    // -----------------------------------------------------------------------

    fun cartLines(uid: String): List<CartSession.CartLine> = carts[uid].orEmpty()

    fun saveCart(uid: String, lines: List<CartSession.CartLine>) {
        if (lines.isEmpty()) {
            carts.remove(uid)
            db.getReference(FirebasePaths.CARTS).child(uid).removeValue()
        } else {
            carts[uid] = lines
            db.getReference(FirebasePaths.CARTS).child(uid).setValue(FirebaseMappers.cartLinesToMap(lines))
        }
    }

    fun deliveryAddress(uid: String): String? = deliveryAddresses[uid]

    fun saveDeliveryAddress(uid: String, address: String) {
        if (address.isBlank()) {
            deliveryAddresses.remove(uid)
            db.getReference(FirebasePaths.DELIVERY_LOCATIONS).child(uid).removeValue()
        } else {
            deliveryAddresses[uid] = address
            db.getReference(FirebasePaths.DELIVERY_LOCATIONS).child(uid).setValue(mapOf("address" to address))
        }
    }

    private fun seedAdminConfig() {
        adminUsername = AdminCredentials.USERNAME
        adminPassword = AdminCredentials.PASSWORD
        db.getReference(FirebasePaths.ADMIN_CONFIG).child("default").setValue(
            mapOf("username" to adminUsername, "password" to adminPassword),
        )
    }

    private const val LEGACY_MERCHANT_LOGIN = "merchant"
    private const val LEGACY_RIDER_LOGIN = "rider"
}
