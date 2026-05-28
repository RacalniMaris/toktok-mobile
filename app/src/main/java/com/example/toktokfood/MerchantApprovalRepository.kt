package com.example.toktokfood

import android.content.Context
import com.example.toktokfood.firebase.FirebaseSync
import java.util.UUID

object MerchantApprovalRepository {

    fun getAllRequests(context: Context): List<MerchantApprovalRequest> =
        FirebaseSync.allMerchantApprovals()

    fun getRequestById(context: Context, id: String): MerchantApprovalRequest? =
        FirebaseSync.getMerchantApproval(id)

    fun getLatestForMerchant(context: Context, merchantAccountId: String): MerchantApprovalRequest? =
        getAllRequests(context).filter { it.merchantAccountId == merchantAccountId }
            .maxByOrNull { it.submittedAtMillis }

    fun pendingRequests(context: Context): List<MerchantApprovalRequest> =
        getAllRequests(context).filter { it.status == MerchantApprovalStatus.PENDING }

    fun pendingCount(context: Context): Int = pendingRequests(context).size

    fun canMerchantSell(context: Context, merchantAccountId: String): Boolean =
        getLatestForMerchant(context, merchantAccountId)?.status == MerchantApprovalStatus.APPROVED

    fun approvedMerchants(context: Context): List<MerchantApprovalRequest> {
        val all = getAllRequests(context)
        return all.groupBy { it.merchantAccountId }
            .mapNotNull { (_, group) -> group.maxByOrNull { it.submittedAtMillis } }
            .filter { it.status == MerchantApprovalStatus.APPROVED }
            .sortedBy { it.merchantName.lowercase() }
    }

    fun approvedMerchantByUsername(context: Context, username: String): MerchantApprovalRequest? {
        val latest = getLatestForMerchant(context, username) ?: return null
        return latest.takeIf { it.status == MerchantApprovalStatus.APPROVED }
    }

    private fun fallbackLogo(): String = FoodImageSamples.GENERIC_MEAL

    fun approvedPartnerRestaurant(context: Context, merchantAccountId: String): Restaurant? {
        val latest = approvedMerchantByUsername(context, merchantAccountId) ?: return null
        val products = ProductRepository.listForMerchant(context, merchantAccountId)
        val preview = products.firstOrNull { it.imageFilePath.isNotBlank() }?.imageFilePath
            ?: latest.items.firstOrNull { it.imageFilePath.isNotBlank() }?.imageFilePath
            ?: latest.logoFilePath.ifBlank { fallbackLogo() }
        val description = buildString {
            if (latest.partnershipType.isNotBlank()) append(latest.partnershipType)
            if (latest.city.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(latest.city)
            }
            if (latest.address.isNotBlank() && isEmpty()) {
                append(latest.address)
            }
            if (isEmpty()) append("Partner store · Your picks")
        }
        return Restaurant(
            name = latest.merchantName.ifBlank { latest.merchantAccountId },
            cuisine = description,
            rating = 4.9,
            distance = "0.9 km",
            deliveryTime = "~20 min",
            deliveryFee = 29,
            imageUrl = preview,
            partnerAccountId = merchantAccountId,
        )
    }

    fun allApprovedPartnerRestaurants(context: Context): List<Restaurant> =
        approvedMerchants(context)
            .mapNotNull { approvedPartnerRestaurant(context, it.merchantAccountId) }

    fun addRequest(context: Context, request: MerchantApprovalRequest) {
        FirebaseSync.saveMerchantApproval(request)
    }

    fun updateRequest(context: Context, updated: MerchantApprovalRequest) {
        FirebaseSync.saveMerchantApproval(updated)
    }

    fun deleteRequest(context: Context, id: String) {
        FirebaseSync.deleteMerchantApproval(id)
    }

    fun clearAll(context: Context) {
        FirebaseSync.saveAllMerchantApprovals(emptyList())
    }

    fun seedProductsFromApprovalIfNeeded(context: Context, request: MerchantApprovalRequest) {
        if (request.status != MerchantApprovalStatus.APPROVED) return
        if (ProductRepository.listForMerchant(context, request.merchantAccountId).isNotEmpty()) return
        request.items.forEach { draft ->
            ProductRepository.create(
                context = context,
                merchantUsername = request.merchantAccountId,
                name = draft.name,
                pricePhp = draft.pricePhp,
                description = draft.description,
                imageFilePath = draft.imageFilePath,
            )
        }
    }

    fun newId(): String = UUID.randomUUID().toString()
}
