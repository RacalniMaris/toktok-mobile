package com.example.toktokfood

import android.content.Context

/**
 * Read-only "endpoints" the customer side already calls. These two functions
 * are the contract that makes approved merchants appear to customers.
 *
 *   - [listApprovedMerchants]   → list endpoint, returns approved merchants.
 *   - [getApprovedMerchantMenu] → menu endpoint, by merchant username, with
 *                                 products. NOT_FOUND if not approved.
 */
object CustomerFeed {

    data class MerchantListEntry(
        val username: String,
        val businessName: String,
        /** Short description derived from partnership type / city / address. */
        val description: String,
        val logoImage: String,
        /** First product photo (if any) used as a preview. */
        val previewMenuPhoto: String?,
    )

    data class ProductView(
        val id: String,
        val name: String,
        val pricePhp: Int,
        val description: String,
        val imageFilePath: String,
    )

    data class MerchantMenuResponse(
        val username: String,
        val businessName: String,
        val cuisineTagLine: String,
        val description: String,
        val logoImage: String,
        val products: List<ProductView>,
    )

    /** Public list endpoint — only approved merchants. */
    fun listApprovedMerchants(context: Context): List<MerchantListEntry> {
        return MerchantApprovalRepository.approvedMerchants(context).map { req ->
            val products = ProductRepository.listForMerchant(context, req.merchantAccountId)
            val preview = products.firstOrNull { it.imageFilePath.isNotBlank() }?.imageFilePath
                ?: req.items.firstOrNull { it.imageFilePath.isNotBlank() }?.imageFilePath
            MerchantListEntry(
                username = req.merchantAccountId,
                businessName = req.merchantName.ifBlank { req.merchantAccountId },
                description = buildDescription(req),
                logoImage = req.logoFilePath.ifBlank { FoodImageSamples.GENERIC_MEAL },
                previewMenuPhoto = preview,
            )
        }
    }

    /** Public menu endpoint — NOT_FOUND when the merchant is not approved. */
    fun getApprovedMerchantMenu(
        context: Context,
        merchantUsername: String,
    ): Outcome<MerchantMenuResponse> {
        val latest = MerchantApprovalRepository.approvedMerchantByUsername(context, merchantUsername)
            ?: return err(ErrorCode.NOT_FOUND, "Merchant not found or not approved")
        val products = ProductRepository.listForMerchant(context, merchantUsername).map { p ->
            ProductView(
                id = p.id,
                name = p.name,
                pricePhp = p.pricePhp,
                description = p.description,
                imageFilePath = p.imageFilePath.ifBlank { FoodImageSamples.GENERIC_MEAL },
            )
        }
        return ok(
            MerchantMenuResponse(
                username = latest.merchantAccountId,
                businessName = latest.merchantName.ifBlank { latest.merchantAccountId },
                cuisineTagLine = latest.partnershipType.ifBlank { "Partner store" },
                description = buildDescription(latest),
                logoImage = latest.logoFilePath.ifBlank { FoodImageSamples.GENERIC_MEAL },
                products = products,
            ),
        )
    }

    private fun buildDescription(req: MerchantApprovalRequest): String = buildString {
        if (req.partnershipType.isNotBlank()) append(req.partnershipType)
        if (req.city.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(req.city)
        }
        if (req.address.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(req.address)
        }
        if (isEmpty()) append("Partner store · Your picks")
    }
}
