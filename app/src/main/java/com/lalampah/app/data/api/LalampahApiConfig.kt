package com.lalampah.app.data.api

import android.content.Context
import android.content.SharedPreferences
import android.os.Build

object LalampahApiConfig {
    private const val PREFS_NAME = "lalampah_api_config"
    private const val KEY_BASE_URL = "api_base_url"
    private const val KEY_AUTH_TOKEN = "api_sanctum_token"

    // Default URLs:
    // 127.0.0.1:8000 for Physical Phone or Emulator via ADB Reverse Tunnel (Zero latency, reliable)
    // 192.168.101.15:8000 for Physical Phone on the same Wi-Fi
    // 10.0.2.2:8000 for Android Studio Emulator (QEMU gateway)
    const val DEFAULT_DEVICE_URL = "http://127.0.0.1:8000/api/v1/"
    const val DEFAULT_WIFI_URL = "http://192.168.110.231:8000/api/v1/"
    const val DEFAULT_EMULATOR_URL = "http://10.0.2.2:8000/api/v1/"

    fun isEmulator(): Boolean {
        return (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.FINGERPRINT.contains("sdk_")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MODEL.contains("Tablet")
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.PRODUCT.contains("sdk")
                || Build.PRODUCT.contains("emulator")
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getBaseUrl(context: Context): String {
        val prefs = getPrefs(context)
        val defaultUrl = if (isEmulator()) DEFAULT_EMULATOR_URL else DEFAULT_WIFI_URL
        return prefs.getString(KEY_BASE_URL, defaultUrl) ?: defaultUrl
    }

    fun setBaseUrl(context: Context, newUrl: String) {
        val formatted = if (newUrl.endsWith("/")) newUrl else "$newUrl/"
        getPrefs(context).edit().putString(KEY_BASE_URL, formatted).apply()
        ApiClient.resetService()
    }

    fun saveSanctumToken(context: Context, token: String?) {
        getPrefs(context).edit().putString(KEY_AUTH_TOKEN, token).apply()
    }

    fun getSanctumToken(context: Context): String? {
        return getPrefs(context).getString(KEY_AUTH_TOKEN, null)
    }

    fun getBearerHeader(context: Context): String {
        val token = getSanctumToken(context)
        return if (!token.isNullOrBlank()) "Bearer $token" else ""
    }

    fun clearAuthToken(context: Context) {
        getPrefs(context).edit().remove(KEY_AUTH_TOKEN).apply()
    }
}

