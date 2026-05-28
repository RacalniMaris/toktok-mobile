package com.example.toktokfood

import android.content.Context
import com.example.toktokfood.firebase.FirebaseSync

/**
 * Order persistence + state-machine enforcement backed by Firebase Realtime Database.
 */
object OrderRepository {

    fun listAll(context: Context): List<Order> = FirebaseSync.allOrders()

    fun getById(context: Context, id: String): Order? = FirebaseSync.getOrder(id)

    fun listForCustomer(context: Context, customerEmail: String): List<Order> =
        FirebaseSync.allOrders()
            .filter { it.customerEmail.equals(customerEmail.trim(), ignoreCase = true) }

    fun listForMerchant(context: Context, merchantUsername: String): List<Order> =
        FirebaseSync.allOrders()
            .filter { it.merchantUsername.equals(merchantUsername.trim(), ignoreCase = true) }

    fun listAwaitingRiderInArea(context: Context, serviceArea: String): List<Order> {
        val area = serviceArea.trim()
        if (area.isEmpty()) return emptyList()
        return FirebaseSync.allOrders()
            .filter { it.status == OrderStatus.AWAITING_RIDER }
            .filter { areaMatches(it.deliveryArea, area) }
    }

    fun listAssignedToRider(context: Context, riderUsername: String): List<Order> =
        FirebaseSync.allOrders()
            .filter { it.status == OrderStatus.ON_THE_WAY }
            .filter { it.assignedRiderUsername.equals(riderUsername.trim(), ignoreCase = true) }

    fun listHistoryForRider(context: Context, riderUsername: String): List<Order> =
        FirebaseSync.allOrders()
            .filter { it.status == OrderStatus.DELIVERED }
            .filter { it.assignedRiderUsername.equals(riderUsername.trim(), ignoreCase = true) }

    fun listAwaitingRider(context: Context): List<Order> =
        FirebaseSync.allOrders().filter { it.status == OrderStatus.AWAITING_RIDER }

