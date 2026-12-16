package com.lalampah.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.R

/**
 * Aksen Seni Budaya Batik Jawa Barat (Mega Mendung Asli & Kujang Pasundan)
 * Menggunakan Vector Drawable berstandar presisi tinggi untuk estetika modern super-app.
 */

@Composable
fun BatikMegaMendungOverlay(
    modifier: Modifier = Modifier,
    alpha: Float = 0.22f
) {
    Image(
        painter = painterResource(id = R.drawable.ic_batik_megamendung),
        contentDescription = "Batik Mega Mendung Jawa Barat",
        contentScale = ContentScale.Fit,
        modifier = modifier.alpha(alpha)
    )
}

/**
 * Badge Identitas Budaya Tatar Sunda yang anggun, ramping, dan profesional
 */
@Composable
fun WestJavaCulturalBadge(
    modifier: Modifier = Modifier,
    text: String = "Wargi Tatar Sunda"
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF0FDF4),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBBF7D0)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_kujang_sunda),
                contentDescription = "Kujang Sunda",
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF15803D),
                letterSpacing = 0.2.sp
            )
        }
    }
}
