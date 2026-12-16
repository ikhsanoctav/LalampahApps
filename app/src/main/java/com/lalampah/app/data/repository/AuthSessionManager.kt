package com.lalampah.app.data.repository

import android.content.Context
import java.util.UUID

object AuthSessionManager {
    private const val PREFS_NAME = "lalampah_auth_prefs"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_USER_EMAIL = "logged_in_email"
    private const val KEY_SESSION_TOKEN = "session_token"
    private const val KEY_LOGIN_TIMESTAMP = "login_timestamp"
    private const val KEY_REMEMBER_ME = "remember_me"
    private const val KEY_SAVED_IDENTIFIER = "saved_identifier"

    // Validitas sesi default 30 hari dalam milidetik
    private const val SESSION_VALIDITY_MS = 30L * 24 * 60 * 60 * 1000

    fun isLoggedIn(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val loginTime = prefs.getLong(KEY_LOGIN_TIMESTAMP, 0L)
        val token = prefs.getString(KEY_SESSION_TOKEN, null)

        if (!loggedIn) return false
        if (loginTime == 0L || token.isNullOrBlank()) {
            // Sesi legacy di-upgrade otomatis
            return true
        }

        // Validasi masa aktif token sesi (session expiry check)
        val isExpired = (System.currentTimeMillis() - loginTime) > SESSION_VALIDITY_MS
        if (isExpired) {
            clearSession(context)
            return false
        }
        return true
    }

    fun saveLoginSession(context: Context, email: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val secureToken = UUID.randomUUID().toString()
        val currentTimestamp = System.currentTimeMillis()

        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_USER_EMAIL, email.trim())
            .putString(KEY_SESSION_TOKEN, secureToken)
            .putLong(KEY_LOGIN_TIMESTAMP, currentTimestamp)
            .apply()
    }

    fun getSavedEmail(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_USER_EMAIL, "") ?: ""
    }

    fun getSessionToken(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SESSION_TOKEN, null)
    }

    fun clearSession(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_SESSION_TOKEN)
            .remove(KEY_LOGIN_TIMESTAMP)
            .apply()
    }

    fun setRememberMe(context: Context, remember: Boolean, identifier: String? = null) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().putBoolean(KEY_REMEMBER_ME, remember)
        if (remember && !identifier.isNullOrBlank()) {
            editor.putString(KEY_SAVED_IDENTIFIER, identifier.trim())
        } else if (!remember) {
            editor.remove(KEY_SAVED_IDENTIFIER)
        }
        editor.apply()
    }

    fun isRememberMe(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_REMEMBER_ME, true)
    }

    fun getSavedIdentifier(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SAVED_IDENTIFIER, "") ?: ""
    }
}
