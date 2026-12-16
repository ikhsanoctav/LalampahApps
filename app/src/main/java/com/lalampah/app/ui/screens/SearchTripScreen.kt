package com.lalampah.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.lalampah.app.ui.components.LalampahCustomModal
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.R
import com.lalampah.app.ui.components.BottomTab
import com.lalampah.app.ui.components.LalampahBottomBar
import com.lalampah.app.ui.components.LalampahLogo
import com.lalampah.app.ui.components.QRISDialog

enum class TripMode {
    TRANSUM, KERETA, ANGKOT
}

data class TripRecommendation(
    val id: String,
    val durationMin: Int,
    val arrivalTime: String,
    val fare: String,
    val tag: String?,
    val isLive: Boolean,
    val legs: List<TripLeg>
)

data class TripLeg(
    val code: String,
    val icon: ImageVector,
    val isWalk: Boolean = false
)

@Composable
fun SearchTripScreen(
    onNavigateToDetail: (String) -> Unit,
    onTabSelected: (BottomTab) -> Unit,
    onBack: () -> Unit = {}
) {
    var originText by remember { mutableStateOf("Lokasi Saat Ini") }
    var destinationText by remember { mutableStateOf("Terminal Cicaheum") }
    var selectedMode by remember { mutableStateOf(TripMode.TRANSUM) }
    var isSwapped by remember { mutableStateOf(false) }
    var showQrisDialog by remember { mutableStateOf(false) }
    var selectingLocationFor by remember { mutableStateOf<String?>(null) } // "FROM" or "TO"

    val popularLocations = listOf(
        "Lokasi Saat Ini",
        "Terminal Leuwipanjang",
        "Terminal Cicaheum",
        "Halte Alun-Alun Bandung",
        "Stasiun Hall Bandung",
        "Halte Simpang Dago",
        "Gedung Sate / Gasibu",
        "Terminal Ledeng",
        "Cimahi Mall"
    )

    val swapRotation by animateFloatAsState(
        targetValue = if (isSwapped) 180f else 0f,
        label = "swapAnim"
    )

    val recommendations = remember(selectedMode, originText, destinationText) {
        when (selectedMode) {
            TripMode.TRANSUM -> listOf(
                TripRecommendation(
                    id = "TMB-01",
                    durationMin = 28,
                    arrivalTime = "15:20 WIB",
                    fare = "Rp 4.000",
                    tag = "TERCEPAT",
                    isLive = true,
                    legs = listOf(
                        TripLeg("TMB-01", Icons.Default.DirectionsBus),
                        TripLeg("200m", Icons.AutoMirrored.Filled.DirectionsWalk, isWalk = true)
                    )
                ),
                TripRecommendation(
                    id = "TMP-04D",
                    durationMin = 36,
                    arrivalTime = "15:30 WIB",
                    fare = "Rp 4.900",
                    tag = "NYAMAN",
                    isLive = true,
                    legs = listOf(
                        TripLeg("TMP-04D", Icons.Default.DirectionsBus),
                        TripLeg("TMB-02", Icons.Default.DirectionsBus)
                    )
                ),
                TripRecommendation(
                    id = "TMB-02",
                    durationMin = 40,
                    arrivalTime = "15:35 WIB",
                    fare = "Rp 4.000",
                    tag = "HEMAT",
                    isLive = false,
                    legs = listOf(
                        TripLeg("TMB-02", Icons.Default.DirectionsBus)
                    )
                )
            )
            TripMode.KERETA -> listOf(
                TripRecommendation(
                    id = "TMB-01",
                    durationMin = 22,
                    arrivalTime = "15:15 WIB",
                    fare = "Rp 5.000",
                    tag = "BEBAS MACET",
                    isLive = true,
                    legs = listOf(
                        TripLeg("KRD Lokal", Icons.Default.DirectionsSubway),
                        TripLeg("300m", Icons.AutoMirrored.Filled.DirectionsWalk, isWalk = true)
                    )
                ),
                TripRecommendation(
                    id = "TMP-02D",
                    durationMin = 30,
                    arrivalTime = "15:25 WIB",
                    fare = "Rp 0 (Gratis)",
                    tag = "INTEGRASI",
                    isLive = false,
                    legs = listOf(
                        TripLeg("Feeder KCIC", Icons.Default.DirectionsBus),
                        TripLeg("KRD", Icons.Default.DirectionsSubway)
                    )
                )
            )
            TripMode.ANGKOT -> listOf(
                TripRecommendation(
                    id = "AK-08",
                    durationMin = 32,
                    arrivalTime = "15:28 WIB",
                    fare = "Rp 5.000",
                    tag = "FLEKSIBEL",
                    isLive = true,
                    legs = listOf(
                        TripLeg("AK-08", Icons.Default.AirportShuttle),
                        TripLeg("AK-05", Icons.Default.AirportShuttle)
                    )
                ),
                TripRecommendation(
                    id = "AK-08",
                    durationMin = 38,
                    arrivalTime = "15:35 WIB",
                    fare = "Rp 4.000",
                    tag = "HEMAT",
                    isLive = false,
                    legs = listOf(
                        TripLeg("AK-08", Icons.Default.AirportShuttle)
                    )
                )
            )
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
        containerColor = Color(0xFFF1F6FC)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Header Top Bar with Back Button & Branding
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .shadow(2.dp, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rencana Perjalanan",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Cari rute transit terbaik Bandung Raya",
                            fontSize = 11.5.sp,
                            color = Color(0xFF64748B)
                        )
                    }

                    LalampahLogo(size = 42.dp)
                }
            }

            // Origin / Destination Selector Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .shadow(4.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Origin / Destination Inputs
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Origin
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectingLocationFor = "FROM" }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Origin",
                                    tint = Color(0xFF0C4A9E),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "FROM (Ketuk untuk ubah)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        text = originText,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }

                            // Destination
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectingLocationFor = "TO" }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Destination",
                                    tint = Color(0xFFE53935),
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "TO (Ketuk untuk ubah)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        text = destinationText,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }
                        }

                        // Swap Button
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEFF6FF))
                                .clickable {
                                    isSwapped = !isSwapped
                                    val temp = originText
                                    originText = destinationText
                                    destinationText = temp
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Tukar Tujuan",
                                tint = Color(0xFF0C4A9E),
                                modifier = Modifier
                                    .size(24.dp)
                                    .rotate(swapRotation)
                            )
                        }
                    }
                }
            }

            // Mode Filter Pills (Transum, Kereta, Angkot)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModeFilterChip(
                        title = "Transum",
                        icon = Icons.Default.DirectionsBus,
                        isSelected = selectedMode == TripMode.TRANSUM,
                        onClick = { selectedMode = TripMode.TRANSUM }
                    )
                    ModeFilterChip(
                        title = "Kereta",
                        icon = Icons.Default.DirectionsSubway,
                        isSelected = selectedMode == TripMode.KERETA,
                        onClick = { selectedMode = TripMode.KERETA }
                    )
                    ModeFilterChip(
                        title = "Angkot",
                        icon = Icons.Default.AirportShuttle,
                        isSelected = selectedMode == TripMode.ANGKOT,
                        onClick = { selectedMode = TripMode.ANGKOT }
                    )
                }
            }

            // Recommendations List
            items(recommendations) { rec ->
                TripRecommendationCard(
                    recommendation = rec,
                    onClick = { onNavigateToDetail(rec.id) }
                )
            }
        }
    }

    if (showQrisDialog) {
        QRISDialog(onDismiss = { showQrisDialog = false })
    }

    if (selectingLocationFor != null) {
        LalampahCustomModal(
            show = selectingLocationFor != null,
            onDismissRequest = { selectingLocationFor = null },
            title = if (selectingLocationFor == "FROM") "Pilih Titik Keberangkatan" else "Pilih Tujuan Perjalanan",
            icon = Icons.Outlined.Place,
            iconColor = Color(0xFF0C4A9E),
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Tutup",
            onConfirm = { selectingLocationFor = null }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(popularLocations) { loc ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (selectingLocationFor == "FROM") originText = loc else destinationText = loc
                                selectingLocationFor = null
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 11.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Place,
                                contentDescription = null,
                                tint = Color(0xFF0C4A9E),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = loc,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1E293B)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeFilterChip(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .shadow(if (isSelected) 3.dp else 1.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) Color(0xFF0C4A9E) else Color.White)
            .border(
                1.dp,
                if (isSelected) Color(0xFF0C4A9E) else Color(0xFFE2E8F0),
                RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) Color.White else Color(0xFF334155),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.White else Color(0xFF334155)
            )
        }
    }
}

