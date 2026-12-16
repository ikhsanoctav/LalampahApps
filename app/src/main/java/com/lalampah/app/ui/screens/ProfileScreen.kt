package com.lalampah.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import com.lalampah.app.ui.components.LalampahConfirmDialog
import com.lalampah.app.ui.components.LalampahCustomModal
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.R
import com.lalampah.app.data.repository.AuthSessionManager
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.ui.components.BottomTab
import com.lalampah.app.ui.components.LalampahBottomBar
import com.lalampah.app.ui.components.UserAvatarImage

@Composable
fun ProfileScreen(
    onNavigateToEditProfile: () -> Unit = {},
    onNavigateToPaymentMethods: () -> Unit = {},
    onNavigateToTripHistory: () -> Unit = {},
    onLogout: () -> Unit,
    onTabSelected: (BottomTab) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        UserProfileRepository.init(context)
    }
    val userProfile by UserProfileRepository.userProfile.collectAsState()

    var showSubscribeDialog by remember { mutableStateOf(false) }
    var showVoucherDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var showPointsRedeemDialog by remember { mutableStateOf(false) }
    var showLevelBadgesDialog by remember { mutableStateOf(false) }

    val primaryBlue = Color(0xFF0284C7)
    val backgroundLight = Color(0xFFF0F6FC)
    val textDark = Color(0xFF0F172A)
    val textMuted = Color(0xFF64748B)

    Scaffold(
        bottomBar = {
            LalampahBottomBar(
                currentTab = BottomTab.PROFIL,
                onTabSelected = onTabSelected,
                onQrisClick = { onTabSelected(BottomTab.QRIS) }
            )
        },
        containerColor = backgroundLight
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // PROFILE AVATAR & NAME HEADER
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Avatar Container with unclipped Edit Badge on bottom-right rim
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clickable { onNavigateToEditProfile() },
                        contentAlignment = Alignment.Center
                    ) {
                        // User Profile Photo
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0F2FE))
                                .border(3.dp, Color(0xFF38BDF8), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            UserAvatarImage(
                                avatarUri = userProfile.avatarUri,
                                contentDescription = userProfile.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }

                        // Edit Badge Button at Bottom Right (Floating unclipped on the rim)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.BottomEnd)
                                .shadow(3.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color(0xFF0052CC))
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Profil",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = userProfile.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textDark
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "@${userProfile.username} • ${userProfile.mainRegion}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Green dot + Rank
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        )
                        Text(
                            text = userProfile.rank,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0284C7),
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // 3 STAT CARDS (TOTAL PERJALANAN, POIN LALAMPAH, LEVEL USER)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileStatCard(
                        count = "${userProfile.totalTrips}",
                        label = "TOTAL\nPERJALANAN",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToTripHistory
                    )
                    ProfileStatCard(
                        count = "${userProfile.lalampahPoints}",
                        label = "POIN\nLALAMPAH",
                        modifier = Modifier.weight(1f),
                        onClick = { showPointsRedeemDialog = true }
                    )
                    ProfileStatCard(
                        count = "${userProfile.userLevel}",
                        label = "LEVEL\nUSER",
                        modifier = Modifier.weight(1f),
                        onClick = { showLevelBadgesDialog = true }
                    )
                }
            }

            // PROMO BANNER: Berlangganan Lalampah+
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 3.dp,
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF0052CC),
                                        Color(0xFF0284C7)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(0.68f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Berlangganan\nLalampah+",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                lineHeight = 22.sp
                            )
                            Text(
                                text = "Nikmati diskon perjalanan hingga 50% setiap hari.",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                lineHeight = 15.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Button(
                                onClick = { showSubscribeDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White
                                ),
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Daftar Sekarang",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0052CC)
                                )
                            }
                        }

                        // Right illustration icon badge
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .align(Alignment.CenterEnd)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CardGiftcard,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }
            }

            // SECTION 1: AKUN
            item {
                ProfileSectionGroup(title = "AKUN") {
                    ProfileMenuRow(
                        icon = Icons.Outlined.Person,
                        title = "Edit Profil",
                        onClick = onNavigateToEditProfile
                    )
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    ProfileMenuRow(
                        icon = Icons.Outlined.CreditCard,
                        title = "Metode Pembayaran",
                        onClick = onNavigateToPaymentMethods
                    )
                }
            }

            // SECTION 2: AKTIVITAS
            item {
                ProfileSectionGroup(title = "AKTIVITAS") {
                    ProfileMenuRow(
                        icon = Icons.Outlined.History,
                        title = "Riwayat Perjalanan",
                        onClick = onNavigateToTripHistory
                    )
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    ProfileMenuRow(
                        icon = Icons.Outlined.ConfirmationNumber,
                        title = "Voucher Saya",
                        onClick = { showVoucherDialog = true }
                    )
                }
            }

            // SECTION 3: PENGATURAN
            item {
                ProfileSectionGroup(title = "PENGATURAN") {
                    ProfileMenuRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Pengaturan Notifikasi",
                        onClick = { showNotificationDialog = true }
                    )
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    ProfileMenuRow(
                        icon = Icons.Outlined.Language,
                        title = "Bahasa",
                        trailingText = userProfile.selectedLanguage,
                        onClick = { showLanguageDialog = true }
                    )
                }
            }

            // SECTION 4: BANTUAN
            item {
                ProfileSectionGroup(title = "BANTUAN") {
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = "Pusat Bantuan",
                        onClick = { showHelpDialog = true }
                    )
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    ProfileMenuRow(
                        icon = Icons.Outlined.Shield,
                        title = "Kebijakan Privasi",
                        onClick = { showPrivacyDialog = true }
                    )
                }
            }

            // KELUAR BUTTON
            item {
                Surface(
                    onClick = { showLogoutConfirmDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFE4E6),
                    border = BorderStroke(1.dp, Color(0xFFFECDD3)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = "Keluar",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Keluar",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444)
                        )
                    }
                }
            }

            // FOOTER APP VERSION
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "LALAMPAH V 1.0.0",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 1.2.sp
                    )
                }
            }
        }
    }

    // DIALOGS & ACTION SHEETS (Modern High-End Modals)
    if (showSubscribeDialog) {
        LalampahCustomModal(
            show = showSubscribeDialog,
            onDismissRequest = { showSubscribeDialog = false },
            title = "Lalampah+ Transit Pass",
            icon = Icons.Outlined.WorkspacePremium,
            iconColor = primaryBlue,
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Berlangganan",
            dismissText = "Nanti Saja",
            onDismiss = { showSubscribeDialog = false },
            onConfirm = {
                showSubscribeDialog = false
                Toast.makeText(context, "Selamat! Anda telah berlangganan Lalampah+!", Toast.LENGTH_SHORT).show()
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Dapatkan keuntungan ekstra mobilitas Kota Bandung:", fontSize = 13.sp, color = textDark)
                Text(text = "✓ Diskon 50% seluruh koridor TMB & TMP", fontSize = 12.5.sp, color = textDark, fontWeight = FontWeight.Medium)
                Text(text = "✓ Gratis transfer Feeder Angkot 2x sehari", fontSize = 12.5.sp, color = textDark, fontWeight = FontWeight.Medium)
                Text(text = "✓ Prioritas rute tercepat dan bebas iklan", fontSize = 12.5.sp, color = textDark, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = Color(0xFFEFF6FF),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Mulai dari Rp 49.000 / bulan",
                        fontWeight = FontWeight.Bold,
                        color = primaryBlue,
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (showVoucherDialog) {
        LalampahCustomModal(
            show = showVoucherDialog,
            onDismissRequest = { showVoucherDialog = false },
            title = "Voucher Saya",
            icon = Icons.Outlined.ConfirmationNumber,
            iconColor = primaryBlue,
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Tutup",
            onConfirm = { showVoucherDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VoucherItemRow("DISKON 50% TMB KORIDOR 1", "Berlaku s.d 31 Des 2026", "TMB50")
                VoucherItemRow("CASHBACK 35% GOPAY TRANSIT", "Min. transaksi Rp 4.000", "GOPAYTRANS")
                VoucherItemRow("GRATIS FEEDER ANGKOT K1", "Khusus jam sibuk sore", "FEEDERFREE")
            }
        }
    }

    if (showNotificationDialog) {
        var notifRute by remember { mutableStateOf(true) }
        var notifPromo by remember { mutableStateOf(true) }
        var notifGangguan by remember { mutableStateOf(true) }

        LalampahCustomModal(
            show = showNotificationDialog,
            onDismissRequest = { showNotificationDialog = false },
            title = "Pengaturan Notifikasi",
            icon = Icons.Outlined.Notifications,
            iconColor = primaryBlue,
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Simpan",
            dismissText = "Batal",
            onDismiss = { showNotificationDialog = false },
            onConfirm = {
                showNotificationDialog = false
                Toast.makeText(context, "Pengaturan notifikasi disimpan", Toast.LENGTH_SHORT).show()
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Kedatangan Bus Realtime", fontSize = 13.sp, color = textDark)
                    Switch(checked = notifRute, onCheckedChange = { notifRute = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Peringatan Gangguan Rute", fontSize = 13.sp, color = textDark)
                    Switch(checked = notifGangguan, onCheckedChange = { notifGangguan = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Promo & Info Terkini", fontSize = 13.sp, color = textDark)
                    Switch(checked = notifPromo, onCheckedChange = { notifPromo = it })
                }
            }
        }
    }

    if (showLanguageDialog) {
        val languages = listOf("Indonesia", "Basa Sunda", "English")
        LalampahCustomModal(
            show = showLanguageDialog,
            onDismissRequest = { showLanguageDialog = false },
            title = "Pilih Bahasa",
            icon = Icons.Outlined.Translate,
            iconColor = primaryBlue,
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Tutup",
            onConfirm = { showLanguageDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                languages.forEach { lang ->
                    val isSelected = (userProfile.selectedLanguage == lang)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, if (isSelected) primaryBlue else Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                UserProfileRepository.updateLanguage(lang)
                                showLanguageDialog = false
                                Toast.makeText(context, "Bahasa diubah ke $lang", Toast.LENGTH_SHORT).show()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = lang,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) primaryBlue else Color(0xFF1E293B)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = primaryBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHelpDialog) {
        LalampahCustomModal(
            show = showHelpDialog,
            onDismissRequest = { showHelpDialog = false },
            title = "Pusat Bantuan Dishub",
            icon = Icons.Outlined.HeadsetMic,
            iconColor = primaryBlue,
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Tutup",
            onConfirm = { showHelpDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Hubungi layanan pelanggan resmi Lalampah Kota Bandung:",
                    fontSize = 13.sp,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center
                )

                // Call Center 112
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(imageVector = Icons.Outlined.Phone, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Call Center Darurat 112", color = Color.White, fontWeight = FontWeight.Bold)
                }

                // WhatsApp Hotline
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/628112223333"))
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("WhatsApp: 0811-222-3333", color = Color.White, fontWeight = FontWeight.Bold)
                }

                // Email Support
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:cs@lalampah.bandung.go.id"))
                        context.startActivity(intent)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Email: cs@lalampah.bandung.go.id", color = textDark)
                }
            }
        }
    }

    if (showPrivacyDialog) {
        LalampahCustomModal(
            show = showPrivacyDialog,
            onDismissRequest = { showPrivacyDialog = false },
            title = "Kebijakan Privasi",
            icon = Icons.Outlined.Security,
            iconColor = primaryBlue,
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Mengerti",
            onConfirm = { showPrivacyDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Aplikasi Lalampah menjaga kerahasiaan data lokasi dan transaksi tiket pengguna untuk memberikan pengalaman navigasi transportasi publik yang aman dan transparan sesuai regulasi Pemerintah Kota Bandung.",
                    fontSize = 13.sp,
                    color = textDark,
                    lineHeight = 18.sp
                )
                Text(
                    text = "Data perjalanan Anda dienkripsi dan hanya digunakan untuk menghitung estimasi kedatangan bis dan integrasi tiket antar koridor.",
                    fontSize = 12.5.sp,
                    color = Color(0xFF64748B),
                    lineHeight = 17.sp
                )
            }
        }
    }

    LalampahConfirmDialog(
        show = showLogoutConfirmDialog,
        onDismissRequest = { showLogoutConfirmDialog = false },
        title = "Konfirmasi Keluar",
        message = "Apakah Anda yakin ingin keluar dari akun Lalampah Anda? Sesi tiket dan preferensi rute Anda akan tersimpan dengan aman.",
        confirmText = "Keluar",
        dismissText = "Batal",
        icon = Icons.AutoMirrored.Filled.Logout,
        iconColor = Color(0xFF0C4A9E),
        iconBgColor = Color(0xFFEFF6FF),
        confirmButtonColor = Color(0xFF0C4A9E),
        onConfirm = {
            showLogoutConfirmDialog = false
            UserProfileRepository.logout(context)
            onLogout()
        }
    )

    if (showPointsRedeemDialog) {
        val rewards = listOf(
            Triple("Voucher Diskon 50% Tiket Bis", 200, "Potongan 50% di koridor TMB/TMP mana saja"),
            Triple("Tiket Gratis 1x Perjalanan", 350, "Bebas naik 1x rute bus atau feeder tanpa bayar"),
            Triple("Potongan Rp 10.000 Lalampah Pass", 1000, "Diskon langganan bulanan tanpa batas"),
            Triple("Merchandise Gantungan Lalampah", 1200, "Edisi spesial Pasundan collectible item")
        )

        LalampahCustomModal(
            show = showPointsRedeemDialog,
            onDismissRequest = { showPointsRedeemDialog = false },
            title = "Katalog Hadiah & Poin",
            icon = Icons.Outlined.Stars,
            iconColor = Color(0xFFD97706),
            iconBgColor = Color(0xFFFEF3C7),
            confirmText = "Tutup",
            onConfirm = { showPointsRedeemDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Header Poin Aktif
                Surface(
                    color = Color(0xFFFFFBEB),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Saldo Poin Lalampah Anda", fontSize = 11.5.sp, color = Color(0xFF92400E))
                            Text(text = "${userProfile.lalampahPoints} Poin", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFB45309))
                        }
                        Icon(imageVector = Icons.Outlined.MonetizationOn, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(28.dp))
                    }
                }

                Text(
                    text = "Pilih hadiah yang ingin Anda tukar:",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textDark
                )

                rewards.forEach { (rewardTitle, pointsCost, rewardDesc) ->
                    val canAfford = userProfile.lalampahPoints >= pointsCost
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = rewardTitle, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = textDark)
                                Text(text = rewardDesc, fontSize = 10.5.sp, color = textMuted, lineHeight = 13.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = "$pointsCost Poin", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val success = UserProfileRepository.redeemPoints(pointsCost, rewardTitle, context)
                                    if (success) {
                                        Toast.makeText(context, "Selamat! $rewardTitle berhasil ditukar!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Poin Anda tidak mencukupi", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF0C4A9E),
                                    disabledContainerColor = Color(0xFFCBD5E1)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (canAfford) "Tukar" else "Kurang",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLevelBadgesDialog) {
        LalampahCustomModal(
            show = showLevelBadgesDialog,
            onDismissRequest = { showLevelBadgesDialog = false },
            title = "Tingkat & Badge Penjelajah",
            icon = Icons.Outlined.EmojiEvents,
            iconColor = Color(0xFF2563EB),
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Tutup",
            onConfirm = { showLevelBadgesDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Info Level Saat Ini
                Surface(
                    color = Color(0xFFEFF6FF),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "Level ${userProfile.userLevel}: Penjelajah Kota Aktif", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E40AF))
                            Text(text = "4.850 / 5.000 XP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                        }
                        LinearProgressIndicator(
                            progress = { 0.97f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = Color(0xFF2563EB),
                            trackColor = Color(0xFFDBEAFE)
                        )
                        Text(
                            text = "Hanya butuh 3 perjalanan lagi untuk naik ke Level 11 (Duta Pasundan).",
                            fontSize = 10.5.sp,
                            color = Color(0xFF1E3A8A)
                        )
                    }
                }

                Text(text = "Lencana yang Berhasil Diraih:", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = textDark)

                listOf(
                    Pair("Penumpang Perdana", "Menyelesaikan perjalanan transit pertama di Kota Bandung"),
                    Pair("Komuter Setia", "Naik bus umum lebih dari 15 kali dalam sebulan"),
                    Pair("Pahlawan Emisi", "Menghemat hingga 25kg jejak karbon dengan naik bus"),
                    Pair("Master QRIS", "Melakukan 10x pembayaran non-tunai bebas repot")
                ).forEach { (badgeTitle, badgeDesc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF8FAFC))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(18.dp))
                        Column {
                            Text(text = badgeTitle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textDark)
                            Text(text = badgeDesc, fontSize = 10.5.sp, color = textMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    count: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = count,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center,
                lineHeight = 12.sp,
                letterSpacing = 0.4.sp
            )
        }
    }
}

@Composable
private fun ProfileSectionGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF64748B),
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(start = 2.dp)
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(0xFFE0F2FE)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF0284C7),
                modifier = Modifier.size(20.dp)
            )
        }

        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF0F172A),
            modifier = Modifier.weight(1f)
        )

        if (trailingText != null) {
            Text(
                text = trailingText,
                fontSize = 12.5.sp,
                color = Color(0xFF64748B)
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF94A3B8),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun VoucherItemRow(title: String, subtitle: String, code: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFEFF6FF),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                Text(text = subtitle, fontSize = 10.5.sp, color = Color(0xFF64748B))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0284C7))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(text = code, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
