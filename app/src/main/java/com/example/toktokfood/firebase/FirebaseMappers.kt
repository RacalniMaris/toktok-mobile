package com.example.toktokfood.firebase

import com.example.toktokfood.CartSession
import com.example.toktokfood.MerchantApprovalRequest
import com.example.toktokfood.MerchantApprovalStatus
import com.example.toktokfood.MerchantMenuItemDraft
import com.example.toktokfood.Order
import com.example.toktokfood.OrderItem
import com.example.toktokfood.OrderStatus
import com.example.toktokfood.Product
import com.example.toktokfood.RiderApprovalRequest
import com.example.toktokfood.RiderApprovalStatus
import com.google.firebase.database.DataSnapshot

internal object FirebaseMappers {

    fun orderToMap(order: Order): Map<String, Any?> = mapOf(
        "id" to order.id,
        "customerEmail" to order.customerEmail,
        "customerName" to order.customerName,
        "deliveryAddress" to order.deliveryAddress,
        "deliveryArea" to order.deliveryArea,
        "contactPhone" to order.contactPhone,
        "paymentMethod" to order.paymentMethod,
        "merchantUsername" to order.merchantUsername,
        "merchantName" to order.merchantName,
        "items" to order.items.map { orderItemToMap(it) },
        "subtotalPhp" to order.subtotalPhp,
        "deliveryFeePhp" to order.deliveryFeePhp,
        "totalPhp" to order.totalPhp,
        "status" to order.status.wire,
        "assignedRiderUsername" to order.assignedRiderUsername,
        "createdAtMillis" to order.createdAtMillis,
        "updatedAtMillis" to order.updatedAtMillis,
    )

    fun orderFromSnapshot(snapshot: DataSnapshot): Order? {
        val id = snapshot.child("id").getValue(String::class.java) ?: snapshot.key ?: return null
        val itemsSnap = snapshot.child("items")
        val items = buildList {
            itemsSnap.children.forEach { child ->
                add(
                    OrderItem(
                        name = child.child("name").getValue(String::class.java).orEmpty(),
                        pricePhp = child.child("pricePhp").getValue(Int::class.java) ?: 0,
                        qty = child.child("qty").getValue(Int::class.java) ?: 1,
                    ),
                )
            }
        }
        return Order(
            id = id,
            customerEmail = snapshot.child("customerEmail").getValue(String::class.java).orEmpty(),
            customerName = snapshot.child("customerName").getValue(String::class.java).orEmpty(),
            deliveryAddress = snapshot.child("deliveryAddress").getValue(String::class.java).orEmpty(),
            deliveryArea = snapshot.child("deliveryArea").getValue(String::class.java).orEmpty(),
            contactPhone = snapshot.child("contactPhone").getValue(String::class.java).orEmpty(),
            paymentMethod = snapshot.child("paymentMethod").getValue(String::class.java).orEmpty(),
            merchantUsername = snapshot.child("merchantUsername").getValue(String::class.java).orEmpty(),
            merchantName = snapshot.child("merchantName").getValue(String::class.java).orEmpty(),
            items = items,
            subtotalPhp = snapshot.child("subtotalPhp").getValue(Int::class.java) ?: 0,
            deliveryFeePhp = snapshot.child("deliveryFeePhp").getValue(Int::class.java) ?: 0,
            totalPhp = snapshot.child("totalPhp").getValue(Int::class.java) ?: 0,
            status = OrderStatus.fromWire(snapshot.child("status").getValue(String::class.java)),
            assignedRiderUsername = snapshot.child("assignedRiderUsername")
                .getValue(String::class.java)?.takeIf { it.isNotBlank() },
            createdAtMillis = snapshot.child("createdAtMillis").getValue(Long::class.java) ?: 0L,
            updatedAtMillis = snapshot.child("updatedAtMillis").getValue(Long::class.java) ?: 0L,
        )
    }

    private fun orderItemToMap(item: OrderItem): Map<String, Any?> = mapOf(
        "name" to item.name,
        "pricePhp" to item.pricePhp,
        "qty" to item.qty,
    )

    fun merchantApprovalToMap(request: MerchantApprovalRequest): Map<String, Any?> = mapOf(
        "id" to request.id,
        "merchantAccountId" to request.merchantAccountId,
        "merchantName" to request.merchantName,
        "logoFilePath" to request.logoFilePath,
        "status" to request.status.name,
        "submittedAtMillis" to request.submittedAtMillis,
        "adminNote" to request.adminNote,
        "partnershipType" to request.partnershipType,
        "contactName" to request.contactName,
        "contactPhone" to request.contactPhone,
        "contactEmail" to request.contactEmail,
        "city" to request.city,
        "address" to request.address,
        "numOutlets" to request.numOutlets,
        "deliveryArea" to request.deliveryArea,
        "items" to request.items.map { draft ->
            mapOf(
                "name" to draft.name,
                "description" to draft.description,
                "pricePhp" to draft.pricePhp,
                "imageFilePath" to draft.imageFilePath,
            )
        },
    )

