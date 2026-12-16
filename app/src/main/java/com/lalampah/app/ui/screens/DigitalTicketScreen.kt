package com.lalampah.app.ui.screens

import com.lalampah.app.data.model.TransitDummyData
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Schedule
import com.lalampah.app.ui.components.LalampahCustomModal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.lalampah.app.data.repository.UserProfileRepository
import java.util.Date
import java.util.Locale

@Composable
fun DigitalTicketScreen(
    routeTitle: String = "TMB-01: Dago – Leuwi Panjang",
    dateTime: String = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date()),
    txId: String = "LP-9823412",
    seatNumber: String = "BEBAS",
    paymentMethod: String? = null,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()
    var showScanGuideDialog by remember { mutableStateOf(false) }

    val activeTicketState by UserProfileRepository.activeTicket.collectAsState()
    val effectivePaymentMethod = remember(paymentMethod, activeTicketState) {
        val raw = paymentMethod ?: activeTicketState?.paymentMethod ?: "DANA"
        val clean = raw.replace(Regex("^QRIS\\s*-\\s*", RegexOption.IGNORE_CASE), "").trim()
        when {
            clean.contains("transit", ignoreCase = true) -> "Transit (Bebas Biaya)"
            clean.contains("dana", ignoreCase = true) -> "DANA"
            clean.contains("shopee", ignoreCase = true) -> "ShopeePay"
            clean.contains("gopay", ignoreCase = true) -> "GoPay"
            clean.contains("ovo", ignoreCase = true) -> "OVO"
            clean.contains("bca", ignoreCase = true) -> "BCA"
            clean.contains("mandiri", ignoreCase = true) -> "Mandiri"
            else -> clean.ifBlank { "DANA" }
        }
    }
    val rawEffectiveRouteTitle = activeTicketState?.routeTitle?.ifBlank { routeTitle } ?: routeTitle
    val effectiveRouteTitle = remember(rawEffectiveRouteTitle) {
        var str = rawEffectiveRouteTitle
        repeat(2) {
            str = try {
                java.net.URLDecoder.decode(str, "UTF-8")
            } catch (_: Exception) {
                str
            }
            str = str.replace("+", " ")
        }
        val cleaned = str.trim()

        val code = when {
            cleaned.contains("TMB-01") -> "TMB-01"
            cleaned.contains("TMB-02") -> "TMB-02"
            cleaned.contains("TMP-04D") -> "TMP-04D"
            cleaned.contains("TMP-02D") -> "TMP-02D"
            cleaned.contains("TMB-05") -> "TMB-05"
            cleaned.contains("DAMRI") -> "DAMRI-01"
            cleaned.contains("AK-") -> "AK-08"
            cleaned.contains(":") -> cleaned.substringBefore(":").substringBefore("(").trim()
            else -> "TMB-01"
        }

        val plate = if (cleaned.contains("(") && cleaned.contains(")")) {
            cleaned.substringAfter("(").substringBefore(")").replace("+", " ").trim()
        } else ""

        val isInvalid = cleaned.contains("Asal", ignoreCase = true) ||
            cleaned.contains("Tujuan", ignoreCase = true) ||
            cleaned.contains(Regex(":\\s*\\d{3,6}")) ||
            cleaned.contains("Koridor", ignoreCase = true) ||
            !cleaned.contains("⇄")

        if (isInvalid) {
            val matched = TransitDummyData.findRoute(code)
            val o = matched.mainTerminal.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
            val d = matched.returnTerminal.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
            val name = "$o ⇄ $d"
            if (plate.isNotEmpty()) "$code ($plate): $name" else "$code: $name"
        } else {
            cleaned
        }
    }
    val effectiveTxId = activeTicketState?.txId?.ifBlank { txId } ?: txId

    val now = System.currentTimeMillis()
    val initialSeconds = if (activeTicketState != null && activeTicketState!!.validUntilMillis > now) {
        ((activeTicketState!!.validUntilMillis - now) / 1000L).toInt().coerceIn(0, 7200)
    } else {
        7200
    }

    // Live countdown timer: Masa berlaku 2 jam
    var remainingSeconds by remember { mutableIntStateOf(initialSeconds) }
    LaunchedEffect(activeTicketState?.validUntilMillis) {
        val currentNow = System.currentTimeMillis()
        if (activeTicketState != null && activeTicketState!!.validUntilMillis > currentNow) {
            remainingSeconds = ((activeTicketState!!.validUntilMillis - currentNow) / 1000L).toInt().coerceIn(0, 7200)
        }
        while (remainingSeconds > 0) {
            delay(1000)
            remainingSeconds--
        }
    }

    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60
    val countdownText = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    val isExpired = remainingSeconds <= 0

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val isSmall = screenHeight < 680.dp || screenWidth < 360.dp

        val qrBoxSize = when {
            isSmall -> 160.dp
            screenWidth < 400.dp -> 180.dp
            else -> 200.dp
        }

        val qrGraphicSize = qrBoxSize - 40.dp
        val horizontalCardPadding = if (screenWidth < 360.dp) 12.dp else 20.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header: Back Arrow & Title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (screenWidth < 360.dp) 12.dp else 16.dp,
                        vertical = if (isSmall) 8.dp else 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Tiket Digital",
                    fontSize = if (isSmall) 16.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
            }

            // Scrollable Ticket Container
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = horizontalCardPadding, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Ticket Card with Rounded Corners
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // --- Upper Section: Route & Status ---
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (isSmall) 16.dp else 20.dp,
                                    vertical = if (isSmall) 14.dp else 18.dp
                                )
                        ) {
                            Text(
                                text = "RUTE PERJALANAN",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8),
                                letterSpacing = 0.8.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = effectiveRouteTitle,
                                    fontSize = if (isSmall) 14.sp else 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.weight(1f)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                // "Bus" Tag
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFDCFCE7))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "Bus",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF15803D)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Date & Time
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = dateTime,
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B),
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // "Aktif (Berlaku 2 Jam)" or "Hangus" Pill Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(if (isExpired) Color(0xFFDC2626) else Color(0xFF059669))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isExpired) Icons.Default.Close else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isExpired) "Tiket Hangus (Kadaluarsa)" else "Aktif (Berlaku 2 Jam)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // --- Responsive Perforated Cut Line with Semicircular Notches ---
                        PerforatedTicketDivider()

                        // --- Middle Section: QR Code & Countdown ---
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (isSmall) 16.dp else 20.dp,
                                    vertical = if (isSmall) 14.dp else 18.dp
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isExpired) "TIKET TELAH HANGUS" else "TUNJUKKAN / SCAN QR SAAT DI BUS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isExpired) Color(0xFFDC2626) else Color(0xFF64748B),
                                letterSpacing = 1.1.sp
                            )

                            Spacer(modifier = Modifier.height(if (isSmall) 12.dp else 16.dp))

                            // QR Code Frame with 4 Blue Corners
                            Box(
                                modifier = Modifier
                                    .size(qrBoxSize)
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cornerLength = 22.dp.toPx()
                                    val strokeW = 3.dp.toPx()
                                    val cornerRadius = 6.dp.toPx()
                                    val color = if (isExpired) Color(0xFF94A3B8) else Color(0xFF0C4A9E)

                                    // Top-Left
                                    drawLine(color, Offset(0f, cornerLength), Offset(0f, cornerRadius), strokeW, StrokeCap.Round)
                                    drawArc(color, 180f, 90f, false, Offset(0f, 0f), Size(cornerRadius * 2, cornerRadius * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(strokeW, cap = StrokeCap.Round))
                                    drawLine(color, Offset(cornerRadius, 0f), Offset(cornerLength, 0f), strokeW, StrokeCap.Round)

                                    // Top-Right
                                    drawLine(color, Offset(size.width - cornerLength, 0f), Offset(size.width - cornerRadius, 0f), strokeW, StrokeCap.Round)
                                    drawArc(color, 270f, 90f, false, Offset(size.width - cornerRadius * 2, 0f), Size(cornerRadius * 2, cornerRadius * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(strokeW, cap = StrokeCap.Round))
                                    drawLine(color, Offset(size.width, cornerRadius), Offset(size.width, cornerLength), strokeW, StrokeCap.Round)

                                    // Bottom-Left
                                    drawLine(color, Offset(0f, size.height - cornerLength), Offset(0f, size.height - cornerRadius), strokeW, StrokeCap.Round)
                                    drawArc(color, 90f, 90f, false, Offset(0f, size.height - cornerRadius * 2), Size(cornerRadius * 2, cornerRadius * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(strokeW, cap = StrokeCap.Round))
                                    drawLine(color, Offset(cornerRadius, size.height), Offset(cornerLength, size.height), strokeW, StrokeCap.Round)

                                    // Bottom-Right
                                    drawLine(color, Offset(size.width - cornerLength, size.height), Offset(size.width - cornerRadius, size.height), strokeW, StrokeCap.Round)
                                    drawArc(color, 0f, 90f, false, Offset(size.width - cornerRadius * 2, size.height - cornerRadius * 2), Size(cornerRadius * 2, cornerRadius * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(strokeW, cap = StrokeCap.Round))
                                    drawLine(color, Offset(size.width, size.height - cornerRadius), Offset(size.width, size.height - cornerLength), strokeW, StrokeCap.Round)
                                }

                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TransitQRCodeGraphic(
                                        modifier = Modifier
                                            .size(qrGraphicSize)
                                            .then(if (isExpired) Modifier.border(1.dp, Color.Transparent).background(Color.White.copy(alpha = 0.8f)) else Modifier)
                                    )

                                    if (isExpired) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFDC2626))
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "HANGUS",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(if (isSmall) 12.dp else 16.dp))

                            // Countdown Warning Pill (2 Jam Masa Berlaku)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isExpired) Color(0xFFFEF2F2) else Color(0xFFEFF6FF),
                                border = BorderStroke(1.dp, if (isExpired) Color(0xFFFEE2E2) else Color(0xFFDBEAFE)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = if (isSmall) 7.dp else 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = if (isExpired) Color(0xFFDC2626) else Color(0xFF2563EB),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isExpired) {
                                            "Masa Berlaku 2 Jam Telah Berakhir"
                                        } else {
                                            "Masa Berlaku Tiket: $countdownText (Batas 2 Jam)"
                                        },
                                        fontSize = if (isSmall) 12.sp else 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isExpired) Color(0xFFDC2626) else Color(0xFF1D4ED8)
                                    )
                                }
                            }
                        }

                        // --- Lower Section: Seat & Transaction ID in Blue Box ---
                        Surface(
                            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                            color = Color(0xFFEFF6FF),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = if (isSmall) 16.dp else 22.dp,
                                        vertical = if (isSmall) 12.dp else 15.dp
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "NOMOR KURSI",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = seatNumber,
                                        fontSize = if (isSmall) 13.5.sp else 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "METODE BAYAR",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = effectivePaymentMethod,
                                        fontSize = if (isSmall) 13.5.sp else 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0284C7)
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "ID TRANSAKSI",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = effectiveTxId,
                                        fontSize = if (isSmall) 13.5.sp else 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isSmall) 16.dp else 22.dp))

                // Footer Notice
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Info",
                        tint = Color(0xFF0C4A9E),
                        modifier = Modifier
                            .size(17.dp)
                            .offset(y = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tunjukkan QR Code ini pada petugas atau pindai pada mesin di halte/bus.",
                        fontSize = 11.5.sp,
                        color = Color(0xFF475569),
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // "Lihat Panduan Pindaian ↗" Link
                Row(
                    modifier = Modifier
                        .clickable { showScanGuideDialog = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lihat Panduan Pindaian",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0C4A9E)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = Color(0xFF0C4A9E),
                        modifier = Modifier.size(13.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Scan Guide Dialog
    if (showScanGuideDialog) {
        LalampahCustomModal(
            show = showScanGuideDialog,
            onDismissRequest = { showScanGuideDialog = false },
            title = "Panduan Pemindaian Tiket",
            icon = Icons.Outlined.QrCodeScanner,
            iconColor = Color(0xFF0C4A9E),
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Mengerti",
            onConfirm = { showScanGuideDialog = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val guides = listOf(
                    "Atur kecerahan layar smartphone Anda ke tingkat maksimal.",
                    "Dekatkan layar ponsel yang menampilkan QR Code ke kaca sensor barcode pembaca tiket (jarak sekitar 10-15 cm).",
                    "Tunggu hingga lampu validator menyala hijau dan terdengar nada 'Beep' konfirmasi validasi.",
                    "Masuk ke dalam bus dan selamat menikmati perjalanan bersama Lalampah!"
                )
                guides.forEachIndexed { idx, guide ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFEFF6FF),
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0C4A9E)
                                )
                            }
                        }
                        Text(
                            text = guide,
                            fontSize = 13.sp,
                            color = Color(0xFF475569),
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Adaptive Perforated Divider with semicircular ticket notches on both edges
 */
@Composable
private fun PerforatedTicketDivider(
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color(0xFFF1F5F9)
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
    ) {
        val notchRadius = 12.dp.toPx()
        val centerY = size.height / 2

        // Left Notch
        drawCircle(
            color = backgroundColor,
            radius = notchRadius,
            center = Offset(0f, centerY)
        )

        // Right Notch
        drawCircle(
            color = backgroundColor,
            radius = notchRadius,
            center = Offset(size.width, centerY)
        )

        // Dashed perforation line in the center between notches
        val pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        drawLine(
            color = Color(0xFFCBD5E1),
            start = Offset(notchRadius + 8.dp.toPx(), centerY),
            end = Offset(size.width - notchRadius - 8.dp.toPx(), centerY),
            pathEffect = pathEffect,
            strokeWidth = 1.5.dp.toPx()
        )
    }
}

/**
 * High-Fidelity Custom QR Code Canvas Rendering
 */
@Composable
private fun TransitQRCodeGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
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
}