    fun createOrder(
        context: Context,
        customerEmail: String,
        customerName: String,
        deliveryAddress: String,
        deliveryArea: String,
        contactPhone: String,
        paymentMethod: String,
        merchantUsername: String,
        merchantName: String,
        items: List<OrderItem>,
        deliveryFeePhp: Int,
    ): Outcome<Order> {
        if (customerEmail.isBlank() || customerName.isBlank() || deliveryAddress.isBlank() ||
            contactPhone.isBlank()) {
            return err(ErrorCode.BAD_REQUEST, "Missing customer info")
        }
        if (merchantUsername.isBlank()) {
            return err(ErrorCode.BAD_REQUEST, "Missing merchant")
        }
        if (items.isEmpty()) return err(ErrorCode.BAD_REQUEST, "Add at least one item")
        if (!MerchantApprovalRepository.canMerchantSell(context, merchantUsername)) {
            return err(ErrorCode.FORBIDDEN, "Merchant is not approved")
        }

        val subtotal = items.sumOf { it.pricePhp * it.qty }
        val now = System.currentTimeMillis()
        val order = Order(
            id = "TF-$now",
            customerEmail = customerEmail.trim(),
            customerName = customerName.trim(),
            deliveryAddress = deliveryAddress.trim(),
            deliveryArea = deliveryArea.trim().ifEmpty { deliveryAddress.trim() },
            contactPhone = contactPhone.trim(),
            paymentMethod = paymentMethod.trim(),
            merchantUsername = merchantUsername.trim(),
            merchantName = merchantName.trim().ifEmpty { merchantUsername.trim() },
            items = items,
            subtotalPhp = subtotal,
            deliveryFeePhp = deliveryFeePhp,
            totalPhp = subtotal + deliveryFeePhp,
            status = OrderStatus.PENDING_MERCHANT,
            assignedRiderUsername = null,
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        FirebaseSync.saveOrder(order)
        return ok(order)
    }

    data class MerchantConfirmResult(
        val order: Order,
        val nearbyRiderCount: Int,
    )

    fun merchantConfirm(
        context: Context,
        orderId: String,
        callerMerchantUsername: String,
    ): Outcome<MerchantConfirmResult> {
        val existing = getById(context, orderId)
            ?: return err(ErrorCode.NOT_FOUND, "Order not found")
        if (!existing.merchantUsername.equals(callerMerchantUsername, ignoreCase = true)) {
            return err(ErrorCode.FORBIDDEN, "That order belongs to a different merchant")
        }
        if (existing.status != OrderStatus.PENDING_MERCHANT) {
            return err(
                ErrorCode.CONFLICT,
                "Only orders awaiting your confirmation can be moved to AWAITING_RIDER " +
                    "(current status: ${existing.status.wire})",
            )
        }
        val updated = existing.copy(
            status = OrderStatus.AWAITING_RIDER,
            updatedAtMillis = System.currentTimeMillis(),
        )
        FirebaseSync.replaceOrder(updated)

        val nearby = RiderApprovalRepository.approvedRiders(context)
            .count { areaMatches(updated.deliveryArea, it.serviceArea) }
        return ok(MerchantConfirmResult(order = updated, nearbyRiderCount = nearby))
    }

    fun riderAccept(
        context: Context,
        orderId: String,
        callerRiderUsername: String,
    ): Outcome<Order> {
        if (!RiderApprovalRepository.isApprovedRider(context, callerRiderUsername)) {
            return err(ErrorCode.FORBIDDEN, "Only approved riders can accept orders")
        }
        val rider = RiderApprovalRepository.getLatestForRider(context, callerRiderUsername)
            ?: return err(ErrorCode.FORBIDDEN, "Rider profile not found")
        val existing = getById(context, orderId)
            ?: return err(ErrorCode.NOT_FOUND, "Order not found")
        if (existing.status != OrderStatus.AWAITING_RIDER) {
            return err(ErrorCode.CONFLICT, "This order was already picked up by another rider")
        }
        if (!areaMatches(existing.deliveryArea, rider.serviceArea)) {
            return err(ErrorCode.FORBIDDEN, "Order is outside your service area")
        }
        val updated = existing.copy(
            status = OrderStatus.ON_THE_WAY,
            assignedRiderUsername = rider.riderUsername,
            updatedAtMillis = System.currentTimeMillis(),
        )
        FirebaseSync.replaceOrder(updated)
        return ok(updated)
    }

    fun adminAssignRider(
        context: Context,
        orderId: String,
        riderUsername: String,
    ): Outcome<Order> {
        if (!RiderApprovalRepository.isApprovedRider(context, riderUsername)) {
            return err(ErrorCode.FORBIDDEN, "Only approved riders are assignable")
        }
        val existing = getById(context, orderId)
            ?: return err(ErrorCode.NOT_FOUND, "Order not found")
        if (existing.status != OrderStatus.AWAITING_RIDER) {
            return err(
                ErrorCode.CONFLICT,
                "Admin can only assign riders to orders awaiting a rider " +
                    "(current status: ${existing.status.wire})",
            )
        }
        val updated = existing.copy(
            status = OrderStatus.ON_THE_WAY,
            assignedRiderUsername = riderUsername.trim(),
            updatedAtMillis = System.currentTimeMillis(),
        )
        FirebaseSync.replaceOrder(updated)
        return ok(updated)
    }

    fun riderComplete(
        context: Context,
        orderId: String,
        callerRiderUsername: String,
    ): Outcome<Order> {
        if (!RiderApprovalRepository.isApprovedRider(context, callerRiderUsername)) {
            return err(ErrorCode.FORBIDDEN, "Only approved riders can complete orders")
        }
        val existing = getById(context, orderId)
            ?: return err(ErrorCode.NOT_FOUND, "Order not found")
        if (existing.status != OrderStatus.ON_THE_WAY) {
            return err(
                ErrorCode.CONFLICT,
                "Only orders on the way can be marked delivered " +
                    "(current status: ${existing.status.wire})",
            )
        }
        if (!existing.assignedRiderUsername.equals(callerRiderUsername, ignoreCase = true)) {
            return err(ErrorCode.FORBIDDEN, "This order is assigned to another rider")
        }
        val updated = existing.copy(
            status = OrderStatus.DELIVERED,
            updatedAtMillis = System.currentTimeMillis(),
        )
        FirebaseSync.replaceOrder(updated)
        return ok(updated)
    }

    private fun areaMatches(orderArea: String, riderArea: String): Boolean {
        val a = orderArea.trim().lowercase()
        val b = riderArea.trim().lowercase()
        if (a.isEmpty() || b.isEmpty()) return false
        return a.contains(b) || b.contains(a)
    }
}
