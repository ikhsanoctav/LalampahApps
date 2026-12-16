package com.lalampah.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class BottomTab(val title: String) {
    BERANDA("Beranda"),
    RUTE("Rute"),
    QRIS("QRIS"),
    BERITA("Berita"),
    PROFIL("Profil")
}

@Composable
fun LalampahBottomBar(
    currentTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit,
    onQrisClick: () -> Unit
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val safeBottomInset = if (navBarBottom > 16.dp) navBarBottom else 16.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        // 1. Soft Smooth Gradient Scrim on Top (Smoothly blends scrolling content into the navbar)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-28).dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        // 2. Base Bar Background with Soft Ambient Shadow & Rounded Corners (Seamless and Smooth)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    spotColor = Color(0x1A0F172A),
                    ambientColor = Color(0x0E0F172A)
                )
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color.White)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tab 1: Beranda
                    BottomNavItem(
                        title = "Beranda",
                        icon = Icons.Outlined.Home,
                        activeIcon = Icons.Filled.Home,
                        isSelected = currentTab == BottomTab.BERANDA,
                        onClick = { onTabSelected(BottomTab.BERANDA) },
                        modifier = Modifier.weight(1f)
                    )

                    // Tab 2: Rute
                    BottomNavItem(
                        title = "Rute",
                        icon = Icons.Outlined.DirectionsBus,
                        activeIcon = Icons.Filled.DirectionsBus,
                        isSelected = currentTab == BottomTab.RUTE,
                        onClick = { onTabSelected(BottomTab.RUTE) },
                        modifier = Modifier.weight(1f)
                    )

                    // Tab 3: Center Slot for QRIS Text (Aligned on same horizontal baseline)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                onClick = onQrisClick
                            )
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = "QRIS",
                            fontSize = 11.sp,
                            fontWeight = if (currentTab == BottomTab.QRIS) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (currentTab == BottomTab.QRIS) Color(0xFF1D4ED8) else Color(0xFF64748B),
                            maxLines = 1
                        )
                    }

                    // Tab 4: Berita
                    BottomNavItem(
                        title = "Berita",
                        icon = Icons.AutoMirrored.Outlined.Article,
                        activeIcon = Icons.AutoMirrored.Filled.Article,
                        isSelected = currentTab == BottomTab.BERITA,
                        onClick = { onTabSelected(BottomTab.BERITA) },
                        modifier = Modifier.weight(1f)
                    )

                    // Tab 5: Profil
                    BottomNavItem(
                        title = "Profil",
                        icon = Icons.Outlined.Person,
                        activeIcon = Icons.Filled.Person,
                        isSelected = currentTab == BottomTab.PROFIL,
                        onClick = { onTabSelected(BottomTab.PROFIL) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Guaranteed Safe Inset Area for Android Navigation Bar (Gesture Pill / 3-Button Nav)
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(safeBottomInset)
                )
            }
        }

        // 3. Center Floating Raised QRIS Button
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 32.dp),
                    onClick = onQrisClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        spotColor = Color(0xFF2563EB),
                        ambientColor = Color(0x332563EB)
                    )
                    .border(3.5.dp, Color.White, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF38BDF8),
                                Color(0xFF1D4ED8)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = "QRIS Tiket",
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    title: String,
    icon: ImageVector,
    activeIcon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = Color(0xFF1D4ED8)
    val inactiveColor = Color(0xFF64748B)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        // Uniform Pill Container for Active/Inactive Icons
        Box(
            modifier = Modifier
                .size(width = 46.dp, height = 28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) Color(0xFFEFF6FF) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSelected) activeIcon else icon,
                contentDescription = title,
                tint = if (isSelected) activeColor else inactiveColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) activeColor else inactiveColor,
            maxLines = 1
        )
    }
}
