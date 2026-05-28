package com.example.toktokfood

import android.content.Context
import com.example.toktokfood.firebase.FirebaseSync

enum class MerchantRegisterResult {
    SUCCESS,
    USERNAME_TOO_SHORT,
    USERNAME_INVALID,
    PASSWORD_TOO_SHORT,
    USERNAME_TAKEN,
}

object MerchantAccountRepository {
    private val usernamePattern = Regex("^[a-zA-Z0-9_]{3,32}$")

    fun register(context: Context, loginRaw: String, password: String): MerchantRegisterResult {
        val login = loginRaw.trim()
        if (login.length < 3) return MerchantRegisterResult.USERNAME_TOO_SHORT
        if (!usernamePattern.matches(login)) return MerchantRegisterResult.USERNAME_INVALID
        if (password.length < 6) return MerchantRegisterResult.PASSWORD_TOO_SHORT
        return if (FirebaseSync.registerMerchant(login, password)) {
            MerchantRegisterResult.SUCCESS
        } else {
            MerchantRegisterResult.USERNAME_TAKEN
        }
    }

    fun verify(context: Context, loginRaw: String, password: String): String? =
        FirebaseSync.verifyMerchant(loginRaw, password)
}
