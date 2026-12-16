package com.lalampah.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.R
import com.lalampah.app.data.repository.AuthSessionManager
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.ui.components.LalampahLogo
import com.lalampah.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onNavigateToHome: () -> Unit = {},
    onNavigateToBiometric: () -> Unit = onNavigateToHome,
    onNavigateToOnboarding: () -> Unit
) {
    val context = LocalContext.current
    // Progress animation
    val progress = remember { Animatable(0f) }

    // Floating pulse for background accent auras
    val infiniteTransition = rememberInfiniteTransition(label = "splashAuraPulse")
    val auraScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraScale"
    )

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2000, easing = FastOutSlowInEasing)
        )
        delay(350)
        if (AuthSessionManager.isLoggedIn(context)) {
            val savedEmail = AuthSessionManager.getSavedEmail(context)
            if (savedEmail.isNotBlank()) {
                UserProfileRepository.onUserLogin(savedEmail, context)
            }
            onNavigateToBiometric()
        } else {
            onNavigateToOnboarding()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFCFF))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (AuthSessionManager.isLoggedIn(context)) {
                    onNavigateToBiometric()
                } else {
                    onNavigateToOnboarding()
                }
            }
    ) {
        // 1. Subtle Mega Mendung Cultural Accents (Aksen Halus Parahyangan)
        // Aksen Awan Mega Mendung Atas-Kanan
        Image(
            painter = painterResource(id = R.drawable.ic_megamendung_accent),
            contentDescription = null,
            colorFilter = ColorFilter.tint(LalampahBlue.copy(alpha = 0.09f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 55.dp, y = 20.dp)
                .width(260.dp)
                .aspectRatio(266f / 143f)
        )

        // Aksen Awan Mega Mendung Bawah-Kiri (Dicerminkan)
        Image(
            painter = painterResource(id = R.drawable.ic_megamendung_accent),
            contentDescription = null,
            colorFilter = ColorFilter.tint(LalampahGreen.copy(alpha = 0.08f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-45).dp, y = (-20).dp)
                .scale(scaleX = -1f, scaleY = 1f)
                .width(250.dp)
                .aspectRatio(266f / 143f)
        )

        // 2. Artistic Background Canvas Accents: Soft glowing ambient auras
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right soft cyan-blue glowing aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0052CC).copy(alpha = 0.12f),
                        Color(0xFF0052CC).copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.9f, h * 0.14f),
                    radius = w * 0.58f * auraScale
                ),
                center = Offset(w * 0.9f, h * 0.14f),
                radius = w * 0.58f * auraScale
            )

            // Bottom-left soft emerald green glowing aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF10B981).copy(alpha = 0.10f),
                        Color(0xFF10B981).copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.1f, h * 0.86f),
                    radius = w * 0.62f * auraScale
                ),
                center = Offset(w * 0.1f, h * 0.86f),
                radius = w * 0.62f * auraScale
            )
        }

        // 3. Center Content: Logo & animated progress bar
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LalampahLogo(
                size = 150.dp,
                showSubtitle = true
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Sleek animated progress bar with glowing pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE2E8F0))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.value)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        LalampahGreen,
                                        LalampahYellow,
                                        LalampahBlue
                                    )
                                )
                            )
                    )
                }

                // Loading subtitle
                Text(
                    text = "Menghubungkan layanan transportasi...",
                    fontSize = 11.5.sp,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // 4. Bottom Footer Accents: Integrated Bandung Transit badge & Version
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Elegant Bandung Smart Mobility chip
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DirectionsBus,
                        contentDescription = null,
                        tint = LalampahBlue,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Transportasi Cerdas Kota Bandung",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF334155)
                    )
                }
            }

            // Version text
            Text(
                text = "LALAMPAH V1.0.0",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF94A3B8),
                letterSpacing = 1.2.sp
            )
        }
    }
}
