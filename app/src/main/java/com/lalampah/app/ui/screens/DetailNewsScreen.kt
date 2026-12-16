package com.lalampah.app.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.R
import com.lalampah.app.data.model.NewsArticle
import com.lalampah.app.data.model.NewsDummyData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailNewsScreen(
    newsId: String,
    onBack: () -> Unit,
    onNavigateToRute: (String) -> Unit = {},
    onNavigateToNewsDetail: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val article = remember(newsId) { NewsDummyData.getArticleById(newsId) }
    var isBookmarked by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    fun shareArticle(art: NewsArticle) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(
                Intent.EXTRA_TEXT,
                "${art.title}\n\n${art.summary}\n\nBaca selengkapnya di Aplikasi Lalampah - Info Transportasi Publik Bandung Raya."
            )
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Bagikan Berita")
        context.startActivity(shareIntent)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Detail Berita",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF0F172A)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color(0xFF1E293B)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { shareArticle(article) }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Bagikan",
                            tint = Color(0xFF1E40AF)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                ),
                modifier = Modifier.shadow(2.dp)
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
        ) {
            // 1. Hero Image Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(Color(0xFFE2E8F0))
            ) {
                Image(
                    painter = painterResource(id = article.imageRes),
                    contentDescription = article.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Top-to-bottom subtle gradient overlay for contrast
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.35f)
                                )
                            )
                        )
                )
            }

            // 2. Overlapping Card Sheet
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-24).dp)
                    .padding(horizontal = 16.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .padding(20.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Tag and Time Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Category Pill (Bright Green pill matching mockup)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF4ADE80).copy(alpha = 0.28f))
                                .border(1.dp, Color(0xFF22C55E).copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = article.tag,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF15803D)
                            )
                        }

                        // Time Ago with Clock Icon
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = article.timeAgo,
                                fontSize = 12.sp,
                                color = Color(0xFF64748B),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Headline Title
                    Text(
                        text = article.title,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A),
                        lineHeight = 26.sp
                    )

                    // Author / Publisher Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Dishub Logo / Emblem
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFCBD5E1), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.dishub_logo),
                                    contentDescription = "Dishub Bandung",
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Column {
                                Text(
                                    text = article.author,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = article.authorRole,
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }

                        // Bookmark Button
                        IconButton(
                            onClick = {
                                isBookmarked = !isBookmarked
                                val message = if (isBookmarked) "Berita disimpan ke Markah" else "Berita dihapus dari Markah"
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Simpan Berita",
                                tint = if (isBookmarked) Color(0xFF1D4ED8) else Color(0xFF1D4ED8),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = Color(0xFFF1F5F9),
                        thickness = 1.dp
                    )

                    // Paragraph 1
                    Text(
                        text = "Dinas Perhubungan (Dishub) Kota Bandung mengumumkan penyesuaian jadwal operasional layanan Mikro Trans Jakarta (MTJ) untuk rute Cibiru - Dago. Langkah ini diambil guna meningkatkan keandalan layanan dan menyesuaikan dengan pola kepadatan lalu lintas terbaru di sepanjang koridor tersebut.",
                        fontSize = 13.5.sp,
                        color = Color(0xFF334155),
                        lineHeight = 22.sp
                    )

                    // Paragraph 2
                    Text(
                        text = "Mulai awal pekan depan, akan terdapat penyesuaian interval keberangkatan sekitar 10-15 menit pada jam sibuk pagi (06:00 - 08:30) dan sore hari (16:30 - 19:00). Hal ini diharapkan dapat mengurangi penumpukan penumpang di titik-titik transit utama seperti Simpang Dago dan Terminal Cibiru.",
                        fontSize = 13.5.sp,
                        color = Color(0xFF334155),
                        lineHeight = 22.sp
                    )

                    // Informasi Penting Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFEFF6FF))
                            .border(1.dp, Color(0xFFDBEAFE), RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Informasi Penting",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Berlaku efektif mulai Senin depan.",
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF334155)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Penyesuaian armada pada jam operasional sibuk.",
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF334155)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Pantau posisi bus secara real-time via aplikasi.",
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF334155)
                                )
                            }
                        }
                    }

                    // Quote Paragraph
                    Text(
                        text = "\"Kami berupaya memastikan layanan MTJ rute Cibiru - Dago tetap menjadi pilihan utama masyarakat dengan ketepatan waktu yang lebih baik, meskipun menghadapi tantangan kemacetan di jam produktif,\" jelas perwakilan Dishub Bandung dalam siaran persnya.",
                        fontSize = 13.5.sp,
                        color = Color(0xFF334155),
                        lineHeight = 22.sp
                    )

                    // Closing Paragraph
                    Text(
                        text = "Para pengguna setia MTJ diharapkan dapat menyesuaikan waktu keberangkatan dan memanfaatkan fitur pelacakan armada di aplikasi kami. Pastikan Anda sudah berada di halte atau titik jemput setidaknya 5 menit sebelum jadwal kedatangan yang tertera.",
                        fontSize = 13.5.sp,
                        color = Color(0xFF334155),
                        lineHeight = 22.sp
                    )

                    // Hashtag Pills Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("#Dishub", "#TransJabar", "#Imbauan").forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFF1F5F9))
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = tag,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF2563EB)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Section "Berita Terkait"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Berita Terkait",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )

                // Related Card 1: Penambahan Armada TMB Koridor 2
                RelatedNewsCard(
                    imageRes = R.drawable.news_brt_koridor5,
                    title = "Penambahan Armada TMB Koridor 2 untuk Antisipasi...",
                    timeAgo = "Tadi Pagi",
                    onClick = { onNavigateToNewsDetail("news-koridor-5-tmb") }
                )

                // Related Card 2: Peta Digital Seluruh Rute Angkot
                RelatedNewsCard(
                    imageRes = R.drawable.news_tarif_integrasi,
                    title = "Peta Digital Seluruh Rute Angkot Terintegrasi Seekor...",
                    timeAgo = "Kemarin",
                    onClick = { onNavigateToNewsDetail("news-tarif-integrasi") }
                )

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun RelatedNewsCard(
    imageRes: Int,
    title: String,
    timeAgo: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE2E8F0))
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                Text(
                    text = timeAgo,
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
            }
        }
    }
}
