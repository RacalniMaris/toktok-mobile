package com.example.toktokfood

enum class RiderApprovalStatus {
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun fromRaw(value: String?): RiderApprovalStatus =
            entries.find { it.name == value } ?: PENDING
    }
}

/**
 * Rider application submitted at signup. The customer-side never sees this;
 * only the admin console reviews it.
 *
 * [riderUsername] is the local rider account; [serviceArea] is what matches
 * the rider to nearby `awaiting_rider` orders.
 */
data class RiderApprovalRequest(
    val id: String,
    val riderUsername: String,
    val name: String,
    val phone: String,
    val email: String,
    val vehicleType: String,
    val plateNumber: String,
    val vehicleColor: String,
    val serviceArea: String,
    val status: RiderApprovalStatus,
    val submittedAtMillis: Long,
    val adminNote: String = "",
)
