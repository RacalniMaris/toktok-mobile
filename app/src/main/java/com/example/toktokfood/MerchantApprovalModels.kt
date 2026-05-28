package com.example.toktokfood

enum class MerchantApprovalStatus {
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun fromRaw(value: String?): MerchantApprovalStatus =
            entries.find { it.name == value } ?: PENDING
    }
}

/**
 * Initial menu item attached to a merchant's seller application.
 * When the application is approved, these are seeded into the
 * Products collection so the merchant can edit them afterwards.
 */
data class MerchantMenuItemDraft(
    val name: String,
    val description: String,
    val pricePhp: Int,
    /** Local absolute file path for the item photo; empty for legacy data or placeholder. */
    val imageFilePath: String = "",
)

/**
 * Seller application captured at signup time and reviewed by an admin.
 *
 * [merchantAccountId] is the merchant's username and is the foreign key the
 * customer-facing menu endpoint uses to look up "which merchant is this".
 */
data class MerchantApprovalRequest(
    val id: String,
    val merchantAccountId: String,
    val merchantName: String,
    val logoFilePath: String,
    val items: List<MerchantMenuItemDraft>,
    val status: MerchantApprovalStatus,
    val submittedAtMillis: Long,
    val adminNote: String = "",
    /** Sole proprietorship, partnership, corporation, etc. */
    val partnershipType: String = "",
    val contactName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val city: String = "",
    val address: String = "",
    val numOutlets: Int = 1,
    /**
     * Optional delivery area label used to match riders to nearby orders. If
     * blank, [city] is used as the area.
     */
    val deliveryArea: String = "",
)
