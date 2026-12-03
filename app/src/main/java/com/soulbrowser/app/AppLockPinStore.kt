package com.soulbrowser.app

import android.content.Context
import java.security.MessageDigest

object AppLockPinStore {
    private const val PREFS = "soul_lock_pin"
    private const val KEY = "pin_hash"
    private const val SALT = "soul_v1_salt_"

    fun hasPin(c: Context): Boolean =
        !runCatching { c.getSharedPreferences(PREFS, 0).getString(KEY, null) }.getOrNull().isNullOrBlank()

    fun setPin(c: Context, pin: String) {
        val clean = pin.trim()
        if (clean.isEmpty()) return
        c.getSharedPreferences(PREFS, 0).edit().putString(KEY, hashPin(clean)).apply()
    }

    fun verifyPin(c: Context, candidate: String): Boolean {
        val saved = runCatching { c.getSharedPreferences(PREFS, 0).getString(KEY, null) }.getOrNull() ?: return false
        return verifyPinHash(saved, candidate)
    }

    fun clearPin(c: Context) {
        c.getSharedPreferences(PREFS, 0).edit().remove(KEY).apply()
    }

    internal fun isValidPinFormat(pin: String): Boolean {
        val clean = pin.trim()
        return clean.length in 4..8 && clean.all { it.isDigit() }
    }

    internal fun hashPin(pin: String): String = hash(SALT + pin.trim())

    internal fun verifyPinHash(savedHash: String?, candidate: String): Boolean {
        val saved = savedHash?.takeIf { it.isNotBlank() } ?: return false
        val clean = candidate.trim()
        if (clean.isEmpty()) return false
        return MessageDigest.isEqual(
            saved.toByteArray(Charsets.UTF_8),
            hash(SALT + clean).toByteArray(Charsets.UTF_8)
        )
    }

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(s.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
