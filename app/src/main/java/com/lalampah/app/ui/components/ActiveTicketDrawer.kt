package com.lalampah.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.data.repository.ActiveDigitalTicket
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * ActiveTicketDrawer:
 * Indikator tiket digital aktif di Beranda dengan palet warna AI modern
 * (Gradien Biru Muda / Electric Cyan ke Hijau Mint / Emerald AI Glow).
 * Tampilan ramping, melayang elegan tanpa menutupi QRIS / Navbar,
 * dan dapat digulir ke atas (swipe up) atau di-tap untuk membuka QR Code tiket.
 */
@Composable
fun ActiveTicketDrawer(
    activeTicket: ActiveDigitalTicket?,
    modifier: Modifier = Modifier,
    onNavigateToFullTicket: (() -> Unit)? = null
) {
    if (activeTicket == null) return

    // Hitung sisa waktu 2 jam (realtime countdown)
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeTicket.txId) {
        while (true) {
            delay(1000L)
            currentTime = System.currentTimeMillis()
        }
    }

    // Garansi durasi 2 jam penuh dari waktu pemesanan
    val effectiveValidUntil = if (activeTicket.validUntilMillis > activeTicket.issuedAtMillis && activeTicket.validUntilMillis > currentTime) {
        activeTicket.validUntilMillis
    } else {
        activeTicket.issuedAtMillis + (2 * 3600 * 1000L)
    }

    val remainingMillis = (effectiveValidUntil - currentTime).coerceAtLeast(0L)
    val isExpired = (currentTime - activeTicket.issuedAtMillis) >= (2 * 3600 * 1000L) || (activeTicket.validUntilMillis > 0L && currentTime >= activeTicket.validUntilMillis)

    LaunchedEffect(isExpired, remainingMillis) {
        if (isExpired || remainingMillis <= 0L) {
            UserProfileRepository.clearActiveTicket()
        }
    }

    // Jika tiket sudah benar-benar melewati 2 jam sejak dipesan, jangan tampilkan
    if (isExpired || remainingMillis <= 0L) return

    val totalDurationMillis = (2 * 3600 * 1000L) // 2 jam = 7.200.000 ms
    val progressFraction = (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)

    val remainingSeconds = remainingMillis / 1000
    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60
    val formattedCountdown = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    val humanDuration = if (hours > 0) "${hours} jam ${minutes} mnt" else "${minutes} mnt"

    // State expanded: terbuka penuh menampilkan QR Code atau tertutup (indikator ramping)
    var isExpanded by remember { mutableStateOf(false) }

    // Gesture drag vertikal: geser ke atas untuk buka, geser ke bawah untuk tutup
    val draggableState = rememberDraggableState { delta ->
        if (delta < -8f) {
            isExpanded = true
        } else if (delta > 8f) {
            isExpanded = false
        }
    }

    // Pulse animation untuk status dot aktif bergaya AI Glow
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    // Gradien Warna Modern AI: Biru Muda (Electric Cyan) ke Hijau Mint/Emerald AI
    val aiGradientBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF0284C7), // Vibrant Light Sky Blue
                Color(0xFF06B6D4), // Electric Cyan AI
                Color(0xFF0D9488), // Deep Teal Accent
                Color(0xFF10B981)  // Luminous Emerald / AI Mint Green
            )
        )
    }

    val aiBorderBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFBAE6FD).copy(alpha = 0.85f), // Soft Cyan glow
                Color(0xFFA7F3D0).copy(alpha = 0.85f)  // Soft Mint glow
            )
        )
    }

    Box(
        modifier = if (isExpanded) {
            Modifier.fillMaxSize()
        } else {
            modifier.fillMaxWidth()
        }.draggable(
            state = draggableState,
            orientation = Orientation.Vertical
        )
    ) {
        // ============================================================
        // 1. TAMPILAN KETIKA DIBUKA PENUH (EXPANDED MODAL SHEET)
        // ============================================================
        if (isExpanded) {
            // Scrim hitam transparan
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable { isExpanded = false }
            )

            // Sheet Panel Putih dari Bawah
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Indikator Tarik / Drag Handle
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(4.5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFCBD5E1))
                    )

                    // Header Mode Terbuka dengan Tag Gradien AI
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981))
                                )
                                Text(
                                    text = "TIKET TERUSAN AKTIF",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0D9488),
                                    letterSpacing = 1.sp
                                )
                            }
                            Text(
                                text = "Tiket Terusan Dishub (Bus & Angkot)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { isExpanded = false },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Kartu QR Code Berbingkai Sudut
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.5.dp, Color(0xFF0284C7)),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // QR Code Graphic High-Res
                            Canvas(
                                modifier = Modifier
                                    .size(175.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                drawTicketQrCode(size)
                            }

                            // Status Siap Scan
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981))
                                )
                                Text(
                                    text = "SIAP DI-TAP / SCAN PADA MESIN BUS",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0D9488),
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }

                    // Countdown Timer 2 Jam
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                                    Icon(
                                        imageVector = Icons.Outlined.Timer,
                                        contentDescription = null,
                                        tint = Color(0xFF0D9488),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Masa Berlaku (2 Jam Bebas Pindah)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF065F46)
                                    )
                                }
                                Text(
                                    text = formattedCountdown,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0D9488)
                                )
                            }

                            // Linear Progress Bar Waktu Berlaku dengan Aksen AI Green
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = Color(0xFF10B981),
                                trackColor = Color(0xFFDCFCE7),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                            )
                        }
                    }

                    // Rincian Tiket, Metode Bayar & ID Transaksi
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF1F5F9))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "KODE TRANSAKSI",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = activeTicket.txId,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "METODE BAYAR",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = activeTicket.paymentMethod,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0284C7)
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "TARIF",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = activeTicket.amount,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0D9488)
                            )
                        }
                    }

                    // Tombol Tutup / Lipat ke Bawah
                    OutlinedButton(
                        onClick = { isExpanded = false },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tutup / Lipat ke Bawah", fontSize = 12.5.sp)
                    }
                }
            }
        } else {
            // ============================================================
            // 2. INDIKATOR RAMPING BERGAYA AI (BIRU MUDA / CYAN KE IJO MINT)
            // Desain rapi bertema AI Glow, melayang elegan di atas Navbar & QRIS
            // ============================================================
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                shadowElevation = 10.dp,
                border = BorderStroke(1.2.dp, aiBorderBrush),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 8.dp)
                    .clickable { isExpanded = true }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(aiGradientBrush)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Drag Handle Halus semi-transparan
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.5f))
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Ikon Bus dengan Indikator Titik Hijau Pulsa AI
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsBus,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                // Pulse dot aktif bergaya neon AI
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF34D399).copy(alpha = pulseAlpha))
                                )
                            }

                            // Teks Ringkas: Tiket Aktif & Sisa Waktu
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Tiket Aktif",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    // Countdown Badge Frosted Glass bergaya AI
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White.copy(alpha = 0.22f))
                                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Timer,
                                                contentDescription = null,
                                                tint = Color(0xFFE0F2FE),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = formattedCountdown,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "Berlaku $humanDuration lagi (Bus & Angkot) • Geser untuk QR",
                                    fontSize = 10.5.sp,
                                    color = Color.White.copy(alpha = 0.95f)
                                )
                            }

                            // Chip Tombol Aksi QR & Panah Atas Frosted Glass
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable { isExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode,
                                        contentDescription = "Buka QR",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Menggambar QR Code sintetis yang presisi pada kanvas
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTicketQrCode(size: Size) {
    val matrixSize = 25
    val cellSize = size.width / matrixSize

    drawRect(color = Color.White)

    fun drawFinder(cellX: Int, cellY: Int) {
        val left = cellX * cellSize
        val top = cellY * cellSize
        val finderSize = 7 * cellSize

        drawRect(
            color = Color.Black,
            topLeft = Offset(left, top),
            size = Size(finderSize, finderSize)
        )
        drawRect(
            color = Color.White,
            topLeft = Offset(left + cellSize, top + cellSize),
            size = Size(5 * cellSize, 5 * cellSize)
        )
        drawRect(
            color = Color.Black,
            topLeft = Offset(left + 2 * cellSize, top + 2 * cellSize),
            size = Size(3 * cellSize, 3 * cellSize)
        )
    }

    drawFinder(0, 0)
    drawFinder(matrixSize - 7, 0)
    drawFinder(0, matrixSize - 7)

    for (row in 0 until matrixSize) {
        for (col in 0 until matrixSize) {
            val inTopLeftFinder = row < 8 && col < 8
            val inTopRightFinder = row < 8 && col >= matrixSize - 8
            val inBottomLeftFinder = row >= matrixSize - 8 && col < 8
            if (inTopLeftFinder || inTopRightFinder || inBottomLeftFinder) continue

            if (row == 6 || col == 6) {
                if ((row + col) % 2 == 0) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(col * cellSize, row * cellSize),
                        size = Size(cellSize, cellSize)
                    )
                }
                continue
            }

            val hash = (row * 31 + col * 17 + (row xor col) * 13) % 100
            if (hash < 48) {
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(col * cellSize, row * cellSize),
                    size = Size(cellSize, cellSize)
                )
            }
        }
    }
}
