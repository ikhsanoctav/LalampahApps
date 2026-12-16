package com.lalampah.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.data.model.TransitDummyData
import com.lalampah.app.data.model.TransitRoute
import com.lalampah.app.data.model.TransitType
import com.lalampah.app.ui.components.LalampahHeaderLogo
import com.lalampah.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTrackingScreen(
    onLogout: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(TransitType.ALL) }
    var selectedRoute by remember { mutableStateOf(TransitDummyData.routes.first()) }

    val filteredRoutes = remember(searchQuery, selectedType) {
        TransitDummyData.routes.filter { route ->
            val matchesType = selectedType == TransitType.ALL || route.type == selectedType
            val matchesSearch = searchQuery.isBlank() ||
                    route.name.contains(searchQuery, ignoreCase = true) ||
                    route.code.contains(searchQuery, ignoreCase = true) ||
                    route.stops.any { it.contains(searchQuery, ignoreCase = true) }
            matchesType && matchesSearch
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LalampahHeaderLogo()

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Reset / Back to Onboarding Button
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF3F4F6))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = "Keluar",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Cari rute, halte, tujuan di Bandung...",
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Hapus",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LalampahBlue,
                        unfocusedBorderColor = Color(0xFFE5E7EB),
                        focusedContainerColor = Color(0xFFF9FAFB),
                        unfocusedContainerColor = Color(0xFFF9FAFB)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(TransitType.values()) { type ->
                        val isSelected = selectedType == type
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedType = type },
                            label = {
                                Text(
                                    text = type.displayName,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LalampahBlue,
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFFF3F4F6),
                                labelColor = TextSecondary
                            ),
                            border = null,
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(paddingValues)
        ) {
            // Section 1: Live Map View
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .shadow(4.dp, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    LiveTrackingMapCanvas(route = selectedRoute)
                }
            }

            // Section 2: Selected Bus Status Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .shadow(4.dp, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(LalampahGreen)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "LIVE TRACKING",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LalampahGreen
                                )
                            }

                            // Next Bus ETA Pill
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = LalampahBlueLight
                            ) {
                                Text(
                                    text = "ETA ${selectedRoute.nextBusEtaMinutes} Menit",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LalampahBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "${selectedRoute.code} • ${selectedRoute.name}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsBus,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = selectedRoute.liveBusPlate,
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Payments,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = selectedRoute.fare,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LalampahGreen
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Tiap ${selectedRoute.intervalMinutes}m",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFFF3F4F6))
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Posisi Terkini: ${selectedRoute.currentHalte}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Section 3: List of Available Routes
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rute Transportasi Kota Bandung",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "${filteredRoutes.size} Rute",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            items(filteredRoutes) { route ->
                val isSelected = route.id == selectedRoute.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .clickable { selectedRoute = route },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) Color(0xFFEFF6FF) else Color.White
                    ),
                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, LalampahBlue) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Badge Icon
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(route.colorHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = route.code.split("-").firstOrNull() ?: "BUS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = route.code,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• ${route.fare}",
                                    fontSize = 12.sp,
                                    color = LalampahGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Text(
                                text = route.name,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "${route.stopsCount} Halte • ${route.operationalHours}",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }

                        // Right: Live arrival pill
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${route.nextBusEtaMinutes}m",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (route.nextBusEtaMinutes <= 3) LalampahGreen else LalampahBlue
                            )
                            Text(
                                text = "Tiba",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

/**
 * Animated Map canvas showing bus moving along Bandung route with landmarks
 */
@Composable
fun LiveTrackingMapCanvas(route: TransitRoute) {
    val infiniteTransition = rememberInfiniteTransition(label = "busMovement")
    val busProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "busProgress"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Background map color
            drawRect(color = Color(0xFFF1F5F9))

            // Bandung streets grid
            val roadColor = Color.White
            drawLine(roadColor, Offset(0f, h * 0.28f), Offset(w, h * 0.28f), strokeWidth = 20f)
            drawLine(roadColor, Offset(0f, h * 0.65f), Offset(w, h * 0.65f), strokeWidth = 24f)
            drawLine(roadColor, Offset(w * 0.25f, 0f), Offset(w * 0.25f, h), strokeWidth = 18f)
            drawLine(roadColor, Offset(w * 0.70f, 0f), Offset(w * 0.70f, h), strokeWidth = 20f)

            // Red/colored transit path
            val pathColor = Color(route.colorHex)
            val path = Path().apply {
                moveTo(w * 0.12f, h * 0.65f)
                lineTo(w * 0.70f, h * 0.65f)
                lineTo(w * 0.70f, h * 0.28f)
                lineTo(w * 0.90f, h * 0.28f)
            }

            // Path shadow & line
            drawPath(path, color = pathColor.copy(alpha = 0.25f), style = Stroke(width = 16f, cap = StrokeCap.Round))
            drawPath(path, color = pathColor, style = Stroke(width = 8f, cap = StrokeCap.Round))

            // Bus Stops on the route
            val stops = listOf(
                Offset(w * 0.12f, h * 0.65f),
                Offset(w * 0.40f, h * 0.65f),
                Offset(w * 0.70f, h * 0.65f),
                Offset(w * 0.70f, h * 0.28f),
                Offset(w * 0.90f, h * 0.28f)
            )

            stops.forEach { stop ->
                drawCircle(color = Color.White, radius = 8f, center = stop)
                drawCircle(color = pathColor, radius = 5f, center = stop)
            }

            // Interpolate animated bus position along the path
            val busPos = when {
                busProgress < 0.5f -> {
                    val p = busProgress / 0.5f
                    Offset(
                        w * 0.12f + (w * 0.70f - w * 0.12f) * p,
                        h * 0.65f
                    )
                }
                busProgress < 0.8f -> {
                    val p = (busProgress - 0.5f) / 0.3f
                    Offset(
                        w * 0.70f,
                        h * 0.65f - (h * 0.65f - h * 0.28f) * p
                    )
                }
                else -> {
                    val p = (busProgress - 0.8f) / 0.2f
                    Offset(
                        w * 0.70f + (w * 0.90f - w * 0.70f) * p,
                        h * 0.28f
                    )
                }
            }

            // Draw animated Bus Marker (Pulsing Circle + Bus Dot)
            drawCircle(color = LalampahGreen.copy(alpha = 0.35f), radius = 18f, center = busPos)
            drawCircle(color = LalampahGreen, radius = 10f, center = busPos)
            drawCircle(color = Color.White, radius = 4f, center = busPos)
        }

        // Floating Map Labels
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        tint = LalampahBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Jl. Asia Afrika ⇄ Leuwipanjang",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
