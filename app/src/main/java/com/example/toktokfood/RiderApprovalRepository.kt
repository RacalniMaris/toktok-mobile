package com.example.toktokfood

import android.content.Context
import com.example.toktokfood.firebase.FirebaseSync
import java.util.UUID

object RiderApprovalRepository {

    fun getAllRequests(context: Context): List<RiderApprovalRequest> =
        FirebaseSync.allRiderApprovals()

    fun getRequestById(context: Context, id: String): RiderApprovalRequest? =
        FirebaseSync.getRiderApproval(id)

    fun getLatestForRider(context: Context, riderUsername: String): RiderApprovalRequest? =
        getAllRequests(context).filter { it.riderUsername.equals(riderUsername, ignoreCase = true) }
            .maxByOrNull { it.submittedAtMillis }

    fun pendingRequests(context: Context): List<RiderApprovalRequest> =
        getAllRequests(context).filter { it.status == RiderApprovalStatus.PENDING }

    fun pendingCount(context: Context): Int = pendingRequests(context).size

    fun isApprovedRider(context: Context, riderUsername: String): Boolean =
        getLatestForRider(context, riderUsername)?.status == RiderApprovalStatus.APPROVED

    fun approvedRiders(context: Context): List<RiderApprovalRequest> =
        getAllRequests(context)
            .groupBy { it.riderUsername.lowercase() }
            .mapNotNull { (_, group) -> group.maxByOrNull { it.submittedAtMillis } }
            .filter { it.status == RiderApprovalStatus.APPROVED }
            .sortedBy { it.name.lowercase() }

    fun addRequest(context: Context, request: RiderApprovalRequest) {
        FirebaseSync.saveRiderApproval(request)
    }

    fun updateRequest(context: Context, updated: RiderApprovalRequest) {
        FirebaseSync.saveRiderApproval(updated)
    }

    fun deleteRequest(context: Context, id: String) {
        FirebaseSync.deleteRiderApproval(id)
    }

    fun clearAll(context: Context) {
        FirebaseSync.saveAllRiderApprovals(emptyList())
    }

    fun updateServiceArea(
        context: Context,
        riderUsername: String,
        newArea: String,
    ): Outcome<RiderApprovalRequest> {
        val latest = getLatestForRider(context, riderUsername)
            ?: return err(ErrorCode.NOT_FOUND, "Submit a rider application first")
        val updated = latest.copy(serviceArea = newArea.trim())
        updateRequest(context, updated)
        return ok(updated)
    }

    fun newId(): String = UUID.randomUUID().toString()
}
