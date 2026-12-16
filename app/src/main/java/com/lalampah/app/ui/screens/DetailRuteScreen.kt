package com.lalampah.app.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.data.model.BusFleetSchedule
import com.lalampah.app.data.model.BusOperationalStatus
import com.lalampah.app.data.model.StopRealtimeEta
import com.lalampah.app.data.model.TransitDummyData
import com.lalampah.app.data.model.TransitRoute
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.ui.components.InteractiveTransitMap
import com.lalampah.app.ui.components.QRISDialog

data class TimelineHalteDetail(
    val name: String,
    val isTerminalOrigin: Boolean = false,
    val isTerminalDestination: Boolean = false,
    val isLive: Boolean = false,
    val liveBusCode: String = "",
    val livePlate: String = "",
    val arrivalTime: String = "",
    val departureTime: String = "",
    val restMinutes: Int = 0,
    val etaSubtitle: String = "",
    val trafficCondition: String = "Lancar"
)

@Composable
fun DetailRuteScreen(
    routeCode: String = "K1",
    onBack: () -> Unit,
    onNavigateToRoute: (String) -> Unit = {},
    onNavigateToQris: () -> Unit = {}
) {
    val context = LocalContext.current
    var showQrisDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(1) } // Default to Daftar Halte as in screenshot, or click Jadwal
    var selectedBusCodeFilter by remember { mutableStateOf("Semua") }
    var selectedDirectionForward by remember { mutableStateOf(true) } // Forward or Reverse

    val userProfile by UserProfileRepository.userProfile.collectAsState()
    val allRoutes by TransitDummyData.routesFlow.collectAsState()

    var activeRouteCode by remember(routeCode) { mutableStateOf(routeCode) }

    val currentRoute = remember(allRoutes, activeRouteCode) {
        allRoutes.find {
            it.code.equals(activeRouteCode, ignoreCase = true) ||
            it.id.equals(activeRouteCode, ignoreCase = true) ||
            (activeRouteCode.equals("K1", ignoreCase = true) && it.code.startsWith("TMB-01")) ||
            (activeRouteCode.equals("K2", ignoreCase = true) && it.code.startsWith("TMB-02")) ||
            (activeRouteCode.equals("K3", ignoreCase = true) && it.code.startsWith("TMP-04D")) ||
            (activeRouteCode.contains("Angkot", ignoreCase = true) && it.code.startsWith("AK")) ||
            (activeRouteCode.contains("KRD", ignoreCase = true) && it.code.startsWith("TMB")) ||
            it.name.contains(activeRouteCode, ignoreCase = true)
        } ?: allRoutes.first()
    }

    val isFavorite = remember(userProfile.savedFavorites, currentRoute.code) {
        userProfile.savedFavorites.any { it.equals(currentRoute.code, ignoreCase = true) }
    }

    val activeStops = remember(currentRoute, selectedDirectionForward) {
        if (selectedDirectionForward) currentRoute.stops else currentRoute.stops.reversed()
    }

    val activeOriginTerminal = remember(currentRoute, selectedDirectionForward) {
        if (selectedDirectionForward) currentRoute.mainTerminal else currentRoute.returnTerminal
    }

    val activeDestTerminal = remember(currentRoute, selectedDirectionForward) {
        if (selectedDirectionForward) currentRoute.returnTerminal else currentRoute.mainTerminal
    }

    // Jadwal Armada Dinamis berdasarkan waktu saat ini (Real-time Clock)
    val dynamicFleetSchedules = remember(currentRoute, selectedDirectionForward, activeOriginTerminal, activeDestTerminal, activeStops) {
        TransitDummyData.createDynamicFleetSchedules(
            baseCode = currentRoute.code,
            originTerminal = activeOriginTerminal,
            destinationTerminal = activeDestTerminal,
            stops = activeStops
        )
    }

    val activeRunningFleet = remember(dynamicFleetSchedules) {
        dynamicFleetSchedules.firstOrNull { it.status == BusOperationalStatus.IN_TRANSIT }
            ?: dynamicFleetSchedules.firstOrNull()
    }

    val selectedFleet = remember(dynamicFleetSchedules, selectedBusCodeFilter, activeRunningFleet) {
        if (selectedBusCodeFilter == "Semua") {
            activeRunningFleet
        } else {
            dynamicFleetSchedules.firstOrNull { it.busCode == selectedBusCodeFilter } ?: activeRunningFleet
        }
    }

    // Tentukan halte mana yang LIVE sesuai bis yang menyalakan pelacak / berjalan
    val liveStopIndex = remember(selectedFleet) {
        when (selectedFleet?.status) {
            BusOperationalStatus.IN_TRANSIT -> 1 // Bis yang menyalakan pelacak aktif di halte rute (misal Halte A. Yani)
            BusOperationalStatus.RESTING_MAIN_STOP -> 0 // Sedang istirahat di halte utama / terminal
            BusOperationalStatus.DEPARTING_SOON -> 0 // Siap berangkat di terminal
            BusOperationalStatus.STANDBY_TERMINAL -> 0
            null -> 1
        }
    }

    val halteTimelineList = remember(activeStops, currentRoute, selectedFleet, liveStopIndex) {
        val fleet = selectedFleet
        val busCode = fleet?.busCode ?: currentRoute.code

        fun formatDynamicClock(offsetMinutes: Int): String {
            val cal = java.util.Calendar.getInstance()
            cal.add(java.util.Calendar.MINUTE, offsetMinutes)
            return String.format(
                java.util.Locale.getDefault(),
                "%02d:%02d WIB",
                cal.get(java.util.Calendar.HOUR_OF_DAY),
                cal.get(java.util.Calendar.MINUTE)
            )
        }

        activeStops.mapIndexed { index, stopName ->
            val isStart = index == 0
            val isEnd = index == activeStops.lastIndex
            val isLive = index == liveStopIndex

            val intermediateEta = fleet?.intermediateStops?.find { it.stopName.equals(stopName, ignoreCase = true) }
            val trafficCondition = intermediateEta?.trafficCondition
                ?: if (index % 3 == 1) "Padat Merayap" else if (index % 3 == 2) "Ramai Lancar" else "Lancar"

            val arrivalTime = when {
                isStart -> fleet?.terminalArrivalTime ?: formatDynamicClock(-20)
                isEnd -> fleet?.etaDestinationTime ?: formatDynamicClock(35)
                intermediateEta != null -> intermediateEta.etaTime
                else -> formatDynamicClock((index - liveStopIndex) * 8)
            }

            val departureTime = if (isStart) (fleet?.terminalDepartureTime ?: formatDynamicClock(0)) else ""

            val etaSubtitle = when {
                isLive && fleet?.status == BusOperationalStatus.IN_TRANSIT ->
                    "Bis berada di sini ($busCode • Menyalakan Pelacak / Berjalan)"
                isLive && fleet?.status == BusOperationalStatus.RESTING_MAIN_STOP ->
                    "Bis di halte ini ($busCode • Istirahat 20 mnt di terminal)"
                isLive && fleet?.status == BusOperationalStatus.DEPARTING_SOON ->
                    "Bis di halte ini ($busCode • Siap Berangkat)"
                isStart ->
                    "Kedatangan: $arrivalTime • Istirahat 20 mnt • Berangkat: $departureTime"
                index < liveStopIndex -> {
                    val minutesAgo = (liveStopIndex - index) * 6
                    "Telah dilewati • Pukul ${formatDynamicClock(-minutesAgo)}"
                }
                index > liveStopIndex && !isEnd -> {
                    val minutesAhead = (index - liveStopIndex) * 8 - 1
                    val formattedEta = intermediateEta?.etaTime ?: formatDynamicClock(minutesAhead)
                    "Estimasi: $formattedEta ($minutesAhead menit lagi • ${trafficCondition.lowercase(java.util.Locale.getDefault()).replaceFirstChar { it.uppercase() }})"
                }
                isEnd ->
                    "Estimasi tiba: $arrivalTime • Istirahat 20 mnt sebelum rute kembali"
                else -> "Estimasi: ${(index * currentRoute.intervalMinutes) / 2 + 5} menit lagi"
            }

            TimelineHalteDetail(
                name = stopName,
                isTerminalOrigin = isStart,
                isTerminalDestination = isEnd,
                isLive = isLive,
                liveBusCode = if (isLive) busCode else "",
                livePlate = if (isLive) currentRoute.liveBusPlate else "",
                arrivalTime = arrivalTime,
                departureTime = departureTime,
                restMinutes = if (isStart) (fleet?.restDurationMinutes ?: 20) else 0,
                etaSubtitle = etaSubtitle,
                trafficCondition = trafficCondition
            )
        }
    }

    val filteredFleetSchedules = remember(selectedBusCodeFilter, dynamicFleetSchedules) {
        if (selectedBusCodeFilter == "Semua") {
            dynamicFleetSchedules
        } else {
            dynamicFleetSchedules.filter { it.busCode == selectedBusCodeFilter }
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color(currentRoute.colorHex),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Detail Rute & Jadwal",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        UserProfileRepository.toggleFavoriteRoute(currentRoute.code, context)
                        Toast.makeText(
                            context,
                            if (isFavorite) "Dihapus dari Favorit" else "Ditambahkan ke Favorit (${currentRoute.code})",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Favorit",
                        tint = if (isFavorite) Color(0xFFF59E0B) else Color(0xFF94A3B8),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        containerColor = Color(0xFFEFF5FC)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Interactive Map View
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) {
                    InteractiveTransitMap(
                        modifier = Modifier.fillMaxSize(),
                        isDetailView = true,
                        selectedRouteCode = currentRoute.code,
                        showLegend = false,
                        showTrafficPill = false,
                        showControls = true,
                        onNavigateToDetail = { newCode ->
                            activeRouteCode = newCode
                            onNavigateToRoute(newCode)
                        }
                    )
                }
            }

            // Route Overview Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .shadow(4.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Title row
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
                                val displayCode = currentRoute.code.trim()
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 72.dp)
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(currentRoute.colorHex))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayCode,
                                        fontSize = if (displayCode.length > 6) 11.5.sp else if (displayCode.length > 4) 13.5.sp else 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        letterSpacing = (-0.3).sp
                                    )
                                }

                                Column {
                                    Text(
                                        text = currentRoute.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF1EA75A))
                                        )
                                        Text(
                                            text = "${currentRoute.type.displayName} • ${currentRoute.fare}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF1EA75A)
                                        )
                                    }
                                }
                            }

                            // Share icon
                            IconButton(
                                onClick = {
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Cek rute ${currentRoute.code} (${currentRoute.name}) di aplikasi Lalampah! Tarif: ${currentRoute.fare}"
                                        )
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Bagikan Rute"))
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Bagikan",
                                    tint = Color(currentRoute.colorHex),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Info Stats Row: Frekuensi & Operasional
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "FREKUENSI",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8),
                                    letterSpacing = 0.5.sp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = Color(currentRoute.colorHex),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${currentRoute.intervalMinutes} Menit",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "OPERASIONAL",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8),
                                    letterSpacing = 0.5.sp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null,
                                        tint = Color(currentRoute.colorHex),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = currentRoute.operationalHours,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // DIRECTION SELECTOR (Jurusan Cicaheum -> Leuwipanjang / Sebaliknya)
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "JURUSAN PERJALANAN",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = "$activeOriginTerminal ➔ $activeDestTerminal",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(currentRoute.colorHex)
                            )
                        }

                        IconButton(
                            onClick = { selectedDirectionForward = !selectedDirectionForward },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEFF6FF))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapVert,
                                contentDescription = "Tukar Arah",
                                tint = Color(currentRoute.colorHex),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // TAB SWITCHER: Jadwal Armada vs Daftar Halte
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isTabJadwal = selectedTab == 0
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isTabJadwal) Color(currentRoute.colorHex) else Color.White,
                        border = BorderStroke(1.dp, if (isTabJadwal) Color(currentRoute.colorHex) else Color(0xFFCBD5E1)),
                        shadowElevation = if (isTabJadwal) 3.dp else 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedTab = 0 }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (isTabJadwal) Color.White else Color(0xFF64748B),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Jadwal Armada (${dynamicFleetSchedules.size} Bis)",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTabJadwal) Color.White else Color(0xFF0F172A)
                            )
                        }
                    }

                    val isTabHalte = selectedTab == 1
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isTabHalte) Color(currentRoute.colorHex) else Color.White,
                        border = BorderStroke(1.dp, if (isTabHalte) Color(currentRoute.colorHex) else Color(0xFFCBD5E1)),
                        shadowElevation = if (isTabHalte) 3.dp else 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedTab = 1 }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Place,
                                contentDescription = null,
                                tint = if (isTabHalte) Color.White else Color(0xFF64748B),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Daftar Halte (${activeStops.size})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTabHalte) Color.White else Color(0xFF0F172A)
                            )
                        }
                    }
                }
            }

            // KONTEN TAB 0: JADWAL ARMADA PER KODE BIS (+ ISTIRAHAT 20 MENIT DI HALTE BESAR / TERMINAL ASAL)
            if (selectedTab == 0) {
                // Info Banner Edukasi Halte Besar & 20 Menit Istirahat
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF59E0B)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Halte Besar / Terminal Asal: $activeOriginTerminal",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E)
                                )
                                Text(
                                    text = "Estimasi keberangkatan bis dari terminal asal dihitung 20 menit semenjak waktu kedatangan di halte/terminal tersebut. Estimasi kedatangan ke halte berikutnya menyesuaikan kondisi lalu lintas lapangan (real-time).",
                                    fontSize = 11.sp,
                                    color = Color(0xFFB45309),
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                // Filter by Kode Bis (Hanya kode bis yang muncul)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "KODE BIS ARMADA (${dynamicFleetSchedules.size} BIS TERDAFTAR)",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.5.sp
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedBusCodeFilter == "Semua",
                                    onClick = { selectedBusCodeFilter = "Semua" },
                                    label = { Text("Semua Bis") }
                                )
                            }
                            items(dynamicFleetSchedules) { fleet ->
                                FilterChip(
                                    selected = selectedBusCodeFilter == fleet.busCode,
                                    onClick = { selectedBusCodeFilter = fleet.busCode },
                                    label = {
                                        Text(
                                            text = fleet.busCode, // HANYA KODE BIS
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Kartu Jadwal Per-Bis
                items(filteredFleetSchedules) { schedule ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        BusFleetScheduleCard(
                            schedule = schedule,
                            originTerminalName = activeOriginTerminal,
                            destinationTerminalName = activeDestTerminal,
                            accentColor = Color(currentRoute.colorHex)
                        )
                    }
                }
            } else {
                // KONTEN TAB 1: DAFTAR HALTE (Menampilkan info istirahat 20 menit di Halte Besar/Terminal)
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .shadow(3.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Daftar Pemberhentian",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "${activeStops.size} Halte",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            // Info Bis yang Menyalakan Pelacak (Live Tracking)
                            if (dynamicFleetSchedules.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFF0FDF4))
                                        .border(1.dp, Color(0xFFBBF7D0), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF16A34A))
                                    )
                                    Text(
                                        text = "Pelacak Aktif: ${activeRunningFleet?.busCode ?: "TMB-01B"} (Sedang Berjalan di Rute)",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF166534)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Timeline Items
                            halteTimelineList.forEachIndexed { index, halte ->
                                DetailedTimelineRowItem(
                                    halte = halte,
                                    isLast = index == halteTimelineList.size - 1
                                )
                            }
                        }
                    }
                }
            }

            // Guide / Promo Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(120.dp)
                        .shadow(4.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF0C4A9E),
                                    Color(0xFF0284C7)
                                )
                            )
                        )
                        .clickable { onNavigateToQris() }
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFFACC15))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "BAYAR NON-TUNAI",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                        }

                        Column {
                            Text(
                                text = "Bayar Cepat Pakai QRIS Lalampah",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Tap untuk membuka pemindai tiket digital",
                                fontSize = 11.5.sp,
                                color = Color(0xFFDBEAFE)
                            )
                        }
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
 * Kartu Jadwal per-Bis: Menampilkan KODE BIS saja, Estimasi Tiba di Terminal Asal,
 * Istirahat 20 Menit, Estimasi Berangkat, dan Estimasi Real-Time tiap Halte Lapangan.
 */
