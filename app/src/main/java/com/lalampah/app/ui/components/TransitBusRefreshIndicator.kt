package com.lalampah.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin

/**
 * Komponen Indikator Pull-to-Refresh Khas Lalampah
 * Menampilkan animasi bis modern yang sedang melaju kencang di atas jalanan bergaris
 * lengkap dengan roda berputar, suspensi memantul, dan efek hembusan angin.
 */
@Composable
fun TransitBusRefreshIndicator(
    isRefreshing: Boolean,
    pullFraction: Float = 1f,
    refreshingText: String = "Memperbarui armada & rute bus...",
    pullText: String = "Tarik untuk segarkan data",
    modifier: Modifier = Modifier
) {
    // Animasi pergerakan terus-menerus saat refreshing atau saat ditarik
    val transition = rememberInfiniteTransition(label = "BusDrivingMotion")

    // Pergerakan garis putus-putus marka jalan (mundur ke kiri = bis melaju ke kanan)
    val roadOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 120f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RoadMarksOffset"
    )

    // Putaran velg roda bis
    val wheelRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WheelRotation"
    )

    // Pantulan suspensi bodi bis di atas jalan (vertikal bobbing)
    val chassisBob by transition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ChassisBobbing"
    )

    // Efek hembusan angin/debu di belakang bis
    val windTrailAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 350, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "WindTrailPulse"
    )

    // Skala & transparansi saat di-pull
    val currentScale = if (isRefreshing) 1f else pullFraction.coerceIn(0.6f, 1f)
    val currentAlpha = if (isRefreshing) 1f else pullFraction.coerceIn(0.3f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        ElevatedCard(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
            elevation = CardDefaults.elevatedCardElevation(
                defaultElevation = 6.dp,
                pressedElevation = 2.dp
            ),
            modifier = Modifier
                .scale(currentScale)
                .alpha(currentAlpha)
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(22.dp),
                    spotColor = Color(0x330C4A9E),
                    ambientColor = Color(0x1A0C4A9E)
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFE2E8F0),
                            Color(0xFFBAE6FD),
                            Color(0xFFE2E8F0)
                        )
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Kanvas Animasi Bis dan Jalan
                Canvas(
                    modifier = Modifier
                        .size(width = 175.dp, height = 48.dp)
                ) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height

                    // 1. Aspal Jalanan
                    val roadY = canvasHeight - 10f
                    val roadThickness = 4f
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = Offset(0f, roadY),
                        end = Offset(canvasWidth, roadY),
                        strokeWidth = roadThickness
                    )

                    // Marka Jalan Putus-putus Bergerak Cepat
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 16f), roadOffset)
                    drawLine(
                        color = Color(0xFF0C4A9E).copy(alpha = 0.55f),
                        start = Offset(0f, roadY),
                        end = Offset(canvasWidth, roadY),
                        strokeWidth = roadThickness,
                        pathEffect = dashEffect
                    )

                    // 2. Efek Sorot Lampu Depan (Headlight Beam)
                    val busWidth = 72f * density
                    val busHeight = 28f * density
                    val busStartX = (canvasWidth - busWidth) / 2f + 4f
                    val busStartY = roadY - busHeight - 4f + (if (isRefreshing) chassisBob else 0f)

                    val headlightX = busStartX + busWidth
                    val headlightY = busStartY + busHeight * 0.72f
                    val beamPath = Path().apply {
                        moveTo(headlightX, headlightY - 3f)
                        lineTo(canvasWidth - 4f, headlightY - 9f)
                        lineTo(canvasWidth - 4f, roadY)
                        lineTo(headlightX, headlightY + 3f)
                        close()
                    }
                    drawPath(
                        path = beamPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x60FDE047),
                                Color(0x10FDE047),
                                Color.Transparent
                            ),
                            startX = headlightX,
                            endX = canvasWidth
                        )
                    )

                    // 3. Garis Hembusan Angin Cepat di Belakang Bis
                    val trailY1 = busStartY + busHeight * 0.35f
                    val trailY2 = busStartY + busHeight * 0.65f
                    val trailAlpha = if (isRefreshing) windTrailAlpha else 0.4f
                    drawLine(
                        color = Color(0xFF38BDF8).copy(alpha = trailAlpha),
                        start = Offset(busStartX - 28f, trailY1),
                        end = Offset(busStartX - 6f, trailY1),
                        strokeWidth = 2.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), -roadOffset * 0.8f)
                    )
                    drawLine(
                        color = Color(0xFF10B981).copy(alpha = trailAlpha * 0.8f),
                        start = Offset(busStartX - 38f, trailY2),
                        end = Offset(busStartX - 10f, trailY2),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), -roadOffset * 0.6f)
                    )

                    // 4. Bodi Utama Bis (Gradasi Biru Transit Pasundan & Hijau Ramah Lingkungan)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0F3A66), // Deep Navy
                                Color(0xFF1D4ED8), // Royal Blue
                                Color(0xFF059669)  // Emerald Green Accent
                            ),
                            startX = busStartX,
                            endX = busStartX + busWidth
                        ),
                        topLeft = Offset(busStartX, busStartY),
                        size = Size(busWidth, busHeight),
                        cornerRadius = CornerRadius(7f * density, 7f * density)
                    )

                    // Atap Putih Khas Bus Modern
                    drawRoundRect(
                        color = Color(0xFFF8FAFC),
                        topLeft = Offset(busStartX + 4f, busStartY),
                        size = Size(busWidth - 8f, 4f * density),
                        cornerRadius = CornerRadius(3f * density, 3f * density)
                    )

                    // Striping Aksen Kuning/Putih di Bodi
                    drawLine(
                        color = Color(0xFFFDE047),
                        start = Offset(busStartX + 3f, busStartY + busHeight * 0.62f),
                        end = Offset(busStartX + busWidth - 5f, busStartY + busHeight * 0.62f),
                        strokeWidth = 2.2f
                    )

                    // 5. Kaca Depan (Windshield) Menghadap Kanan (Arah Laju)
                    val windshieldX = busStartX + busWidth - (14f * density)
                    val windshieldY = busStartY + (4.5f * density)
                    val windshieldWidth = 11f * density
                    val windshieldHeight = 11f * density
                    drawRoundRect(
                        color = Color(0xFF38BDF8),
                        topLeft = Offset(windshieldX, windshieldY),
                        size = Size(windshieldWidth, windshieldHeight),
                        cornerRadius = CornerRadius(3f * density, 3f * density)
                    )
                    // Pantulan Cahaya di Kaca Depan
                    drawLine(
                        color = Color.White.copy(alpha = 0.8f),
                        start = Offset(windshieldX + 3f, windshieldY + windshieldHeight - 2f),
                        end = Offset(windshieldX + windshieldWidth - 3f, windshieldY + 2f),
                        strokeWidth = 1.5f
                    )

                    // 6. Kaca Penumpang Samping (3 Jendela)
                    val windowStartX = busStartX + (6f * density)
                    val windowWidth = 11f * density
                    val windowHeight = 9f * density
                    val windowSpacing = 3.5f * density
                    for (i in 0..2) {
                        val wx = windowStartX + i * (windowWidth + windowSpacing)
                        drawRoundRect(
                            color = Color(0xFFBAE6FD),
                            topLeft = Offset(wx, windshieldY),
                            size = Size(windowWidth, windowHeight),
                            cornerRadius = CornerRadius(2f * density, 2f * density)
                        )
                        // Garis refleksi jendela
                        drawLine(
                            color = Color.White.copy(alpha = 0.6f),
                            start = Offset(wx + 2f, windshieldY + windowHeight - 2f),
                            end = Offset(wx + windowWidth - 2f, windshieldY + 2f),
                            strokeWidth = 1f
                        )
                    }

                    // 7. Lampu Depan & Belakang
                    // Lampu Depan (Kuning Terang)
                    drawCircle(
                        color = Color(0xFFFACC15),
                        radius = 2.5f * density,
                        center = Offset(headlightX - 2f, headlightY)
                    )
                    // Lampu Belakang (Merah)
                    drawRoundRect(
                        color = Color(0xFFEF4444),
                        topLeft = Offset(busStartX - 1f, busStartY + busHeight * 0.55f),
                        size = Size(2.5f * density, 5f * density),
                        cornerRadius = CornerRadius(1.5f * density, 1.5f * density)
                    )

                    // 8. Roda Depan & Roda Belakang dengan Velg Berputar
                    val wheelRadius = 5.5f * density
                    val rearWheelCenter = Offset(busStartX + (17f * density), busStartY + busHeight + 1f)
                    val frontWheelCenter = Offset(busStartX + busWidth - (17f * density), busStartY + busHeight + 1f)

                    drawWheel(rearWheelCenter, wheelRadius, wheelRotation, isRefreshing)
                    drawWheel(frontWheelCenter, wheelRadius, wheelRotation, isRefreshing)
                }

                // Teks Status Informatif
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isRefreshing) Color(0xFF10B981) else Color(0xFF0C4A9E))
                    )
                    Text(
                        text = if (isRefreshing) refreshingText else pullText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF334155),
                        letterSpacing = 0.2.sp
                    )
                }
            }
        }
    }
}

/**
 * Menggambar ban karet dan velg berputar di dalam roda bis
 */
private fun DrawScope.drawWheel(
    center: Offset,
    radius: Float,
    rotationDegrees: Float,
    isSpinning: Boolean
) {
    // Ban luar (Charcoal Rubber)
    drawCircle(
        color = Color(0xFF1E293B),
        radius = radius,
        center = center
    )
    // Velg tengah (Alloy Silver)
    drawCircle(
        color = Color(0xFFCBD5E1),
        radius = radius * 0.62f,
        center = center
    )
    // Dop as roda (Pusat Hitam)
    drawCircle(
        color = Color(0xFF0F172A),
        radius = radius * 0.25f,
        center = center
    )

    // Jari-jari velg berputar
    val angle = if (isSpinning) rotationDegrees else 0f
    rotate(angle, pivot = center) {
        val spokeLength = radius * 0.55f
        for (i in 0 until 4) {
            val rad = Math.toRadians((i * 45).toDouble())
            val dx = (Math.cos(rad) * spokeLength).toFloat()
            val dy = (Math.sin(rad) * spokeLength).toFloat()
            drawLine(
                color = Color(0xFF475569),
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = 1.6f
            )
        }
    }
}

