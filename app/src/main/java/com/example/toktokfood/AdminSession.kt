package com.example.toktokfood

import android.content.Context

object AdminSession {
    private const val PREFS = "toktok_admin_session"
    private const val KEY_LOGGED_IN = "logged_in"

    fun setLoggedIn(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOGGED_IN, value)
            .apply()
    }

    fun isLoggedIn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOGGED_IN, false)
}
