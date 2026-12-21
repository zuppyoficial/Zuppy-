package com.example.auth

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight, non-sensitive summary of a Google account previously used on this device.
 * Never stores tokens, passwords, or refresh credentials — switching always re-authenticates
 * via Credential Manager + Firebase Auth.
 */
data class SavedAccountEntry(
    val uid: String,
    val email: String,
    val displayName: String,
    val handle: String,
    val avatarKey: String = "mascot",
    val badgeType: String = "NONE",
    val lastUsedAt: Long = System.currentTimeMillis()
)

object RecentAccountsStore {
    private const val PREFS_NAME = "zuppy_recent_accounts"
    private const val KEY_ACCOUNTS = "accounts_json"
    private const val MAX_ACCOUNTS = 8

    fun load(context: Context): List<SavedAccountEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ACCOUNTS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val uid = obj.optString("uid").trim()
                    val email = obj.optString("email").trim()
                    if (uid.isBlank() && email.isBlank()) continue
                    add(
                        SavedAccountEntry(
                            uid = uid,
                            email = email,
                            displayName = obj.optString("displayName").ifBlank { email.substringBefore("@").ifBlank { "Conta Zuppy" } },
                            handle = obj.optString("handle"),
                            avatarKey = obj.optString("avatarKey").ifBlank { "mascot" },
                            badgeType = obj.optString("badgeType").ifBlank { "NONE" },
                            lastUsedAt = obj.optLong("lastUsedAt", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.lastUsedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun record(context: Context, entry: SavedAccountEntry): List<SavedAccountEntry> {
        val cleanUid = entry.uid.trim()
        val cleanEmail = entry.email.trim().lowercase()
        if (cleanUid.isBlank() && cleanEmail.isBlank()) return load(context)

        val current = load(context)
        val existing = current.firstOrNull {
            (cleanUid.isNotBlank() && it.uid == cleanUid) ||
                (cleanEmail.isNotBlank() && it.email.equals(cleanEmail, ignoreCase = true))
        }
        val merged = SavedAccountEntry(
            uid = cleanUid.ifBlank { existing?.uid.orEmpty() },
            email = cleanEmail.ifBlank { existing?.email.orEmpty() },
            displayName = entry.displayName.trim().ifBlank { existing?.displayName ?: "Conta Zuppy" },
            handle = entry.handle.trim().removePrefix("@").ifBlank { existing?.handle.orEmpty() },
            avatarKey = entry.avatarKey.trim().ifBlank { existing?.avatarKey ?: "mascot" },
            badgeType = entry.badgeType.trim().ifBlank { existing?.badgeType ?: "NONE" },
            lastUsedAt = System.currentTimeMillis()
        )
        val updated = (listOf(merged) + current.filterNot {
            (merged.uid.isNotBlank() && it.uid == merged.uid) ||
                (merged.email.isNotBlank() && it.email.equals(merged.email, ignoreCase = true))
        }).take(MAX_ACCOUNTS)

        save(context, updated)
        return updated
    }

    fun remove(context: Context, uid: String, email: String): List<SavedAccountEntry> {
        val updated = load(context).filterNot {
            (uid.isNotBlank() && it.uid == uid) ||
                (email.isNotBlank() && it.email.equals(email, ignoreCase = true))
        }
        save(context, updated)
        return updated
    }

    private fun save(context: Context, list: List<SavedAccountEntry>) {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("uid", item.uid)
                    put("email", item.email)
                    put("displayName", item.displayName)
                    put("handle", item.handle)
                    put("avatarKey", item.avatarKey)
                    put("badgeType", item.badgeType)
                    put("lastUsedAt", item.lastUsedAt)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACCOUNTS, array.toString())
            .apply()
    }
}
