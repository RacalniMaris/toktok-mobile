package com.example.toktokfood

import android.content.Context

object MerchantSession {
    private const val PREFS = "toktok_merchant_session"
    private const val KEY_LOGGED_IN = "logged_in"
    private const val KEY_ACCOUNT_ID = "account_id"

    fun logIn(context: Context, canonicalAccountId: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putString(KEY_ACCOUNT_ID, canonicalAccountId)
            .apply()
    }

    fun logOut(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOGGED_IN, false)
            .remove(KEY_ACCOUNT_ID)
            .apply()
    }

    fun isLoggedIn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOGGED_IN, false)

    /**
     * Canonical merchant username for this session (matches [MerchantApprovalRequest.merchantAccountId]).
     * Legacy installs may have session logged in without [KEY_ACCOUNT_ID]; default demo account is used.
     */
    fun getMerchantAccountId(context: Context): String {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.getBoolean(KEY_LOGGED_IN, false)) return ""
        val id = p.getString(KEY_ACCOUNT_ID, null)?.trim().orEmpty()
        return id.ifEmpty { MerchantCredentials.USERNAME }
    }
}
