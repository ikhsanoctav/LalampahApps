package com.lalampah.app.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lalampah.app.R
import com.lalampah.app.data.model.NotificationModel
import com.lalampah.app.data.repository.NotificationRepository
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.ui.components.LalampahCustomModal

@Composable
fun NotificationScreen(
    onBack: () -> Unit,
    onNavigateToTicket: (routeTitle: String, txId: String) -> Unit = { _, _ -> },
    onNavigateToRoute: (routeCode: String) -> Unit = {},
    onNavigateToNews: (newsId: String) -> Unit = {}
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        NotificationRepository.init(context)
    }

    val notifications by NotificationRepository.notifications.collectAsState()
    val userProfile by UserProfileRepository.userProfile.collectAsState()

    var showSettingsDialog by remember { mutableStateOf(false) }
    var selectedNotification by remember { mutableStateOf<NotificationModel?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        val screenWidth = maxWidth
        val horizontalPadding = if (screenWidth < 360.dp) 14.dp else 18.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // --- 1. Top App Bar ---
            Surface(
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Color(0xFF0C4A9E),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Text(
                            text = "Notifikasi",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }

                    IconButton(
                        onClick = {
                            showSettingsDialog = true
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Pengaturan",
                            tint = Color(0xFF0C4A9E),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // --- 2. Main Scrollable Content ---
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    horizontal = horizontalPadding,
                    vertical = 16.dp
                )
            ) {
                // Header: "Notifikasi" & "Tandai Semua Dibaca"
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Notifikasi",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )

                        if (notifications.any { !it.isRead }) {
                            Text(
                                text = "Tandai Semua Dibaca",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0C4A9E),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        NotificationRepository.markAllAsRead(context)
                                        Toast.makeText(context, "Semua notifikasi ditandai dibaca", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                val recentList = notifications.filter { it.isRecent }
                val earlierList = notifications.filter { !it.isRecent }

                // Empty State jika tidak ada notifikasi sama sekali
                if (recentList.isEmpty() && earlierList.isEmpty()) {
                    item {
                        NotificationEmptyState()
                    }
                }

                // Section "TERBARU"
                if (recentList.isNotEmpty()) {
                    item {
                        Text(
                            text = "TERBARU",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                        )
                    }

                    items(recentList.size) { index ->
                        val item = recentList[index]
                        CleanNotificationCard(
                            item = item,
                            onClick = {
                                NotificationRepository.markAsRead(item.id, context)
                                selectedNotification = item
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Section "SEBELUMNYA"
                if (earlierList.isNotEmpty()) {
                    item {
                        Text(
                            text = "SEBELUMNYA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)
                        )
                    }

                    items(earlierList.size) { index ->
                        val item = earlierList[index]
                        CleanNotificationCard(
                            item = item,
                            onClick = {
                                NotificationRepository.markAsRead(item.id, context)
                                selectedNotification = item
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Card: "PEMBARUAN SISTEM - Lalampah v2.1"
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    CleanSystemUpdateCard(
                        onClick = {
                            showUpdateDialog = true
                        },
                        onUpdateClick = {
                            showUpdateDialog = true
                        }
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }

        // --- 3. Detail Notification Dialog / BottomSheet ---
        selectedNotification?.let { item ->
            NotificationDetailDialog(
                item = item,
                onDismiss = { selectedNotification = null },
                onActionClick = {
                    val notif = selectedNotification
                    selectedNotification = null
                    if (notif != null) {
                        when (notif.actionType) {
                            "TICKET" -> {
                                val parts = notif.actionPayload.split("#")
                                val route = parts.getOrNull(0) ?: "TMB-01: Dago - Leuwi Panjang"
                                val txId = parts.getOrNull(1) ?: "LP-9823412"
                                onNavigateToTicket(route, txId)
                            }
                            "ROUTE" -> {
                                val routeCode = notif.actionPayload.ifEmpty { "TMB-02" }
                                onNavigateToRoute(routeCode)
                            }
                            "NEWS" -> {
                                val newsId = notif.actionPayload.ifEmpty { "news-tarif-integrasi" }
                                onNavigateToNews(newsId)
                            }
                            else -> {
                                // Default dismiss
                            }
                        }
                    }
                }
            )
        }

        // --- 4. System Update Detail Modal ---
        if (showUpdateDialog) {
            SystemUpdateDialog(
                onDismiss = { showUpdateDialog = false },
                onConfirm = {
                    showUpdateDialog = false
                    Toast.makeText(context, "Aplikasi Lalampah sudah menggunakan versi terbaru (v2.1)", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // --- 5. Settings Dialog ---
        if (showSettingsDialog) {
            var tripNotif by remember { mutableStateOf(userProfile.tripNotificationsEnabled) }
            var promoNotif by remember { mutableStateOf(userProfile.promoNotificationsEnabled) }
            var newsNotif by remember { mutableStateOf(userProfile.newsNotificationsEnabled) }
            var soundVibrate by remember { mutableStateOf(userProfile.soundVibrateEnabled) }

            LalampahCustomModal(
                show = showSettingsDialog,
                onDismissRequest = { showSettingsDialog = false },
                title = "Pengaturan Notifikasi",
                icon = Icons.Outlined.Settings,
                iconColor = Color(0xFF0C4A9E),
                iconBgColor = Color(0xFFEFF6FF),
                confirmText = "Simpan",
                dismissText = "Batal",
                onDismiss = { showSettingsDialog = false },
                onConfirm = {
                    UserProfileRepository.updateNotificationPreferences(
                        tripNotif = tripNotif,
                        promoNotif = promoNotif,
                        newsNotif = newsNotif,
                        soundVibrate = soundVibrate,
                        context = context
                    )
                    showSettingsDialog = false
                    Toast.makeText(context, "Preferensi notifikasi disimpan", Toast.LENGTH_SHORT).show()
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Kelola notifikasi yang ingin Anda terima di aplikasi Lalampah:",
                        fontSize = 12.5.sp,
                        color = Color(0xFF64748B),
                        lineHeight = 17.sp
                    )

                    // Setting 1: Perjalanan & Bus
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Info Perjalanan & Armada", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            Text(text = "Jadwal kedatangan bus, keterlambatan & tiket aktif", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Switch(
                            checked = tripNotif,
                            onCheckedChange = { tripNotif = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF0C4A9E)
                            )
                        )
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    // Setting 2: Promo & Diskon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Promo & Voucher Diskon", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            Text(text = "Cashback e-wallet dan penawaran tiket transit", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Switch(
                            checked = promoNotif,
                            onCheckedChange = { promoNotif = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF0C4A9E)
                            )
                        )
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    // Setting 3: Berita & Layanan Dishub
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Berita & Rekayasa Rute", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            Text(text = "Pengumuman koridor baru & perubahan tarif Dishub", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Switch(
                            checked = newsNotif,
                            onCheckedChange = { newsNotif = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF0C4A9E)
                            )
                        )
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    // Setting 4: Suara & Getaran
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Suara & Getar Peringatan", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            Text(text = "Aktifkan audio notifikasi saat bus tiba", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Switch(
                            checked = soundVibrate,
                            onCheckedChange = { soundVibrate = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF0C4A9E)
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean & modern Notification Card without ugly radioactive green border.
 * Features:
 * - Subtle status border
 * - Category-tinted icon
 * - Unread blue dot indicator
 * - Right chevron indicating it is clickable
 */
@Composable
private fun CleanNotificationCard(
    item: NotificationModel,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = if (item.isRead) 1.dp else 2.5.dp,
        border = BorderStroke(
            1.dp,
            if (item.isRead) Color(0xFFE2E8F0) else item.badgeColor.copy(alpha = 0.28f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Container
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.badgeText,
                    tint = item.iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(13.dp))

            // Body Column
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Top Row: Category Badge & Time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = item.badgeColor,
                        letterSpacing = 0.5.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = item.timeAgo,
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                        if (!item.isRead) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(item.badgeColor)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Content Text
                Text(
                    text = item.content,
                    fontSize = 13.sp,
                    fontWeight = if (item.isContentBold || !item.isRead) FontWeight.SemiBold else FontWeight.Normal,
                    color = Color(0xFF1E293B),
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Subtle Right Arrow to signify clickability
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = "Buka",
                tint = Color(0xFFCBD5E1),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

/**
 * Modern System Update Card
 */
@Composable
private fun CleanSystemUpdateCard(
    onClick: () -> Unit,
    onUpdateClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF0F7FF),
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Background Watermark Logo (clean & proportional)
            Image(
                painter = painterResource(id = R.drawable.logo_lalampah),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alpha = 0.12f,
                modifier = Modifier
                    .size(130.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 10.dp)
            )

            // Foreground Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Header badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF0C4A9E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = "PEMBARUAN SISTEM",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0C4A9E),
                        letterSpacing = 0.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Title
                Text(
                    text = "Lalampah v2.1",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Subtitle
                Text(
                    text = "Aplikasi Lalampah versi 2.1 kini lebih stabil dan cepat untuk perjalanan harianmu di Kota Bandung.",
                    fontSize = 12.5.sp,
                    color = Color(0xFF475569),
                    lineHeight = 17.sp,
                    modifier = Modifier.fillMaxWidth(0.85f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // "Update Sekarang" Button
                Button(
                    onClick = onUpdateClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0C4A9E)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 9.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Text(
                        text = "Update Sekarang",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Interactive Detail Dialog when user clicks a notification
 */
@Composable
private fun NotificationDetailDialog(
    item: NotificationModel,
    onDismiss: () -> Unit,
    onActionClick: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                // Header: Icon + Category + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(item.iconBgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column {
                            Text(
                                text = item.badgeText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = item.badgeColor
                            )
                            Text(
                                text = item.timeAgo,
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Detail Title
                Text(
                    text = item.detailTitle.ifEmpty { item.content },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    lineHeight = 23.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Detail Body
                Text(
                    text = item.detailBody.ifEmpty { item.content },
                    fontSize = 13.5.sp,
                    color = Color(0xFF334155),
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Text(
                            text = "Tutup",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569)
                        )
                    }

                    if (item.actionType != "INFO" || item.actionLabel.isNotEmpty()) {
                        Button(
                            onClick = onActionClick,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (item.badgeColor == Color(0xFFDC2626)) Color(0xFFDC2626) else Color(0xFF0C4A9E)
                            )
                        ) {
                            Text(
                                text = item.actionLabel.ifEmpty { "Lihat Rincian" },
                                fontSize = 13.sp,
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

/**
 * System Update Modal Dialog
 */
@Composable
private fun SystemUpdateDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                // Top Icon + Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFEFF6FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.RocketLaunch,
                            contentDescription = null,
                            tint = Color(0xFF0C4A9E),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Lalampah v2.1 Siap Digunakan",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Versi Terbaru (Build 2026.11)",
                            fontSize = 11.5.sp,
                            color = Color(0xFF0C4A9E),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Pembaruan ini mencakup perbaikan dan peningkatan fitur:",
                    fontSize = 12.5.sp,
                    color = Color(0xFF64748B)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Changelog Items
                val changelog = listOf(
                    "Pelacakan armada real-time dengan akurasi GPS lebih presisi.",
                    "Integrasi sistem tarif satu harga antara TMB & Feeder angkot.",
                    "Antarmuka pengguna lebih bersih, cepat, dan hemat baterai."
                )

                changelog.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier
                                .size(16.dp)
                                .padding(top = 2.dp)
                        )
                        Text(
                            text = item,
                            fontSize = 12.5.sp,
                            color = Color(0xFF334155),
                            lineHeight = 18.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0C4A9E)
                    )
                ) {
                    Text(
                        text = "Aplikasi Sudah Versi Terbaru",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Empty State when no notifications exist
 */
@Composable
private fun NotificationEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color(0xFFF1F5F9)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsNone,
                contentDescription = null,
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Belum Ada Notifikasi",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E293B)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Pemberitahuan terkait tiket aktif, pengalihan rute jalan, dan promo akan muncul di sini.",
            fontSize = 12.5.sp,
            color = Color(0xFF64748B),
            lineHeight = 18.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
