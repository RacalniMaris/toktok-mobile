package com.example.toktokfood

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class UserRole {
    CUSTOMER,
    MERCHANT,
    RIDER,
    ADMIN;

    companion object {
        fun fromRaw(value: String?): UserRole =
            entries.find { it.name == value } ?: CUSTOMER
    }
}

/**
 * Tracks which role each signed-up identity belongs to.
 *
 * The customer side uses Firebase Auth (email + uid). The merchant and rider
 * portals use local accounts (username). All of them flow through this single
 * directory so any caller can answer "what role does this email/username use?"
 * without caring which auth backend stored it.
 */
object UserDirectory {
    private const val PREFS = "toktok_user_directory"
    private const val KEY_ROWS = "rows"

    fun assignRole(context: Context, identifier: String, role: UserRole) {
        val rows = read(context).toMutableList()
        val key = identifier.trim()
        if (key.isEmpty()) return
        rows.removeAll { it.identifier.equals(key, ignoreCase = true) }
        rows.add(Entry(identifier = key, role = role))
        write(context, rows)
    }

    fun getRole(context: Context, identifier: String): UserRole? {
        val key = identifier.trim()
        if (key.isEmpty()) return null
        return read(context).find { it.identifier.equals(key, ignoreCase = true) }?.role
    }

    private data class Entry(val identifier: String, val role: UserRole)

    private fun read(context: Context): List<Entry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ROWS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        Entry(
                            identifier = o.optString("identifier"),
                            role = UserRole.fromRaw(o.optString("role")),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun write(context: Context, rows: List<Entry>) {
        val arr = JSONArray()
        rows.forEach {
            arr.put(
                JSONObject()
                    .put("identifier", it.identifier)
                    .put("role", it.role.name),
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ROWS, arr.toString())
            .apply()
    }
}
