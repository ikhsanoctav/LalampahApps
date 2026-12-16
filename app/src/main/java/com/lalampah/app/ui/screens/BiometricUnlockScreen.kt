package com.lalampah.app.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.lalampah.app.R
import com.lalampah.app.data.repository.AuthSessionManager
import com.lalampah.app.data.repository.SecurityAuthManager
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.ui.components.LalampahLogo
import com.lalampah.app.ui.components.UserAvatarImage
import com.lalampah.app.ui.theme.LalampahBlue
import kotlinx.coroutines.delay

/**
 * BiometricUnlockScreen:
 * Layar kunci biometrik (Fingerprint / Sidik Jari) untuk membuka sesi aplikasi.
 * Tampilan bersih, elegan, dan proporsional tanpa elemen lingkaran besar yang mengganggu.
 */
@Composable
fun BiometricUnlockScreen(
    onUnlockSuccess: () -> Unit,
    onFallbackToLogin: () -> Unit
) {
    val context = LocalContext.current
    val userProfile by UserProfileRepository.userProfile.collectAsState()
    val savedEmail = remember { AuthSessionManager.getSavedEmail(context).ifBlank { userProfile.email } }

    val isBiometricAvailable = remember { SecurityAuthManager.isBiometricAvailable(context) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isAuthenticating by remember { mutableStateOf(false) }

    // Cari FragmentActivity untuk BiometricPrompt
    val activity = remember(context) { context.findFragmentActivity() }

    // Fungsi pemicu autentikasi biometrik
    val triggerBiometricAuth: () -> Unit = {
        if (activity != null && isBiometricAvailable) {
            isAuthenticating = true
            errorMessage = null
            SecurityAuthManager.showBiometricPrompt(
                activity = activity,
                onSuccess = { email ->
                    isAuthenticating = false
                    errorMessage = null
                    onUnlockSuccess()
                },
                onError = { err ->
                    isAuthenticating = false
                    errorMessage = err
                },
                onUsePassword = {
                    isAuthenticating = false
                    onFallbackToLogin()
                }
            )
        } else if (!isBiometricAvailable) {
            errorMessage = "Sensor sidik jari tidak tersedia pada perangkat ini. Silakan gunakan kata sandi."
        }
    }

    // Otomatis buka prompt sidik jari saat pertama kali masuk ke layar
    LaunchedEffect(Unit) {
        delay(350)
        triggerBiometricAuth()
    }

    val aiGradientBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF0284C7), // Light Sky Blue
                Color(0xFF06B6D4), // Cyan AI
                Color(0xFF10B981)  // Mint / Emerald AI
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFCFF))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Aksen Budaya Mega Mendung Halus di Pojok Atas
        Image(
            painter = painterResource(id = R.drawable.ic_megamendung_accent),
            contentDescription = null,
            colorFilter = ColorFilter.tint(LalampahBlue.copy(alpha = 0.07f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(200.dp)
                .offset(x = 50.dp, y = (-20).dp)
        )

        // ============================================================
        // AREA ATAS: Logo Lalampah & Badge Keamanan Bersih
        // ============================================================
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LalampahLogo(size = 44.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFEFF6FF),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = Color(0xFF0284C7),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "SESI AKUN TERLINDUNGI",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0369A1),
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        // ============================================================
        // AREA BAWAH: Tampilan Bersih, Rapi, & Ergonomis
        // (Elemen lingkaran besar aneh telah dihilangkan)
        // ============================================================
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Kartu Informasi Profil Pengguna
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Avatar Pengguna
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE0F2FE))
                            .border(1.5.dp, Color(0xFF0284C7), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!userProfile.avatarUri.isNullOrBlank()) {
                            UserAvatarImage(
                                avatarUri = userProfile.avatarUri,
                                contentDescription = userProfile.name,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userProfile.name.ifBlank { "Pengguna Lalampah" },
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = savedEmail.ifBlank { "ikhsanocta12@gmail.com" },
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                            Text(
                                text = "Sesi Aktif Tersimpan",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF059669)
                            )
                        }
                    }
                }
            }

            // 2. Teks Panduan Singkat yang Bersih
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Text(
                    text = "Verifikasi Sidik Jari untuk Masuk",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Sentuh sensor sidik jari perangkat Anda untuk membuka akses sesi",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )
            }

            // 3. Banner Pesan Notifikasi jika Dibatalkan / Gagal
            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, Color(0xFFFECACA)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = errorMessage ?: "",
                            fontSize = 11.5.sp,
                            color = Color(0xFFB91C1C),
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // 4. Tombol Aksi Bersih & Fungsional
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Tombol Pindai Sidik Jari (Utama)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { triggerBiometricAuth() }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(aiGradientBrush)
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Pindai Sidik Jari",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Tombol Masuk dengan Kata Sandi
                OutlinedButton(
                    onClick = onFallbackToLogin,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = Color(0xFF475569),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Masuk dengan Kata Sandi",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF334155)
                        )
                    }
                }

                // Tombol Ganti Akun / Keluar Sesi
                TextButton(
                    onClick = {
                        AuthSessionManager.clearSession(context)
                        onFallbackToLogin()
                    },
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "Bukan Anda? Masuk dengan Akun Lain",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}

/**
 * Helper untuk mencari FragmentActivity dari context
 */
private fun Context.findFragmentActivity(): FragmentActivity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is FragmentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