@Composable
private fun TripRecommendationCard(
    recommendation: TripRecommendation,
    onClick: () -> Unit
) {
    val isFastest = recommendation.tag == "FASTEST" || recommendation.tag == "TERCEPAT"

    val (badgeBg, badgeText) = when (recommendation.tag) {
        "TERCEPAT", "FASTEST" -> Color(0xFF0091FF) to Color.White
        "HEMAT", "CHEAPEST" -> Color(0xFF10B981) to Color.White
        "NYAMAN" -> Color(0xFF6366F1) to Color.White
        "BEBAS MACET" -> Color(0xFFF59E0B) to Color.White
        "INTEGRASI" -> Color(0xFF0284C7) to Color.White
        "FLEKSIBEL" -> Color(0xFF8B5CF6) to Color.White
        else -> Color(0xFF0091FF) to Color.White
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .shadow(3.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(
                width = if (isFastest) 1.5.dp else 1.dp,
                color = if (isFastest) Color(0xFF0091FF) else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
    ) {
        // Pinned Tag badge in top right corner (TERCEPAT / HEMAT / NYAMAN)
        if (recommendation.tag != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(bottomStart = 10.dp, topEnd = 18.dp))
                    .background(badgeBg)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = recommendation.tag,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeText,
                    letterSpacing = 0.5.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Price & Duration Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Duration & Arrival
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${recommendation.durationMin}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0C4A9E)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "min",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0C4A9E),
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Text(
                        text = "Tiba pada ${recommendation.arrivalTime}",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }

                // Fare & Live dot (positioned below tag badge with proper top spacing to eliminate overlap)
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(top = if (recommendation.tag != null) 18.dp else 0.dp)
                ) {
                    Text(
                        text = recommendation.fare,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    if (recommendation.isLive) {
                        Spacer(modifier = Modifier.height(3.dp))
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
                                text = "Live",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1EA75A)
                            )
                        }
                    }
                }
            }

            // Transit Legs Pill Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                recommendation.legs.forEachIndexed { index, leg ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (leg.isWalk) Color(0xFFF1F5F9) else Color(0xFFEFF6FF)
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = leg.icon,
                                contentDescription = null,
                                tint = if (leg.isWalk) Color(0xFF64748B) else Color(0xFF0C4A9E),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = leg.code,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (leg.isWalk) Color(0xFF64748B) else Color(0xFF0C4A9E),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (index < recommendation.legs.size - 1) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
