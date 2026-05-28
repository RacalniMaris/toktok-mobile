package com.example.toktokfood

/**
 * Order state machine — the single source of truth for who can do what.
 *
 * Allowed transitions:
 *   PENDING_MERCHANT → AWAITING_RIDER : merchant only.
 *   AWAITING_RIDER   → ON_THE_WAY    : the rider who accepts, or admin manual
 *                                       assignment. Must record assigned rider.
 *   ON_THE_WAY       → DELIVERED     : only the assigned rider.
 *
 * Any other transition is rejected. The wire / persistence strings
 * intentionally match the snake_case identifiers in the spec.
 */
enum class OrderStatus(val wire: String) {
    PENDING_MERCHANT("pending_merchant"),
    AWAITING_RIDER("awaiting_rider"),
    ON_THE_WAY("on_the_way"),
    DELIVERED("delivered");

    companion object {
        fun fromWire(value: String?): OrderStatus =
            entries.find { it.wire == value } ?: PENDING_MERCHANT
    }
}

data class OrderItem(
    val name: String,
    val pricePhp: Int,
    val qty: Int,
)

/**
 * Single canonical order record. Every actor (customer tracking, merchant
 * dashboard, rider dashboard, admin dispatch) reads and writes through this.
 */
data class Order(
    val id: String,
    val customerEmail: String,
    val customerName: String,
    val deliveryAddress: String,
    val deliveryArea: String,
    val contactPhone: String,
    val paymentMethod: String,
    val merchantUsername: String,
    val merchantName: String,
    val items: List<OrderItem>,
    val subtotalPhp: Int,
    val deliveryFeePhp: Int,
    val totalPhp: Int,
    val status: OrderStatus,
    val assignedRiderUsername: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)
