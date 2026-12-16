package com.lalampah.app.ui.theme

import androidx.compose.ui.graphics.Color

// Lalampah Brand Colors (Bandung Public Transit Tracking)
val LalampahBlue = Color(0xFF0C4A9E)         // Deep Royal Blue (Primary Buttons & Badges)
val LalampahBlueDark = Color(0xFF093570)     // Darker Blue for pressed/active
val LalampahBlueLight = Color(0xFFE8F1FC)    // Soft Blue background tint
val LalampahGreen = Color(0xFF1EA75A)        // Vivid Transit Green (Login Button, Active Route, Live Indicator)
val LalampahGreenDark = Color(0xFF168346)
val LalampahGreenLight = Color(0xFFE8F7EE)
val LalampahYellow = Color(0xFFF59E0B)       // Transit Accent Yellow (Logo line & warnings)
val LalampahRed = Color(0xFFE53935)          // Route highlight red on map

// Text Colors
val TextPrimary = Color(0xFF0D1B34)          // Bold navy-black text ("Wilujeng Sumping")
val TextSecondary = Color(0xFF6B7280)        // Neutral subtitle gray
val TextMuted = Color(0xFF9CA3AF)            // Placeholder text & inactive dots

// Neutral & Surfaces
val BackgroundPure = Color(0xFFFFFFFF)       // Pure white background matching design
val CardBackground = Color(0xFFFFFFFF)
val SurfaceTint = Color(0xFFF9FAFB)          // Soft gray card/input background
val BorderStroke = Color(0xFFE5E7EB)         // Clean subtle border
val GoogleButtonBg = Color(0xFF111827)       // Dark pill button for Google Sign-in

// Light Palette Colors
val PrimaryLight = LalampahBlue
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = LalampahBlueLight
val OnPrimaryContainerLight = LalampahBlueDark

val SecondaryLight = LalampahGreen
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = LalampahGreenLight
val OnSecondaryContainerLight = LalampahGreenDark

val TertiaryLight = LalampahYellow
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFEF3C7)
val OnTertiaryContainerLight = Color(0xFF92400E)

val BackgroundLight = Color(0xFFFFFFFF)
val OnBackgroundLight = TextPrimary
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = TextPrimary
val SurfaceVariantLight = Color(0xFFF3F4F6)
val OnSurfaceVariantLight = TextSecondary

// Dark Palette Colors
val PrimaryDark = Color(0xFF60A5FA)
val OnPrimaryDark = Color(0xFF0F172A)
val PrimaryContainerDark = Color(0xFF1E3A8A)
val OnPrimaryContainerDark = Color(0xFFDBEAFE)

val SecondaryDark = Color(0xFF4ADE80)
val OnSecondaryDark = Color(0xFF052E16)
val SecondaryContainerDark = Color(0xFF14532D)
val OnSecondaryContainerDark = Color(0xFFDCFCE7)

val TertiaryDark = Color(0xFFFBBF24)
val OnTertiaryDark = Color(0xFF451A03)
val TertiaryContainerDark = Color(0xFF78350F)
val OnTertiaryContainerDark = Color(0xFFFEF3C7)

val BackgroundDark = Color(0xFF0B1120)
val OnBackgroundDark = Color(0xFFF9FAFB)
val SurfaceDark = Color(0xFF111827)
val OnSurfaceDark = Color(0xFFF9FAFB)
val SurfaceVariantDark = Color(0xFF1F2937)
val OnSurfaceVariantDark = Color(0xFF9CA3AF)
