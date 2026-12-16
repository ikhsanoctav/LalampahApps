package com.lalampah.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.lalampah.app.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.lalampah.app.data.api.LalampahSyncRepository
import com.lalampah.app.data.model.TransitDummyData
import com.lalampah.app.data.model.TransitRoute
import com.lalampah.app.data.model.TransitType
import com.lalampah.app.data.repository.NotificationRepository
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.ui.components.BANDUNG_PRESET_PLACES
import com.lalampah.app.ui.components.BottomTab
import com.lalampah.app.ui.components.InteractiveTransitMap
import com.lalampah.app.ui.components.LalampahBottomBar
import com.lalampah.app.ui.components.MapPlace
import com.lalampah.app.ui.components.QRISDialog
import com.lalampah.app.ui.components.UserAvatarImage

enum class SheetCollapseState {
    COLLAPSED, // Peek bar (~74.dp) - 90%+ peta terlihat luas
    HALF,      // Tampilan normal (~52% tinggi layar)
    EXPANDED   // Tampilan penuh daftar rute (~90% tinggi layar)
}

@Composable
fun RuteScreen(
    onNavigateToDetail: (String) -> Unit,
    onNavigateToNotification: () -> Unit,
    onTabSelected: (BottomTab) -> Unit
) {
    val notifications by NotificationRepository.notifications.collectAsState()
    val userProfile by UserProfileRepository.userProfile.collectAsState()
    val unreadNotificationsCount = remember(notifications) { notifications.count { !it.isRead } }
    val hasUnreadNotifications = unreadNotificationsCount > 0

    val currentHour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val greeting = remember(currentHour) {
        when (currentHour) {
            in 4..10 -> "Wilujeng Enjing,"
            in 11..14 -> "Wilujeng Siang,"
            in 15..17 -> "Wilujeng Sonten,"
            else -> "Wilujeng Wengi,"
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Semua") }
    var showQrisDialog by remember { mutableStateOf(false) }
    var sheetState by remember { mutableStateOf(SheetCollapseState.HALF) }
    var targetPlaceToFly by remember { mutableStateOf<MapPlace?>(null) }

    val context = LocalContext.current
    val allRoutes by TransitDummyData.routesFlow.collectAsState()
    val activeCampaign by LalampahSyncRepository.activeCampaign.collectAsState()
    val activeCampaignsList by LalampahSyncRepository.activeCampaigns.collectAsState()
    var activeBannerIndex by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        LalampahSyncRepository.syncActiveCampaign(context)
    }

    LaunchedEffect(activeCampaignsList.size) {
        if (activeCampaignsList.size > 1) {
            while (true) {
                kotlinx.coroutines.delay(4500)
                activeBannerIndex = (activeBannerIndex + 1) % activeCampaignsList.size
            }
        }
    }
    val filterOptions = listOf("Semua", "TMB", "Teman Bus (TMP)", "Angkot")

    // 1. Matched Places / Destinations (e.g. Alun-Alun, Dago, Gedung Sate, ITB, Ciwalk, etc.)
    val matchedPlaces = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) emptyList()
        else {
            BANDUNG_PRESET_PLACES.filter {
                it.name.contains(q, ignoreCase = true) ||
                it.address.contains(q, ignoreCase = true) ||
                it.type.contains(q, ignoreCase = true) ||
                it.routes.any { r -> r.contains(q, ignoreCase = true) }
            }
        }
    }

    // 2. Direct Matched Routes
    val filteredRoutes = remember(searchQuery, selectedFilter, allRoutes) {
        val query = searchQuery.trim()
        allRoutes.filter { route ->
            val matchesFilter = when (selectedFilter) {
                "TMB" -> route.type == TransitType.TMB
                "Angkot" -> route.type == TransitType.ANGKOT
                "Teman Bus (TMP)" -> route.type == TransitType.TEMAN_BUS
                else -> true
            }
            val matchesSearch = query.isEmpty() ||
                route.name.contains(query, ignoreCase = true) ||
                route.code.contains(query, ignoreCase = true) ||
                route.stops.any { it.contains(query, ignoreCase = true) }
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        bottomBar = {
            LalampahBottomBar(
                currentTab = BottomTab.RUTE,
                onTabSelected = onTabSelected,
                onQrisClick = { onTabSelected(BottomTab.QRIS) }
            )
        },
        containerColor = Color(0xFFEFF5FC)
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val totalHeight = maxHeight
            val animatedHeight by animateDpAsState(
                targetValue = when (sheetState) {
                    SheetCollapseState.COLLAPSED -> 74.dp
                    SheetCollapseState.HALF -> (totalHeight * 0.52f).coerceAtLeast(340.dp)
                    SheetCollapseState.EXPANDED -> totalHeight - 16.dp
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "sheetHeight"
            )

            // Layer 1: Background Full-Screen Real OpenStreetMap (Tanpa search bar atas ganda)
            InteractiveTransitMap(
                modifier = Modifier.fillMaxSize(),
                isDetailView = false,
                showLegend = true,
                showTrafficPill = true,
                showControls = true,
                showSearchBar = false, // Search bar atas dinonaktifkan sesuai permintaan pengguna
                onNavigateToDetail = onNavigateToDetail,
                controlsBottomPadding = animatedHeight + 12.dp,
                targetFlyTo = targetPlaceToFly
            )

            // Layer 2: Floating User Profile Header (Visible when sheet is not expanded)
            AnimatedVisibility(
                visible = sheetState != SheetCollapseState.EXPANDED,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.95f))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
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
                                .clip(CircleShape)
                                .background(Color(0xFF0284C7))
                                .border(1.5.dp, Color(0xFF38BDF8), CircleShape),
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

                        Column {
                            Text(
                                text = greeting,
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = userProfile.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }

                    Box(modifier = Modifier.size(38.dp)) {
                        Surface(
                            onClick = onNavigateToNotification,
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Notifikasi",
                                    tint = Color(0xFF1E293B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Red Numeric Badge on top-right rim
                        if (unreadNotificationsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .border(1.5.dp, Color.White, CircleShape)
                                    .padding(horizontal = 3.5.dp, vertical = 0.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadNotificationsCount > 9) "9+" else "$unreadNotificationsCount",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Layer 3: Collapsible Bottom Sheet Card (Overlays the Map)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(animatedHeight)
                    .align(Alignment.BottomCenter)
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                        spotColor = Color(0x33000000)
                    )
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(Color.White)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                    // Drag Handle & Header (Swipe down to collapse, Swipe up to expand)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures { _, dragAmount ->
                                    if (dragAmount > 12) {
                                        // Geser ke bawah -> Collapse
                                        sheetState = when (sheetState) {
                                            SheetCollapseState.EXPANDED -> SheetCollapseState.HALF
                                            SheetCollapseState.HALF -> SheetCollapseState.COLLAPSED
                                            SheetCollapseState.COLLAPSED -> SheetCollapseState.COLLAPSED
                                        }
                                    } else if (dragAmount < -12) {
                                        // Geser ke atas -> Expand
                                        sheetState = when (sheetState) {
                                            SheetCollapseState.COLLAPSED -> SheetCollapseState.HALF
                                            SheetCollapseState.HALF -> SheetCollapseState.EXPANDED
                                            SheetCollapseState.EXPANDED -> SheetCollapseState.EXPANDED
                                        }
                                    }
                                }
                            }
                            .clickable {
                                sheetState = when (sheetState) {
                                    SheetCollapseState.COLLAPSED -> SheetCollapseState.HALF
                                    SheetCollapseState.HALF -> SheetCollapseState.COLLAPSED
                                    SheetCollapseState.EXPANDED -> SheetCollapseState.HALF
                                }
                            }
                            .padding(top = 10.dp, bottom = 8.dp, start = 16.dp, end = 16.dp)
                    ) {
                        if (sheetState == SheetCollapseState.COLLAPSED) {
                            // Tampilan Ringkas Saat Collapsed (Peek Bar)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE0F2FE)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsBus,
                                            contentDescription = null,
                                            tint = Color(0xFF0284C7),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Daftar Rute Transit Bandung",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                        Text(
                                            text = "Ketuk atau geser ke atas untuk mencari & melihat rute",
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF1F5F9)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Buka Rute",
                                        tint = Color(0xFF334155),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            // Handle Bar dengan Tombol Collapse ke Bawah
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(modifier = Modifier.width(32.dp))

                                // Centered Rounded Pill Drag Handle
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 4.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFCBD5E1))
                                )

                                // Collapse Down Button (Icon Panah Bawah)
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF1F5F9))
                                        .clickable {
                                            sheetState = SheetCollapseState.COLLAPSED
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Tutup ke Bawah",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Isi Daftar Rute (Hanya aktif jika tidak collapsed)
                    if (sheetState != SheetCollapseState.COLLAPSED) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 36.dp)
                        ) {
                            // Satu-Satunya Search Bar Utama (Mencari Rute, Halte, Stasiun, Tempat Tujuan)
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp)
                                        .shadow(3.dp, RoundedCornerShape(16.dp))
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFFF1F5F9))
                                        .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Cari",
                                            tint = Color(0xFF0284C7),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            modifier = Modifier.weight(1f),
                                            decorationBox = { innerTextField ->
                                                if (searchQuery.isEmpty()) {
                                                    Text(
                                                        text = "Cari rute, halte, stasiun, atau tempat tujuan...",
                                                        fontSize = 13.5.sp,
                                                        color = Color(0xFF94A3B8)
                                                    )
                                                }
                                                innerTextField()
                                            }
                                        )
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { searchQuery = "" },
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Hapus",
                                                    tint = Color(0xFF64748B),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // JIKA PENGGUNA MENCARI TEMPAT: Tampilkan Rekomendasi Tempat & Rute yang Melayaninya
                            if (matchedPlaces.isNotEmpty()) {
                                item {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Place,
                                            contentDescription = null,
                                            tint = Color(0xFFE11D48),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Tempat Tujuan & Pilihan Rute",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                    }
                                }

                                items(matchedPlaces) { place ->
                                    PlaceRouteRecommendationCard(
                                        place = place,
                                        onFlyToMap = {
                                            targetPlaceToFly = place
                                            sheetState = SheetCollapseState.COLLAPSED
                                        },
                                        onSelectRoute = { routeCode ->
                                            onNavigateToDetail(routeCode)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                }

                                item {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 20.dp),
                                        color = Color(0xFFE2E8F0),
                                        thickness = 1.dp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }

                            // Filter Chips (Semua, TMB, Angkot, Bis Damri)
                            item {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(filterOptions) { filter ->
                                        val isSelected = selectedFilter == filter
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(
                                                    if (isSelected) Color(0xFF0C4A9E) else Color(0xFFE0F2FE)
                                                )
                                                .clickable { selectedFilter = filter }
                                                .padding(horizontal = 18.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = filter,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else Color(0xFF0F172A)
                                            )
                                        }
                                    }
                                }
                            }

                            // Promo / CTA Card Carousel: Dikontrol dinamis dari Dashboard Lalampah-Web
                            val displayBanners = if (activeCampaignsList.isNotEmpty()) activeCampaignsList else listOfNotNull(activeCampaign)
                            if (searchQuery.isEmpty() && displayBanners.isNotEmpty()) {
                                val safeIndex = activeBannerIndex.coerceIn(0, (displayBanners.size - 1).coerceAtLeast(0))
                                val campaign = displayBanners[safeIndex]
                                if (campaign.isActive) {
                                    val badgeText = campaign.badgeText.ifBlank { "AYO NAIK BUS" }
                                    val tagText = campaign.tag ?: "mjt"
                                    val titleText = campaign.title.ifBlank { "Naik TMB Yuk!" }
                                    val descText = campaign.description.ifBlank { "Cek jadwal koridor tujuan sekarang" }
                                    val targetRoute = campaign.targetRouteCode ?: "TMB-01"

                                    val bgStart = try {
                                        if (!campaign.bgColorStart.isNullOrBlank()) Color(android.graphics.Color.parseColor(campaign.bgColorStart.trim())) else Color(0xFF0A3B80)
                                    } catch (_: Exception) { Color(0xFF0A3B80) }

                                    val bgEnd = try {
                                        if (!campaign.bgColorEnd.isNullOrBlank()) Color(android.graphics.Color.parseColor(campaign.bgColorEnd.trim())) else Color(0xFF1E60B5)
                                    } catch (_: Exception) { Color(0xFF1E60B5) }

                                    item {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                                                    .shadow(6.dp, RoundedCornerShape(20.dp))
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            colors = listOf(bgStart, bgEnd)
                                                        )
                                                    )
                                                    .clickable {
                                                        if (targetRoute.isNotBlank()) {
                                                            onNavigateToDetail(targetRoute)
                                                        }
                                                    }
                                                    .padding(18.dp)
                                            ) {
                                                Canvas(
                                                    modifier = Modifier
                                                        .size(100.dp)
                                                        .align(Alignment.CenterEnd)
                                                ) {
                                                    val w = size.width
                                                    val h = size.height
                                                    val p = Path().apply {
                                                        moveTo(w * 0.4f, 0f)
                                                        lineTo(w, h * 0.3f)
                                                        lineTo(w, h)
                                                        lineTo(0f, h)
                                                        close()
                                                    }
                                                    drawPath(p, Color.White.copy(alpha = 0.08f))
                                                }

                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.fillMaxWidth(0.72f)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color(0xFFFBBF24))
                                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                        ) {
                                                            Text(
                                                                text = badgeText,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = Color(0xFF0F172A)
                                                            )
                                                        }

                                                        if (tagText.isNotBlank()) {
                                                            Text(
                                                                text = tagText,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFFE2E8F0)
                                                            )
                                                        }
                                                    }

                                                    Text(
                                                        text = titleText,
                                                        fontSize = 18.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )

                                                    Text(
                                                        text = descText,
                                                        fontSize = 11.sp,
                                                        color = Color(0xFFDBEAFE)
                                                    )
                                                }
                                            }

                                            // Indikator Dots Carousel jika ada lebih dari 1 banner aktif
                                            if (displayBanners.size > 1) {
                                                Row(
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(bottom = 6.dp)
                                                ) {
                                                    displayBanners.forEachIndexed { idx, _ ->
                                                        Box(
                                                            modifier = Modifier
                                                                .padding(horizontal = 4.dp)
                                                                .size(if (idx == safeIndex) 8.dp else 6.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (idx == safeIndex) Color(0xFF1E60B5) else Color(0xFFCBD5E1)
                                                                )
                                                                .clickable { activeBannerIndex = idx }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Section "Daftar Koridor Rute" Header
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Square,
                                        contentDescription = null,
                                        tint = Color(0xFF1EA75A),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (searchQuery.isNotEmpty()) "Hasil Pencarian Koridor" else "Rute Terdekat",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }

                            if (filteredRoutes.isEmpty() && matchedPlaces.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Tidak ada rute atau tempat yang cocok",
                                            fontSize = 13.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                }
                            }

                            // Dynamic Transit Route Cards
                            items(filteredRoutes) { route ->
                                RouteListItemCard(
                                    route = route,
                                    onClick = { onNavigateToDetail(route.code) }
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }

                // Soft Bottom Fade Scrim (Cards fade smoothly into sheet bottom instead of harsh cutoff)
                if (sheetState != SheetCollapseState.COLLAPSED) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0f),
                                        Color.White.copy(alpha = 0.85f),
                                        Color.White
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

    if (showQrisDialog) {
        QRISDialog(onDismiss = { showQrisDialog = false })
    }
}

/**
 * Kartu Rekomendasi Tempat & Rute Transit yang Melayaninya
 */
@Composable
private fun PlaceRouteRecommendationCard(
    place: MapPlace,
    onFlyToMap: () -> Unit,
    onSelectRoute: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
        border = BorderStroke(1.2.dp, Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Place Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEFF6FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                place.type.contains("Kereta") -> Icons.Default.DirectionsTransit
                                place.type.contains("Terminal") -> Icons.Default.DirectionsBus
                                else -> Icons.Default.LocationOn
                            },
                            contentDescription = null,
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = place.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "${place.type} • ${place.address}",
                            fontSize = 11.5.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                // Button: Tampilkan di Peta
                OutlinedButton(
                    onClick = onFlyToMap,
                    modifier = Modifier.height(34.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFF0284C7))
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        tint = Color(0xFF0284C7),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Peta", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0284C7))
                }
            }

            HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.8.dp)

            // Routes that can be used to reach this place
            Text(
                text = "Rute yang bisa digunakan ke sini (${place.routes.size} Pilihan):",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                place.routes.forEach { routeCode ->
                    val route = TransitDummyData.findRoute(routeCode)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .clickable { onSelectRoute(route.code) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val displayCode = route.code.trim()
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 64.dp)
                                    .heightIn(min = 34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(route.colorHex))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayCode,
                                    fontSize = if (displayCode.length > 6) 10.sp else 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    letterSpacing = (-0.3).sp
                                )
                            }

                            Column {
                                Text(
                                    text = route.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "${route.type.displayName} • ${route.fare} • ${route.operationalHours}",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Pilih Rute",
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteListItemCard(
    route: TransitRoute,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .shadow(3.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val displayCode = route.code.trim()
                    Box(
                        modifier = Modifier
                            .widthIn(min = 72.dp)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(route.colorHex))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayCode,
                            fontSize = if (displayCode.length > 6) 11.sp else 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            letterSpacing = (-0.3).sp
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = route.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "${route.type.displayName} • ${route.fare}",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Icon(
                    imageVector = when (route.type) {
                        TransitType.ANGKOT -> Icons.Default.AirportShuttle
                        else -> Icons.Default.DirectionsBus
                    },
                    contentDescription = null,
                    tint = Color(0xFF0C4A9E),
                    modifier = Modifier.size(24.dp)
                )
            }

            // Live Bus Status Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFEFF6FF))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF3B82F6))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    Text(
                        text = "${route.currentHalte} (${route.liveBusPlate}) • Tiba ${route.nextBusEtaMinutes} mnt",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF334155),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Info Halte Utama & Armada Aktif
            if (route.fleetSchedules.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Halte Utama: ${route.mainTerminal} (Istirahat 20 mnt)",
                        fontSize = 10.5.sp,
                        color = Color(0xFFB45309),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${route.fleetSchedules.size} Kode Bis Aktif",
                        fontSize = 10.5.sp,
                        color = Color(0xFF0284C7),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BasicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit
) {
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(
            fontSize = 14.sp,
            color = Color(0xFF0F172A),
            fontWeight = FontWeight.Medium
        ),
        decorationBox = decorationBox
    )
}
