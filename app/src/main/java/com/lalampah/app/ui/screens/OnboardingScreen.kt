package com.lalampah.app.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.R
import com.lalampah.app.ui.components.*
import com.lalampah.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    initialPage: Int = 0,
    onFinishOnboarding: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFCFF))
    ) {
        // Subtle Mega Mendung Cultural Accents in Background (Aksen Halus Parahyangan)
        // Top-Right Mega Mendung Cloud
        Image(
            painter = painterResource(id = R.drawable.ic_megamendung_accent),
            contentDescription = null,
            colorFilter = ColorFilter.tint(LalampahBlue.copy(alpha = 0.075f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = 35.dp)
                .width(250.dp)
                .aspectRatio(266f / 143f)
        )

        // Bottom-Left Mega Mendung Cloud (Mirrored)
        Image(
            painter = painterResource(id = R.drawable.ic_megamendung_accent),
            contentDescription = null,
            colorFilter = ColorFilter.tint(LalampahGreen.copy(alpha = 0.065f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-45).dp, y = (-20).dp)
                .scale(scaleX = -1f, scaleY = 1f)
                .width(240.dp)
                .aspectRatio(266f / 143f)
        )

        // Ambient Soft Background Glow Accents
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0052CC).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.9f, h * 0.08f),
                    radius = w * 0.55f
                ),
                center = Offset(w * 0.9f, h * 0.08f),
                radius = w * 0.55f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF10B981).copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.1f, h * 0.92f),
                    radius = w * 0.6f
                ),
                center = Offset(w * 0.1f, h * 0.92f),
                radius = w * 0.6f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar (Shown on Page 1 & 2)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(44.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    LalampahHeaderLogo()
                    Text(
                        text = "Skip",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onFinishOnboarding() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.fillMaxWidth())
                }
            }

            // Horizontal Pager for the 3 Splash screens
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> SplashOneContent()
                    1 -> SplashTwoContent()
                    2 -> SplashThreeContent()
                }
            }

            // Bottom Navigation Area: Pager Dots + Primary Action Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Pager Indicators (3 Dots)
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 22.dp)
                ) {
                    repeat(3) { index ->
                        val isSelected = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 7.dp,
                            label = "dotWidth"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(7.dp)
                                .width(width)
                                .clip(RoundedCornerShape(3.5.dp))
                                .background(
                                    if (isSelected) Color(0xFF0645A4) else Color(0xFFD6E4FF)
                                )
                        )
                    }
                }

                // Primary Button
                Button(
                    onClick = {
                        if (pagerState.currentPage < 2) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            onFinishOnboarding()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(14.dp),
                            spotColor = Color(0x660645A4)
                        ),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0645A4)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = when (pagerState.currentPage) {
                                0 -> "Mulai Sekarang"
                                1 -> "Lanjut"
                                else -> "Mulai Sekarang"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (pagerState.currentPage > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                }

                // Version text only on first splash
                if (pagerState.currentPage == 0) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "V 1. 0. 0",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Slide 1 (Splash 1): Logo, Tagline, Route Graphic
 */
@Composable
private fun SplashOneContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LalampahLogo(
            size = 195.dp,
            showSubtitle = false
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Jelajahi Bandung dengan\nTransportasi Umum",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF4B5563),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(44.dp))

        RouteLoopIllustration()
    }
}

/**
 * Slide 2 (Splash 2): Live Tracking Card, "Kemudahan dalam Genggaman"
 */
@Composable
private fun SplashTwoContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LiveTrackingIllustration()

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Kemudahan dalam\nGenggaman",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A),
            textAlign = TextAlign.Center,
            lineHeight = 28.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Pantau jadwal dan posisi bus secara real-time untuk perjalanan yang lebih efisien.",
            fontSize = 13.5.sp,
            color = Color(0xFF64748B),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}


/**
 * Slide 3 (Splash 3): Map, "Fitur Unggulan untuk Anda", Feature Cards ("Rute Cerdas" & "Live Tracking")
 */
@Composable
private fun SplashThreeContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BandungMapIllustration()

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Fitur Unggulan untuk Anda",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF0F172A),
            textAlign = TextAlign.Center,
            letterSpacing = (-0.3).sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Pilih rute terdekat dan transportasi terbaik sesuai lokasi tujuan Anda di Kota Bandung.",
            fontSize = 13.sp,
            color = Color(0xFF64748B),
            textAlign = TextAlign.Center,
            lineHeight = 19.sp,
            modifier = Modifier.padding(horizontal = 10.dp)
        )

        Spacer(modifier = Modifier.height(18.dp))

        SplashFeatureCards()
    }
}


@Preview(name = "Splash 1 - Mulai Sekarang", showBackground = true, showSystemUi = true)
@Composable
fun SplashOnePreview() {
    LalampahTheme {
        OnboardingScreen(initialPage = 0, onFinishOnboarding = {})
    }
}

@Preview(name = "Splash 2 - Kemudahan dalam Genggaman", showBackground = true, showSystemUi = true)
@Composable
fun SplashTwoPreview() {
    LalampahTheme {
        OnboardingScreen(initialPage = 1, onFinishOnboarding = {})
    }
}

@Preview(name = "Splash 3 - Fitur Unggulan", showBackground = true, showSystemUi = true)
@Composable
fun SplashThreePreview() {
    LalampahTheme {
        OnboardingScreen(initialPage = 2, onFinishOnboarding = {})
    }
}
