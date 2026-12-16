package com.lalampah.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import com.lalampah.app.R
import com.lalampah.app.data.model.NewsArticle
import com.lalampah.app.data.model.NewsDummyData
import com.lalampah.app.data.repository.NotificationRepository
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.ui.components.BottomTab
import com.lalampah.app.ui.components.LalampahBottomBar
import com.lalampah.app.ui.components.QRISDialog
import com.lalampah.app.ui.components.TransitBusRefreshIndicator
import com.lalampah.app.ui.components.UserAvatarImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(
    onTabSelected: (BottomTab) -> Unit,
    onNavigateToDetail: (String) -> Unit = {},
    onNavigateToNotification: () -> Unit = {}
) {
    val notifications by NotificationRepository.notifications.collectAsState()
    val userProfile by UserProfileRepository.userProfile.collectAsState()
    val unreadNotificationsCount = remember(notifications) { notifications.count { !it.isRead } }
    val hasUnreadNotifications = unreadNotificationsCount > 0

    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

    val currentHour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val greeting = remember(currentHour) {
        when (currentHour) {
            in 4..10 -> "Wilujeng Enjing,"
            in 11..14 -> "Wilujeng Siang,"
            in 15..17 -> "Wilujeng Sonten,"
            else -> "Wilujeng Wengi,"
        }
    }

    var showQrisDialog by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("Terbaru") }

    val categories = listOf("Terbaru", "Rute", "Tarif", "Komunitas", "Event")

    val displayedNews = remember(selectedCategory) {
        if (selectedCategory == "Terbaru") {
            NewsDummyData.newsList
        } else {
            NewsDummyData.newsList.filter {
                it.category.equals(selectedCategory, ignoreCase = true)
            }
        }
    }

    val carouselNews = remember(NewsDummyData.newsList) {
        val list = mutableListOf(NewsDummyData.featuredNews)
        list.addAll(NewsDummyData.newsList.take(4))
        list.distinctBy { it.id }
    }

    val pagerState = rememberPagerState(pageCount = { carouselNews.size })

    // Auto-slide halus ke samping setiap 4 detik saat pengguna tidak berinteraksi
    LaunchedEffect(pagerState, carouselNews.size) {
        while (true) {
            delay(4000)
            if (!pagerState.isScrollInProgress && carouselNews.isNotEmpty()) {
                val nextPage = (pagerState.currentPage + 1) % carouselNews.size
                pagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Scaffold(
        bottomBar = {
            LalampahBottomBar(
                currentTab = BottomTab.BERITA,
                onTabSelected = onTabSelected,
                onQrisClick = { onTabSelected(BottomTab.QRIS) }
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            coroutineScope.launch {
                                isRefreshing = true
                                delay(1200L)
                                isRefreshing = false
                            }
                        },
                        state = pullToRefreshState,
                        modifier = Modifier.fillMaxSize(),
                        indicator = {
                            if (isRefreshing || pullToRefreshState.distanceFraction > 0.05f) {
                                TransitBusRefreshIndicator(
                                    isRefreshing = isRefreshing,
                                    pullFraction = pullToRefreshState.distanceFraction,
                                    refreshingText = "Memperbarui info & berita rute bus...",
                                    pullText = "Tarik untuk segarkan berita",
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .windowInsetsPadding(WindowInsets.statusBars)
                                        .padding(top = 8.dp)
                                )
                            }
                        }
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = paddingValues.calculateTopPadding() + 16.dp,
                                bottom = 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
            // Header: User Greeting & Notification Bell (Matching Mockup)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // User Avatar
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0284C7))
                                .border(2.dp, Color(0xFF38BDF8), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            UserAvatarImage(
                                avatarUri = userProfile.avatarUri,
                                contentDescription = userProfile.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }

                        Column {
                            Text(
                                text = greeting,
                                fontSize = 12.sp,
                                color = Color(0xFF64748B),
                                fontWeight = FontWeight.Normal
                            )
                            Text(
                                text = userProfile.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }

                    // Notification Bell with unread indicator dot (Senada & presisi dengan RuteScreen)
                    Box(modifier = Modifier.size(38.dp)) {
                        Surface(
                            onClick = onNavigateToNotification,
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Notifikasi",
                                    tint = Color(0xFF1E293B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Red Numeric Badge on top-right rim
                        if (unreadNotificationsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .border(1.5.dp, Color.White, CircleShape)
                                    .padding(horizontal = 3.5.dp, vertical = 0.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadNotificationsCount > 9) "9+" else "$unreadNotificationsCount",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Featured News Banner Carousel (Spotlight Hero Card)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(225.dp),
                        pageSpacing = 12.dp
                    ) { page ->
                        val article = carouselNews[page]
                        val pageOffset = (
                            (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)

                        val scale = 0.95f + (1f - pageOffset) * 0.05f
                        val itemAlpha = 0.75f + (1f - pageOffset) * 0.25f

                        val isPenting = article.isImportant || article.tag.equals("PENTING", ignoreCase = true)
                        val categoryBg = when {
                            isPenting -> Color(0xFF10B981)
                            article.category.equals("Tarif", ignoreCase = true) || article.tag.contains("TARIF", ignoreCase = true) -> Color(0xFF0284C7)
                            article.category.equals("Rute", ignoreCase = true) || article.tag.contains("RUTE", ignoreCase = true) -> Color(0xFF2563EB)
                            article.category.equals("Event", ignoreCase = true) || article.tag.contains("EVENT", ignoreCase = true) -> Color(0xFF8B5CF6)
                            else -> Color(0xFF0D9488)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = itemAlpha
                                }
                                .shadow(6.dp, RoundedCornerShape(22.dp))
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFF0A192F))
                                .clickable { onNavigateToDetail(article.id) }
                        ) {
                            // Background Image - TopCenter to preserve top poster slogans
                            Image(
                                painter = painterResource(id = article.imageRes),
                                contentDescription = article.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter
                            )

                            // Refined Cinematic Vignette & Bottom Text Scrim
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Black.copy(alpha = 0.35f),
                                                0.30f to Color.Transparent,
                                                0.55f to Color.Black.copy(alpha = 0.45f),
                                                0.80f to Color(0xEE030E1F),
                                                1.0f to Color(0xFA020A17)
                                            )
                                        )
                                    )
                            )

                            // Inner Card Content: Top Badges + Bottom Headline
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // TOP ROW: Category Pill (Left) & Dishub/Time Badge (Right)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Vibrant Pill Badge for Category
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = categoryBg,
                                        shadowElevation = 3.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White)
                                            )
                                            Text(
                                                text = if (isPenting) "PENTING" else article.tag.uppercase(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                letterSpacing = 0.6.sp
                                            )
                                        }
                                    }

                                    // Frosted Glass Meta Tag
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.Black.copy(alpha = 0.45f),
                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f))
                                    ) {
                                        Text(
                                            text = "${article.author} • ${article.timeAgo}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFF1F5F9),
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                // BOTTOM CONTENT: Headline + Summary + Action
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = article.title,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        lineHeight = 22.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = article.summary,
                                            fontSize = 11.5.sp,
                                            color = Color(0xFFCBD5E1),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White.copy(alpha = 0.12f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "Baca",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF67E8F9)
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = Color(0xFF67E8F9),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Soft Pill Indicators
                    if (carouselNews.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(carouselNews.size) { index ->
                                val isSelected = pagerState.currentPage == index
                                val width by animateDpAsState(
                                    targetValue = if (isSelected) 24.dp else 6.dp,
                                    animationSpec = tween(durationMillis = 300),
                                    label = "carousel_indicator_width"
                                )
                                val color = if (isSelected) Color(0xFF0284C7) else Color(0xFFCBD5E1)

                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(width)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(color)
                                )
                            }
                        }
                    }
                }
            }

            // Category Filter Chips
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(categories) { cat ->
                        val isSelected = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    if (isSelected) Color(0xFF0C4A9E) else Color.White
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) Color(0xFF0C4A9E) else Color(0xFFCBD5E1),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFF334155)
                            )
                        }
                    }
                }
            }

            // News Cards List
            items(displayedNews, key = { it.id }) { newsItem ->
                NewsRowCard(
                    article = newsItem,
                    onClick = { onNavigateToDetail(newsItem.id) }
                )
            }
        }
    }
}
    }

    if (showQrisDialog) {
        QRISDialog(onDismiss = { showQrisDialog = false })
    }
}

@Composable
private fun NewsRowCard(
    article: NewsArticle,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail Image on Left
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE2E8F0))
            ) {
                Image(
                    painter = painterResource(id = article.imageRes),
                    contentDescription = article.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Text Info on Right
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = article.tag,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0284C7)
                    )
                    Text(
                        text = article.timeAgo,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                Text(
                    text = article.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                Text(
                    text = article.summary,
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