    fun merchantApprovalFromSnapshot(snapshot: DataSnapshot): MerchantApprovalRequest? {
        val id = snapshot.child("id").getValue(String::class.java) ?: snapshot.key ?: return null
        val items = buildList {
            snapshot.child("items").children.forEach { child ->
                add(
                    MerchantMenuItemDraft(
                        name = child.child("name").getValue(String::class.java).orEmpty(),
                        description = child.child("description").getValue(String::class.java).orEmpty(),
                        pricePhp = child.child("pricePhp").getValue(Int::class.java) ?: 99,
                        imageFilePath = child.child("imageFilePath").getValue(String::class.java).orEmpty(),
                    ),
                )
            }
        }
        return MerchantApprovalRequest(
            id = id,
            merchantAccountId = snapshot.child("merchantAccountId").getValue(String::class.java).orEmpty(),
            merchantName = snapshot.child("merchantName").getValue(String::class.java).orEmpty(),
            logoFilePath = snapshot.child("logoFilePath").getValue(String::class.java).orEmpty(),
            items = items,
            status = MerchantApprovalStatus.fromRaw(snapshot.child("status").getValue(String::class.java)),
            submittedAtMillis = snapshot.child("submittedAtMillis").getValue(Long::class.java) ?: 0L,
            adminNote = snapshot.child("adminNote").getValue(String::class.java).orEmpty(),
            partnershipType = snapshot.child("partnershipType").getValue(String::class.java).orEmpty(),
            contactName = snapshot.child("contactName").getValue(String::class.java).orEmpty(),
            contactPhone = snapshot.child("contactPhone").getValue(String::class.java).orEmpty(),
            contactEmail = snapshot.child("contactEmail").getValue(String::class.java).orEmpty(),
            city = snapshot.child("city").getValue(String::class.java).orEmpty(),
            address = snapshot.child("address").getValue(String::class.java).orEmpty(),
            numOutlets = snapshot.child("numOutlets").getValue(Int::class.java) ?: 1,
            deliveryArea = snapshot.child("deliveryArea").getValue(String::class.java).orEmpty(),
        )
    }

    fun riderApprovalToMap(request: RiderApprovalRequest): Map<String, Any?> = mapOf(
        "id" to request.id,
        "riderUsername" to request.riderUsername,
        "name" to request.name,
        "phone" to request.phone,
        "email" to request.email,
        "vehicleType" to request.vehicleType,
        "plateNumber" to request.plateNumber,
        "vehicleColor" to request.vehicleColor,
        "serviceArea" to request.serviceArea,
        "status" to request.status.name,
        "submittedAtMillis" to request.submittedAtMillis,
        "adminNote" to request.adminNote,
    )

    fun riderApprovalFromSnapshot(snapshot: DataSnapshot): RiderApprovalRequest? {
        val id = snapshot.child("id").getValue(String::class.java) ?: snapshot.key ?: return null
        return RiderApprovalRequest(
            id = id,
            riderUsername = snapshot.child("riderUsername").getValue(String::class.java).orEmpty(),
            name = snapshot.child("name").getValue(String::class.java).orEmpty(),
            phone = snapshot.child("phone").getValue(String::class.java).orEmpty(),
            email = snapshot.child("email").getValue(String::class.java).orEmpty(),
            vehicleType = snapshot.child("vehicleType").getValue(String::class.java).orEmpty(),
            plateNumber = snapshot.child("plateNumber").getValue(String::class.java).orEmpty(),
            vehicleColor = snapshot.child("vehicleColor").getValue(String::class.java).orEmpty(),
            serviceArea = snapshot.child("serviceArea").getValue(String::class.java).orEmpty(),
            status = RiderApprovalStatus.fromRaw(snapshot.child("status").getValue(String::class.java)),
            submittedAtMillis = snapshot.child("submittedAtMillis").getValue(Long::class.java) ?: 0L,
            adminNote = snapshot.child("adminNote").getValue(String::class.java).orEmpty(),
        )
    }

    fun productToMap(product: Product): Map<String, Any?> = mapOf(
        "id" to product.id,
        "merchantUsername" to product.merchantUsername,
        "name" to product.name,
        "pricePhp" to product.pricePhp,
        "description" to product.description,
        "imageFilePath" to product.imageFilePath,
        "updatedAtMillis" to product.updatedAtMillis,
    )

    fun productFromSnapshot(snapshot: DataSnapshot): Product? {
        val id = snapshot.child("id").getValue(String::class.java) ?: snapshot.key ?: return null
        return Product(
            id = id,
            merchantUsername = snapshot.child("merchantUsername").getValue(String::class.java).orEmpty(),
            name = snapshot.child("name").getValue(String::class.java).orEmpty(),
            pricePhp = snapshot.child("pricePhp").getValue(Int::class.java) ?: 0,
            description = snapshot.child("description").getValue(String::class.java).orEmpty(),
            imageFilePath = snapshot.child("imageFilePath").getValue(String::class.java).orEmpty(),
            updatedAtMillis = snapshot.child("updatedAtMillis").getValue(Long::class.java) ?: 0L,
        )
    }

    fun cartLinesToMap(lines: List<CartSession.CartLine>): Map<String, Any?> = mapOf(
        "items" to lines.map { line ->
            mapOf(
                "productId" to line.productId,
                "productName" to line.productName,
                "pricePhp" to line.pricePhp,
                "qty" to line.qty,
                "merchantUsername" to line.merchantUsername,
                "merchantName" to line.merchantName,
                "notes" to line.notes,
                "addedAtMillis" to line.addedAtMillis,
            )
        },
    )

    fun cartLinesFromSnapshot(snapshot: DataSnapshot): List<CartSession.CartLine> =
        buildList {
            snapshot.child("items").children.forEach { child ->
                add(
                    CartSession.CartLine(
                        productId = child.child("productId").getValue(String::class.java).orEmpty(),
                        productName = child.child("productName").getValue(String::class.java).orEmpty(),
                        pricePhp = child.child("pricePhp").getValue(Int::class.java) ?: 0,
                        qty = child.child("qty").getValue(Int::class.java) ?: 1,
                        merchantUsername = child.child("merchantUsername").getValue(String::class.java).orEmpty(),
                        merchantName = child.child("merchantName").getValue(String::class.java).orEmpty(),
                        notes = child.child("notes").getValue(String::class.java).orEmpty(),
                        addedAtMillis = child.child("addedAtMillis").getValue(Long::class.java) ?: 0L,
                    ),
                )
            }
        }
}