@Composable
private fun BusFleetScheduleCard(
    schedule: BusFleetSchedule,
    originTerminalName: String,
    destinationTerminalName: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: HANYA KODE BIS + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Chip KODE BIS
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DirectionsBus,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = schedule.busCode, // HANYA KODE BIS
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                // Status Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(schedule.status.badgeColorHex).copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = schedule.status.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(schedule.status.badgeColorHex)
                    )
                }
            }

            // Realtime Passenger Capacity Indicator
            val maxCap = if (schedule.maxCapacity > 0) schedule.maxCapacity else 1
            val occupancyRatio = (schedule.passengerCount.toFloat() / maxCap).coerceIn(0f, 1f)
            val (capacityLabel, capacityBg, capacityColor) = when {
                schedule.passengerCount >= schedule.maxCapacity && schedule.maxCapacity > 0 -> Triple("Penuh", Color(0xFFFEE2E2), Color(0xFFDC2626))
                occupancyRatio >= 0.8f -> Triple("Hampir Penuh", Color(0xFFFEF3C7), Color(0xFFD97706))
                else -> Triple("Tersedia", Color(0xFFDCFCE7), Color(0xFF15803D))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AirlineSeatReclineNormal,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Kapasitas: ${schedule.passengerCount}/${schedule.maxCapacity} Penumpang",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF334155)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(capacityBg)
                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                ) {
                    Text(
                        text = capacityLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = capacityColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ALUR JADWAL
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 1. Terminal / Halte Besar Asal (dengan Waktu Kedatangan, Istirahat 20 Menit, dan Estimasi Berangkat)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD97706))
                                )
                                Text(
                                    text = "HALTE BESAR / TERMINAL ASAL",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E),
                                    letterSpacing = 0.5.sp
                                )
                            }

                            // Istirahat 20 Menit Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF59E0B))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Istirahat ${schedule.restDurationMinutes} Menit",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }

                        Text(
                            text = originTerminalName,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )

                        // Waktu Tiba vs Waktu Berangkat di Terminal
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Kedatangan Bis",
                                    fontSize = 9.5.sp,
                                    color = Color(0xFF78350F)
                                )
                                Text(
                                    text = schedule.terminalArrivalTime,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(16.dp)
                            )

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Estimasi Berangkat (+20 mnt)",
                                    fontSize = 9.5.sp,
                                    color = Color(0xFF78350F)
                                )
                                Text(
                                    text = schedule.terminalDepartureTime,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF16A34A)
                                )
                            }
                        }
                    }
                }

                // 2. Estimasi Kedatangan di Halte-Halte Lapangan (Real-Time)
                if (schedule.intermediateStops.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ESTIMASI KEDATANGAN HALTE (KONDISI REAL-TIME LAPANGAN)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.5.sp
                        )

                        schedule.intermediateStops.forEach { stop ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0284C7))
                                    )
                                    Column {
                                        Text(
                                            text = stop.stopName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF1E293B)
                                        )
                                        Text(
                                            text = "Lalu lintas: ${stop.trafficCondition}",
                                            fontSize = 9.5.sp,
                                            color = if (stop.trafficCondition.contains("Padat")) Color(0xFFDC2626) else Color(0xFF16A34A)
                                        )
                                    }
                                }

                                Text(
                                    text = stop.etaTime,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0284C7)
                                )
                            }
                        }
                    }
                }

                // 3. Terminal Tujuan Akhir
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF16A34A))
                        )
                        Column {
                            Text(
                                text = "Terminal Tujuan Akhir",
                                fontSize = 10.sp,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = destinationTerminalName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Estimasi Kedatangan",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            text = schedule.etaDestinationTime,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF16A34A)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailedTimelineRowItem(
    halte: TimelineHalteDetail,
    isLast: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Timeline Dot & Line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(28.dp)
        ) {
            if (halte.isLive) {
                // Bus active here
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0C4A9E)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsBus,
                        contentDescription = "Bus Di Sini",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else if (halte.isTerminalOrigin) {
                // Halte / Terminal Utama Circle
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0C4A9E)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            } else if (halte.isTerminalDestination) {
                // Terminal Akhir Circle
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF16A34A)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            } else {
                // Hollow grey circle
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .border(3.dp, Color(0xFF94A3B8), CircleShape)
                )
            }

            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(if (halte.isTerminalOrigin) 64.dp else 46.dp)
                        .background(
                            if (halte.isTerminalOrigin || halte.isLive) Color(0xFF0C4A9E) else Color(0xFFCBD5E1)
                        )
                )
            }
        }

        // Halte Info
        Column(modifier = Modifier.padding(bottom = if (isLast) 0.dp else 20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = halte.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )

                if (halte.isTerminalOrigin) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "HALTE UTAMA",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFB45309)
                        )
                    }
                } else if (halte.isLive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFDCFCE7))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1EA75A)
                        )
                    }
                } else if (halte.isTerminalDestination) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFDCFCE7))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "TERMINAL AKHIR",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF15803D)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Subtitle & Time description
            if (halte.isTerminalOrigin) {
                // Highlight waktu istirahat 20 menit dan waktu keberangkatan
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Kedatangan Bis: ${halte.arrivalTime} • Istirahat 20 mnt di terminal",
                        fontSize = 11.5.sp,
                        color = Color(0xFFB45309)
                    )
                    Text(
                        text = "Estimasi Berangkat: ${halte.departureTime} (Armada ${if (halte.liveBusCode.isNotEmpty()) halte.liveBusCode else "Terjadwal"})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF16A34A)
                    )
                }
            } else {
                Text(
                    text = halte.etaSubtitle,
                    fontSize = 12.sp,
                    color = if (halte.isLive) Color(0xFF1EA75A) else Color(0xFF64748B)
                )
            }
        }
    }
}
