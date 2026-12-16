package com.lalampah.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.lalampah.app.R
import java.io.File
import kotlin.math.abs

@Composable
fun UserAvatarImage(
    avatarUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    accountName: String? = contentDescription
) {
    if (!avatarUri.isNullOrBlank()) {
        val model: Any = remember(avatarUri) {
            if (avatarUri.startsWith("/")) {
                File(avatarUri)
            } else {
                avatarUri
            }
        }
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(model)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        val name = accountName?.trim() ?: ""
        if (name.contains("budi", ignoreCase = true)) {
            // Demo default untuk akun Budi
            Image(
                painter = painterResource(id = R.drawable.avatar_budi),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        } else if (name.isNotBlank() && name != "Avatar") {
            // Initial Avatar dinamis dan personal sesuai nama akun
            val initial = name.first().uppercase()
            val avatarGradients = remember(name) {
                val palettes = listOf(
                    listOf(Color(0xFF2563EB), Color(0xFF1D4ED8)), // Royal Blue
                    listOf(Color(0xFF0D9488), Color(0xFF0F766E)), // Teal
                    listOf(Color(0xFF7C3AED), Color(0xFF6D28D9)), // Violet
                    listOf(Color(0xFFEA580C), Color(0xFFC2410C)), // Orange
                    listOf(Color(0xFF059669), Color(0xFF047857)), // Emerald
                    listOf(Color(0xFFDB2777), Color(0xFFBE185D))  // Pink
                )
                val idx = abs(name.hashCode()) % palettes.size
                palettes[idx]
            }

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(avatarGradients)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        } else {
            // Silhouette fallback netral jika nama belum ada
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(0xFF94A3B8)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = contentDescription,
                    tint = Color.White
                )
            }
        }
    }
}
