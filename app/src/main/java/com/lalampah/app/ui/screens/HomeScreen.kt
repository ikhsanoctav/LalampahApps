package com.lalampah.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.R
import com.lalampah.app.data.model.TransitDummyData
import com.lalampah.app.data.repository.NotificationRepository
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.data.api.LalampahSyncRepository
import com.lalampah.app.ui.components.BottomTab
import com.lalampah.app.ui.components.InteractiveTransitMap
import com.lalampah.app.ui.components.LalampahBottomBar
import com.lalampah.app.ui.components.LalampahCustomModal
import com.lalampah.app.ui.components.QRISDialog
import com.lalampah.app.ui.components.UserAvatarImage
import com.lalampah.app.ui.theme.*
import kotlinx.coroutines.delay

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.lalampah.app.data.location.DeviceLocation
import com.lalampah.app.data.location.UserLocationHelper
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import com.lalampah.app.ui.components.ActiveTicketDrawer
import com.lalampah.app.ui.components.TransitBusRefreshIndicator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToSearch: () -> Unit,
    onNavigateToRute: () -> Unit,
    onNavigateToNotification: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    onNavigateToFullTicket: ((routeTitle: String, txId: String, paymentMethod: String) -> Unit)? = null
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        NotificationRepository.init(context)
        UserProfileRepository.init(context)

        // 1. Sinkronisasi Data Profil, Transit & Berita Terkini dari Lalampah-Web Backend
        LalampahSyncRepository.ensureAuthenticated(context)
        LalampahSyncRepository.syncProfileOnline(context)
        LalampahSyncRepository.syncRoutes(context)
        LalampahSyncRepository.syncLiveBuses(context)
        LalampahSyncRepository.syncNews(context)
        LalampahSyncRepository.syncActiveTickets(context)
        LalampahSyncRepository.syncTicketHistory(context)
        LalampahSyncRepository.syncActiveCampaign(context)
    }

    // Polling Telematika GPS Bus Real-Time setiap 10 detik
    LaunchedEffect(Unit) {
        while (true) {
            delay(10000L)
            LalampahSyncRepository.syncLiveBuses(context)
        }
    }
    val userProfile by UserProfileRepository.userProfile.collectAsState()
    val activeTicket by UserProfileRepository.activeTicket.collectAsState()
    val notifications by NotificationRepository.notifications.collectAsState()
    val unreadNotificationsCount = remember(notifications) { notifications.count { !it.isRead } }
    val hasUnreadNotifications = unreadNotificationsCount > 0

    var showQrisDialog by remember { mutableStateOf(false) }
    var showFavoritesModal by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    var userLocation by remember { mutableStateOf(DeviceLocation()) }
    var isLocating by remember { mutableStateOf(false) }

    val currentHour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val greeting = remember(currentHour) {
        when (currentHour) {
            in 4..10 -> "Wilujeng Enjing," // Pagi
            in 11..14 -> "Wilujeng Siang," // Siang
            in 15..17 -> "Wilujeng Sonten," // Sore
            else -> "Wilujeng Wengi," // Malam
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fine || coarse) {
            isLocating = true
            UserLocationHelper.fetchCurrentLocation(context) { loc ->
                userLocation = loc
                isLocating = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (UserLocationHelper.hasLocationPermission(context)) {
            isLocating = true
            UserLocationHelper.fetchCurrentLocation(context) { loc ->
                userLocation = loc
                isLocating = false
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Scaffold(
        bottomBar = {
            LalampahBottomBar(
                currentTab = BottomTab.BERANDA,
                onTabSelected = { tab ->
                    if (tab == BottomTab.BERANDA) {
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    }
                    onTabSelected(tab)
                },
                onQrisClick = { onTabSelected(BottomTab.QRIS) }
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    coroutineScope.launch {
                        isRefreshing = true
                        LalampahSyncRepository.ensureAuthenticated(context)
                        LalampahSyncRepository.syncRoutes(context)
                        LalampahSyncRepository.syncLiveBuses(context)
                        LalampahSyncRepository.syncNews(context)
                        LalampahSyncRepository.syncActiveTickets(context)
                        LalampahSyncRepository.syncTicketHistory(context)
                        LalampahSyncRepository.syncActiveCampaign(context)
                        if (UserLocationHelper.hasLocationPermission(context)) {
                            UserLocationHelper.fetchCurrentLocation(context) { loc ->
                                userLocation = loc
                            }
                        }
                        delay(1200L)
                        isRefreshing = false
                    }
                },
                state = pullToRefreshState,
                modifier = Modifier.fillMaxSize(),
                indicator = {
                    if (isRefreshing || pullToRefreshState.distanceFraction > 0.05f) {
                        TransitBusRefreshIndicator(
                            isRefreshing = isRefreshing,
                            pullFraction = pullToRefreshState.distanceFraction,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(top = 8.dp)
                        )
                    }
                }
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = if (activeTicket != null) 160.dp else 24.dp)
                ) {
            // Header Card Gradasi Biru Khas Jawa Barat dengan Motif Batik Mega Mendung
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0F3A66), // Deep Pasundan Navy
                                    Color(0xFF1D4ED8), // Royal Blue
                                    Color(0xFF2563EB)  // Vibrant Transit Blue
                                )
                            )
                        )
                ) {
                    // Motif Batik Mega Mendung Asli Jawa Barat di Pojok Kanan Atas
                    Image(
                        painter = painterResource(id = R.drawable.ic_batik_megamendung),
                        contentDescription = "Batik Mega Mendung Jawa Barat",
                        modifier = Modifier
                            .size(width = 220.dp, height = 130.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 20.dp, y = (-5).dp)
                            .alpha(0.18f),
                        contentScale = ContentScale.Fit
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // User Avatar, Sapaan Sunda & Lonceng Notifikasi
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onTabSelected(BottomTab.PROFIL) }
                            ) {
                                // User Profile Photo with crisp white ring
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .border(2.5.dp, Color.White, CircleShape),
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

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = greeting,
                                        fontSize = 13.5.sp,
                                        color = Color(0xFFBAE6FD),
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 0.2.sp
                                    )
                                    Text(
                                        text = userProfile.name,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            // Notification Bell with Frosted Glass Surface & Outer Numeric Badge
                            Box(
                                modifier = Modifier.size(44.dp)
                            ) {
                                Surface(
                                    onClick = onNavigateToNotification,
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.20f),
                                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Notifications,
                                            contentDescription = "Notifikasi",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                // Red Numeric Badge placed on top-right edge/rim of the bell button
                                if (unreadNotificationsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 3.dp, y = (-3).dp)
                                            .defaultMinSize(minWidth = 19.dp, minHeight = 19.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEF4444))
                                            .border(1.5.dp, Color.White, CircleShape)
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (unreadNotificationsCount > 9) "9+" else "$unreadNotificationsCount",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        // Floating Search Bar inside Header Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToSearch() }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Mau ke mana hari ini? (Cari rute Bandung & Jabar)",
                                    fontSize = 13.5.sp,
                                    color = Color(0xFF64748B),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // 4 Quick Actions (Berita, Rute Terdekat, Pencarian Rute, Favorit)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QuickActionButton(
                        title = "Berita",
                        icon = Icons.AutoMirrored.Outlined.Article,
                        bgColor = Color(0xFFE8F1FC),
                        iconColor = Color(0xFF2563EB),
                        onClick = { onTabSelected(BottomTab.BERITA) }
                    )
                    QuickActionButton(
                        title = "Rute Terdekat",
                        icon = Icons.Filled.NearMe,
                        bgColor = Color(0xFFD1F4E0),
                        iconColor = Color(0xFF15803D),
                        onClick = onNavigateToRute
                    )
                    QuickActionButton(
                        title = "Pencarian Rute",
                        icon = Icons.AutoMirrored.Outlined.AltRoute,
                        bgColor = Color(0xFFFFECD1),
                        iconColor = Color(0xFFEA580C),
                        onClick = onNavigateToSearch
                    )
                    QuickActionButton(
                        title = "Favorit",
                        icon = Icons.Outlined.StarOutline,
                        bgColor = Color(0xFFEDE7F6),
                        iconColor = Color(0xFF6366F1),
                        onClick = { showFavoritesModal = true }
                    )
                }
            }

            // Realtime Aerial Satellite Map Location Card (Matching Mockup with West Java Accent)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .height(180.dp)
                        .shadow(4.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onNavigateToRute() }
                ) {
                    // Aerial Satellite Map Photography
                    Image(
                        painter = painterResource(id = R.drawable.home_map_aerial_bandung),
                        contentDescription = "Peta Bandung",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Subtle bottom gradient for pill readability
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.55f)
                                    ),
                                    startY = 180f
                                )
                            )
                    )

                    // Current Location Overlay Pill (Default to iconic Bandung landmark if emulator/Mountain View)
                    val displayArea = when {
                        userLocation.areaName.contains("Mountain View", ignoreCase = true) ||
                        userLocation.areaName.isBlank() ||
                        userLocation.areaName.contains("California", ignoreCase = true) -> "Gedung Sate, Bandung"
                        else -> userLocation.areaName
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                            .shadow(2.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = "Lokasi",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Lokasi Saat Ini: $displayArea",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Section "Berita Transportasi Umum"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Berita Transportasi Umum",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Semua",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2563EB),
                        modifier = Modifier.clickable { onTabSelected(BottomTab.BERITA) }
                    )
                }
            }

            // Primary Blue Alert Banner with Batik Megamendung Jawa Barat Watermark
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF1D4ED8),
                                    Color(0xFF2563EB)
                                )
                            )
                        )
                        .clickable { onTabSelected(BottomTab.BERITA) }
                ) {
                    // Authentic Batik Mega Mendung Jawa Barat di Sudut Kanan Kartu
                    Image(
                        painter = painterResource(id = R.drawable.ic_batik_megamendung),
                        contentDescription = "Batik Mega Mendung Jawa Barat",
                        modifier = Modifier
                            .size(width = 160.dp, height = 100.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 15.dp, y = 10.dp)
                            .alpha(0.20f),
                        contentScale = ContentScale.Fit
                    )

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // ALERT Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF1E3A8A))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "ALERT",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF93C5FD)
                                )
                            }

                            // Dishub Jabar Official Header
                            Text(
                                text = "DISHUB JAWA BARAT • INFO",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFBFDBFE),
                                letterSpacing = 0.8.sp
                            )
                        }

                        Text(
                            text = "Bus Metro Jabar Trans Koridor 2 Tidak Beroprasi",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 20.sp
                        )

                        Text(
                            text = "Dikarenakan Jalan Ir.H.Juanda sedang ditutup, karena ada Kegiatan BDGRUN2026",
                            fontSize = 12.sp,
                            color = Color(0xFFDBEAFE),
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Sub-news 2 side-by-side cards
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1
                    NewsMiniCard(
                        modifier = Modifier.weight(1f),
                        title = "Tarif baru Feeder Metro Jabar Trans Rp",
                        timestamp = "2 hari lalu",
                        onClick = { onTabSelected(BottomTab.BERITA) }
                    )

                    // Card 2
                    NewsMiniCard(
                        modifier = Modifier.weight(1f),
                        title = "Peluncuran Feeder Koridor baru Cicah...",
                        timestamp = "Hari ini",
                        onClick = { onTabSelected(BottomTab.BERITA) }
                    )
                }
            }

            // Section "Halte Terdekat"
            item {
                Text(
                    text = "Halte Terdekat",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp)
                )
            }

            // Halte Terdekat Card 1: TMB-01 Cibiru - Cibeureum
            item {
                HalteTransitCard(
                    routeCode = "TMB-01",
                    badgeColor = Color(0xFF1D4ED8),
                    routeName = "Cicaheum – Leuwipanjang",
                    statusText = "Tiba dalam 4 menit",
                    isUrgentDot = true,
                    isVan = false,
                    onClick = { onNavigateToDetail("TMB-01") }
                )
            }

            // Halte Terdekat Card 2: 05 Cicaheum - Ledeng (Angkot/Feeder)
            item {
                HalteTransitCard(
                    routeCode = "AK-08",
                    badgeColor = Color(0xFF15803D),
                    routeName = "Cicaheum – Ledeng",
                    statusText = "Jarak 250m • Siap jalan",
                    isLocationPin = true,
                    isVan = true,
                    onClick = { onNavigateToDetail("AK-08") }
                )
            }

            // Halte Terdekat Card 3: TMB-03 Cicaheum - Sarijadi
            item {
                HalteTransitCard(
                    routeCode = "TMP-04D",
                    badgeColor = Color(0xFF2563EB),
                    routeName = "Leuwipanjang – Dago",
                    statusText = "Tiba dalam 12 menit",
                    isVan = false,
                    onClick = { onNavigateToDetail("TMP-04D") }
                )
            }
        }
    }

    // Active Ticket Drawer: Kartu mengambang yang dapat digulir ke atas untuk memunculkan QR Tiket Aktif (2 jam)
    ActiveTicketDrawer(
        activeTicket = activeTicket,
        modifier = Modifier.align(Alignment.BottomCenter),
        onNavigateToFullTicket = {
            activeTicket?.let { ticket ->
                onNavigateToFullTicket?.invoke(ticket.routeTitle, ticket.txId, ticket.paymentMethod)
            }
        }
    )
}
}

    if (showQrisDialog) {
        QRISDialog(onDismiss = { showQrisDialog = false })
    }

    if (showFavoritesModal) {
        LalampahCustomModal(
            show = showFavoritesModal,
            onDismissRequest = { showFavoritesModal = false },
            title = "Rute Favorit Anda",
            icon = Icons.Filled.Star,
            iconColor = Color(0xFFF59E0B),
            iconBgColor = Color(0xFFFEF3C7),
            confirmText = "Tutup",
            onConfirm = { showFavoritesModal = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (userProfile.savedFavorites.isEmpty()) {
                    Text(
                        text = "Belum ada rute favorit yang Anda simpan.\n\nBuka menu Rute dan tekan tombol bintang di halaman Detail Rute untuk menyimpan rute langganan Anda.",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B),
                        lineHeight = 18.sp
                    )
                } else {
                    Text(
                        text = "Pilih rute favorit Anda untuk langsung melihat jadwal dan posisi bus terkini:",
                        fontSize = 12.5.sp,
                        color = Color(0xFF475569)
                    )
                    userProfile.savedFavorites.forEach { favCode ->
                        val route = TransitDummyData.findRoute(favCode)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showFavoritesModal = false
                                    onNavigateToDetail(favCode)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(route.colorHex))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = favCode,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = route.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF0F172A)
                                        )
                                        Text(
                                            text = "${route.fare} • Tiap ${route.intervalMinutes} mnt",
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    title: String,
    icon: ImageVector,
    bgColor: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(2.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconColor,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF1E293B)
        )
    }
}

@Composable
private fun NewsMiniCard(
    modifier: Modifier = Modifier,
    title: String,
    timestamp: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(2.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFEBF3FC))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timestamp,
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun HalteTransitCard(
    routeCode: String,
    badgeColor: Color,
    routeName: String,
    statusText: String,
    isUrgentDot: Boolean = false,
    isLocationPin: Boolean = false,
    isVan: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Leading Icon Container
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isVan) Color(0xFFE8F8F0) else Color(0xFFEFF6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isVan) Icons.Default.AirportShuttle else Icons.Default.DirectionsBus,
                        contentDescription = null,
                        tint = if (isVan) Color(0xFF15803D) else Color(0xFF2563EB),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Badge Pill
                        val displayCode = routeCode.trim()
                        Box(
                            modifier = Modifier
                                .widthIn(min = 60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeColor)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayCode,
                                fontSize = if (displayCode.length > 6) 10.5.sp else 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                letterSpacing = (-0.2).sp
                            )
                        }
                        Text(
                            text = routeName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isUrgentDot) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFDC2626))
                            )
                        } else if (isLocationPin) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        Text(
                            text = statusText,
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Detail",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

