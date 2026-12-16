package com.lalampah.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.R
import com.lalampah.app.ui.theme.LalampahBlue

/**
 * Official Lalampah Bandung Logo:
 * Uses the official graphic asset:
 * - Lalampah emblem (siluet Bandung + jalur transit panah hijau-kuning-biru)
 * - "LALAMPAH"
 * - "LAYANAN LACAK MOBILITAS PANGANGKUTAN HARIAN"
 * - Tiga garis warna (hijau, kuning, biru)
 */
@Composable
fun LalampahLogo(
    modifier: Modifier = Modifier,
    size: Dp? = 150.dp,
    showSubtitle: Boolean = true,
    compact: Boolean = false
) {
    val boxModifier = if (size != null) modifier.size(size) else modifier
    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_lalampah),
            contentDescription = "Logo Lalampah Bandung",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}


/**
 * Official Horizontal Lalampah Logo (for top bars in Splash 2, 3, and Dashboard).
 * Uses the official wide graphic asset (Emblem on left + "LALAMPAH" text and tagline on right).
 */
@Composable
fun LalampahHeaderLogo(
    modifier: Modifier = Modifier,
    height: Dp = 32.dp
) {
    Image(
        painter = painterResource(id = R.drawable.logo_lalampah_horizontal),
        contentDescription = "Logo Lalampah",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .height(height)
            .aspectRatio(1024f / 254f)
    )
}


