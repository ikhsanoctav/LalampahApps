package com.lalampah.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.util.UUID

enum class PasswordStrength(val label: String, val score: Int, val colorHex: Long) {
    NONE("", 0, 0xFFE2E8F0),
    WEAK("Lemah (tambahkan angka & huruf besar)", 1, 0xFFEF4444),
    MEDIUM("Sedang (tambahkan simbol unik)", 2, 0xFFF59E0B),
    STRONG("Kuat & Aman", 3, 0xFF10B981)
}

sealed class AuthResult {
    data class Success(val email: String) : AuthResult()
    data class InvalidCredentials(val remainingAttempts: Int) : AuthResult()
    data class LockedOut(val remainingSeconds: Int) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

object SecurityAuthManager {
    private const val PREFS_SECURITY = "lalampah_security_prefs"
    private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
    private const val KEY_LOCKOUT_UNTIL = "lockout_until"
    private const val KEY_SALT_PREFIX = "user_salt_"
    private const val KEY_HASH_PREFIX = "user_pwd_hash_"
    private const val KEY_LAST_SUCCESSFUL_EMAIL = "last_successful_email"
    private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"

    private const val MAX_FAILED_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 30_000L // 30 detik cooldown

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_SECURITY, Context.MODE_PRIVATE)
    }

    /**
     * Inisialisasi akun demo bawaan multi-role jika belum ada
     */
    fun ensureDefaultAccounts(context: Context) {
        val prefs = getPrefs(context)
        val defaultAccounts = listOf(
            "ikhsanocta12@gmail.com" to "Lalampah123!",
            "driver.budi@lalampah.id" to "Lalampah123!",
            "driver.hendra@lalampah.id" to "Lalampah123!",
            "petugas.alunalun@lalampah.id" to "Lalampah123!",
            "admin@lalampah.bandung.go.id" to "Lalampah123!"
        )
        for ((email, pwd) in defaultAccounts) {
            val cleanEmail = email.trim().lowercase()
            if (!prefs.contains("$KEY_HASH_PREFIX$cleanEmail")) {
                registerOrUpdateUser(context, cleanEmail, pwd)
            }
        }
        if (prefs.getString(KEY_LAST_SUCCESSFUL_EMAIL, null) == null) {
            prefs.edit().putString(KEY_LAST_SUCCESSFUL_EMAIL, "ikhsanocta12@gmail.com").apply()
        }
    }

    /**
     * Resolusi identifier (alias / username / NIP) ke email resmi
     */
    fun resolveIdentifier(input: String): String {
        val clean = input.trim().lowercase()
        return when (clean) {
            "admin", "superadmin", "197508151998031002" -> "admin@lalampah.bandung.go.id"
            "driver.budi", "budi", "drv-3273-002" -> "driver.budi@lalampah.id"
            "driver.hendra", "hendra", "drv-3273-001" -> "driver.hendra@lalampah.id"
            "petugas", "petugas.alunalun", "ptg-3273-001" -> "petugas.alunalun@lalampah.id"
            "ikhsanocta12", "ikhsan" -> "ikhsanocta12@gmail.com"
            else -> clean
        }
    }

    /**
     * Hashing kata sandi menggunakan SHA-256 dengan Salt kriptografis unik
     */
    fun hashPassword(password: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val combined = "$salt:$password"
        val digest = md.digest(combined.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Mendaftarkan atau memperbarui kata sandi akun dengan salt & hash baru
     */
    fun registerOrUpdateUser(context: Context, email: String, plainPassword: String):Boolean {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isEmpty() || plainPassword.isEmpty()) return false

        val prefs = getPrefs(context)
        val salt = UUID.randomUUID().toString()
        val hashedPassword = hashPassword(plainPassword, salt)

        prefs.edit()
            .putString("$KEY_SALT_PREFIX$cleanEmail", salt)
            .putString("$KEY_HASH_PREFIX$cleanEmail", hashedPassword)
            .apply()
        return true
    }

    /**
     * Cek apakah ada akun yang tersimpan
     */
    fun isEmailRegistered(context: Context, email: String): Boolean {
        val cleanEmail = email.trim().lowercase()
        val prefs = getPrefs(context)
        return prefs.contains("$KEY_HASH_PREFIX$cleanEmail")
    }

    /**
     * Evaluasi kekuatan kata sandi secara real-time
     */
    fun evaluatePasswordStrength(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.NONE
        var score = 0
        if (password.length >= 8) score++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() } || password.any { "!@#$%^&*()_+-=[]{}|;:,.<>?".contains(it) }) score++

        return when {
            score <= 1 -> PasswordStrength.WEAK
            score == 2 -> PasswordStrength.MEDIUM
            else -> PasswordStrength.STRONG
        }
    }

    /**
     * Periksa status lockout brute-force
     */
    fun getRemainingLockoutSeconds(context: Context): Int {
        val prefs = getPrefs(context)
        val lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val now = System.currentTimeMillis()
        if (now < lockoutUntil) {
            return (((lockoutUntil - now) / 1000) + 1).toInt()
        }
        return 0
    }

    /**
     * Proses Login Aman dengan verifikasi kredensial & perlindungan Brute Force
     */
    fun authenticate(context: Context, email: String, plainPassword: String): AuthResult {
        ensureDefaultAccounts(context)
        val cleanEmail = resolveIdentifier(email)
        val remainingLockout = getRemainingLockoutSeconds(context)

        // 1. Cek apakah masih dalam status Lockout
        if (remainingLockout > 0) {
            return AuthResult.LockedOut(remainingLockout)
        }

        val prefs = getPrefs(context)
        val salt = prefs.getString("$KEY_SALT_PREFIX$cleanEmail", null)
        val storedHash = prefs.getString("$KEY_HASH_PREFIX$cleanEmail", null)

        // 2. Cek apakah email terdaftar
        if (salt == null || storedHash == null) {
            return AuthResult.Error("Akun belum terdaftar. Gunakan tombol Akun Demo di atas atau daftar baru.")
        }

        // 3. Verifikasi Hash Password
        val inputHash = hashPassword(plainPassword, salt)
        if (inputHash == storedHash) {
            // Berhasil login
            onLoginSuccess(context, cleanEmail)
            return AuthResult.Success(cleanEmail)
        }

        // 3. Password Salah -> Catat percobaan gagal
        val currentFailed = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        if (currentFailed >= MAX_FAILED_ATTEMPTS) {
            val lockoutUntil = System.currentTimeMillis() + LOCKOUT_DURATION_MS
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, lockoutUntil)
                .apply()
            return AuthResult.LockedOut((LOCKOUT_DURATION_MS / 1000).toInt())
        } else {
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, currentFailed).apply()
            val remaining = MAX_FAILED_ATTEMPTS - currentFailed
            return AuthResult.InvalidCredentials(remaining)
        }
    }

    private fun onLoginSuccess(context: Context, email: String) {
        val prefs = getPrefs(context)
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .putString(KEY_LAST_SUCCESSFUL_EMAIL, email)
            .putBoolean(KEY_BIOMETRIC_ENABLED, true)
            .apply()

        AuthSessionManager.saveLoginSession(context, email)
        UserProfileRepository.onUserLogin(email, context)
    }

    /**
     * Ambil email terakhir yang pernah berhasil login untuk biometrik
     */
    fun getLastSuccessfulEmail(context: Context): String? {
        val prefs = getPrefs(context)
        return prefs.getString(KEY_LAST_SUCCESSFUL_EMAIL, null)
    }

    /**
     * Cek kesiapan sensor biometrik perangkat
     */
    fun isBiometricAvailable(context: Context): Boolean {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        return biometricManager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Tampilkan Android BiometricPrompt untuk login instan & aman
     */
    fun showBiometricPrompt(
        activity: FragmentActivity,
        onSuccess: (email: String) -> Unit,
        onError: (message: String) -> Unit,
        onUsePassword: (() -> Unit)? = null
    ) {
        val email = getLastSuccessfulEmail(activity) 
            ?: AuthSessionManager.getSavedEmail(activity).ifBlank { "ikhsanocta12@gmail.com" }
        val executor = ContextCompat.getMainExecutor(activity)

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Verifikasi Sesi Lalampah")
            .setSubtitle("Pindai sidik jari atau biometrik Anda untuk mengakses aplikasi")
            .setNegativeButtonText("Gunakan Kata Sandi")
            .build()

        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onLoginSuccess(activity, email)
                    onSuccess(email)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                        onUsePassword?.invoke() ?: onError("Gunakan kata sandi untuk masuk.")
                    } else if (errorCode == BiometricPrompt.ERROR_USER_CANCELED) {
                        onError("Verifikasi sidik jari dibatalkan. Ketuk ikon sidik jari untuk coba lagi.")
                    } else {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Sidik jari tidak dikenali. Silakan coba lagi.")
                }
            }
        )

        biometricPrompt.authenticate(promptInfo)
    }
}

