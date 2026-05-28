package com.example.toktokfood

import android.content.Context
import com.example.toktokfood.firebase.FirebaseSync

enum class RiderRegisterResult {
    SUCCESS,
    USERNAME_TOO_SHORT,
    USERNAME_INVALID,
    PASSWORD_TOO_SHORT,
    USERNAME_TAKEN,
}

object RiderAccountRepository {
    private val usernamePattern = Regex("^[a-zA-Z0-9_]{3,32}$")

    fun register(context: Context, loginRaw: String, password: String): RiderRegisterResult {
        val login = loginRaw.trim()
        if (login.length < 3) return RiderRegisterResult.USERNAME_TOO_SHORT
        if (!usernamePattern.matches(login)) return RiderRegisterResult.USERNAME_INVALID
        if (password.length < 6) return RiderRegisterResult.PASSWORD_TOO_SHORT
        return if (FirebaseSync.registerRider(login, password)) {
            RiderRegisterResult.SUCCESS
        } else {
            RiderRegisterResult.USERNAME_TAKEN
        }
    }

    fun verify(context: Context, loginRaw: String, password: String): String? =
        FirebaseSync.verifyRider(loginRaw, password)
}
