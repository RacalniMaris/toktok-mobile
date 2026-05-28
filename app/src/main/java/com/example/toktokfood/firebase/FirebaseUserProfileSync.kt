package com.example.toktokfood.firebase

import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.FirebaseDatabase

object FirebaseUserProfileSync {
    private val usersRef by lazy {
        FirebaseDatabase.getInstance().getReference(FirebasePaths.USERS)
    }
    private val merchantUsersRef by lazy {
        FirebaseDatabase.getInstance().getReference(FirebasePaths.MERCHANT_USERS)
    }
    private val riderUsersRef by lazy {
        FirebaseDatabase.getInstance().getReference(FirebasePaths.RIDER_USERS)
    }

    fun upsert(user: FirebaseUser, fallbackEmail: String? = null) {
        val email = (user.email ?: fallbackEmail).orEmpty().trim()
        if (email.isBlank()) return
        val payload = mapOf(
            "uid" to user.uid,
            "email" to email,
            "name" to user.displayName.orEmpty(),
            "updatedAt" to System.currentTimeMillis(),
        )
        when {
            email.contains("merchant", ignoreCase = true) -> {
                usersRef.child(user.uid).removeValue()
                riderUsersRef.child(user.uid).removeValue()
                merchantUsersRef.child(user.uid).setValue(payload + ("role" to "Merchant"))
            }
            email.contains("rider", ignoreCase = true) -> {
                usersRef.child(user.uid).removeValue()
                merchantUsersRef.child(user.uid).removeValue()
                riderUsersRef.child(user.uid).setValue(payload + ("role" to "Rider"))
            }
            else -> {
                merchantUsersRef.child(user.uid).removeValue()
                riderUsersRef.child(user.uid).removeValue()
                usersRef.child(user.uid).setValue(payload + ("role" to "Customer"))
            }
        }
    }
}
