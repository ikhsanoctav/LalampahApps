package com.lalampah.app.ui.components

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.lalampah.app.data.location.UserLocationHelper
import kotlinx.coroutines.launch
import org.json.JSONArray

data class MapPlace(
    val id: String,
    val name: String,
    val type: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val routes: List<String>
)

val BANDUNG_PRESET_PLACES = listOf(
    MapPlace("s1", "Halte Alun-Alun Bandung", "Halte Bus", "Jl. Asia Afrika, Braga", -6.92186, 107.60678, listOf("TMB-01", "TMP-04D")),
    MapPlace("s2", "Halte Gedung Sate", "Landmark & Halte", "Jl. Diponegoro No. 22", -6.90248, 107.61868, listOf("TMB-02", "Angkot")),
    MapPlace("s3", "Stasiun Bandung (Pintu Selatan)", "Stasiun Kereta", "Jl. Stasiun Barat", -6.91428, 107.60251, listOf("KRD-01", "TMB-01", "Angkot")),
    MapPlace("s4", "Terminal Leuwipanjang", "Terminal Utama", "Jl. Soekarno-Hatta", -6.94639, 107.59379, listOf("TMB-01", "TMP-04D")),
    MapPlace("s5", "Terminal Cicaheum", "Terminal Utama", "Jl. Jend. A. Yani", -6.90382, 107.65757, listOf("TMB-01", "TMB-02")),
    MapPlace("s6", "Halte Simpang Dago", "Halte Bus", "Jl. Ir. H. Juanda", -6.88376, 107.61391, listOf("TMP-04D", "Angkot Dago")),
    MapPlace("s7", "Halte Balai Kota Bandung", "Halte Bus", "Jl. Merdeka", -6.91151, 107.60959, listOf("TMP-04D", "TMB-01")),
    MapPlace("s8", "Halte BIP (Bandung Indah Plaza)", "Halte Mall", "Jl. Merdeka No. 56", -6.90823, 107.60993, listOf("TMP-04D")),
    MapPlace("s9", "Halte Kosambi", "Halte Bus", "Jl. Jend. A. Yani", -6.91924, 107.62061, listOf("TMB-01")),
    MapPlace("s10", "Halte Elang Cibeureum", "Halte Bus", "Jl. Jend. Sudirman", -6.91375, 107.56731, listOf("TMB-02")),
    MapPlace("s11", "ITB Ganesha", "Kampus & Halte", "Jl. Ganesha No. 10", -6.89148, 107.61066, listOf("TMP-04D", "Angkot")),
    MapPlace("s12", "Ciwalk (Cihampelas Walk)", "Pusat Perbelanjaan", "Jl. Cihampelas", -6.89438, 107.60472, listOf("Angkot")),
    MapPlace("s13", "Pasar Baru Trade Center", "Pusat Perbelanjaan", "Jl. Otto Iskandar Dinata", -6.91782, 107.60273, listOf("TMB-01", "Angkot")),
    MapPlace("s14", "Stasiun Kiaracondong", "Stasiun Kereta", "Jl. Ibrahim Adjie", -6.93512, 107.64654, listOf("KRD-01", "Angkot")),
    MapPlace("s15", "Halte Cibiru", "Halte Bus", "Bundaran Cibiru", -6.92484, 107.71261, listOf("TMB-01", "TMB-03"))
)

/**
 * Peta Transit Nyata Bandung (Powered by Leaflet & OpenStreetMap)
 * Mendukung pencarian halte/tempat, zoom/pan interaktif, live bus radar, dan info rute.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InteractiveTransitMap(
    modifier: Modifier = Modifier,
    isDetailView: Boolean = false,
    selectedRouteCode: String = "K1",
    showLegend: Boolean = true,
    showTrafficPill: Boolean = true,
    showControls: Boolean = true,
    showSearchBar: Boolean = false,
    isExpanded: Boolean = false,
    onExpandToggle: (() -> Unit)? = null,
    onHalteClick: ((String) -> Unit)? = null,
    onNavigateToDetail: ((String) -> Unit)? = null,
    controlsBottomPadding: androidx.compose.ui.unit.Dp = 14.dp,
    targetFlyTo: MapPlace? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isMapReady by remember { mutableStateOf(false) }

    // Search & Selection State
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var selectedPlace by remember { mutableStateOf<MapPlace?>(null) }

    LaunchedEffect(targetFlyTo, isMapReady) {
        if (isMapReady && targetFlyTo != null) {
            webViewRef?.evaluateJavascript(
                "window.flyToLocation(${targetFlyTo.lat}, ${targetFlyTo.lng}, 16, '${targetFlyTo.name.replace("'", "\\'")}')",
                null
            )
            selectedPlace = targetFlyTo
        }
    }

    // Layer Visibility
    var isTmbVisible by remember { mutableStateOf(true) }
    var isAngkotVisible by remember { mutableStateOf(true) }
    var isKrdVisible by remember { mutableStateOf(true) }
    var isLiveTrafficActive by remember { mutableStateOf(true) }

    // Filtered search results
    val searchResults = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            emptyList()
        } else {
            BANDUNG_PRESET_PLACES.filter {
                it.name.contains(q, ignoreCase = true) ||
                it.address.contains(q, ignoreCase = true) ||
                it.type.contains(q, ignoreCase = true) ||
                it.routes.any { r -> r.contains(q, ignoreCase = true) }
            }.take(5)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFEAF1F8))
    ) {
        // Real OpenStreetMap Tile Map View
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        setSupportZoom(true)
                        builtInZoomControls = false
                        displayZoomControls = false
                    }

                    // Prevent scroll intercept by parent LazyColumn
                    setOnTouchListener { v, event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                v.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                        }
                        false
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isMapReady = true
                            if (isDetailView) {
                                view?.evaluateJavascript("window.focusRoute('$selectedRouteCode')", null)
                            }
                        }
                    }

                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onMarkerClicked(
                                name: String,
                                type: String,
                                routesJson: String,
                                address: String,
                                lat: Double,
                                lng: Double
                            ) {
                                coroutineScope.launch {
                                    val routes = try {
                                        val array = JSONArray(routesJson)
                                        (0 until array.length()).map { array.getString(it) }
                                    } catch (e: Exception) {
                                        emptyList()
                                    }
                                    selectedPlace = MapPlace(
                                        id = name,
                                        name = name,
                                        type = type,
                                        address = address,
                                        lat = lat,
                                        lng = lng,
                                        routes = routes
                                    )
                                    onHalteClick?.invoke(name)
                                }
                            }

                            @JavascriptInterface
                            fun onMapReady() {
                                coroutineScope.launch {
                                    isMapReady = true
                                    if (isDetailView) {
                                        webViewRef?.evaluateJavascript("window.focusRoute('$selectedRouteCode')", null)
                                    }
                                }
                            }
                        },
                        "AndroidInterface"
                    )

                    loadUrl("file:///android_asset/bandung_map.html")
                    webViewRef = this
                }
            },
            update = { webView ->
                webViewRef = webView
                if (isMapReady && isDetailView) {
                    webView.evaluateJavascript("window.focusRoute('$selectedRouteCode')", null)
                }
            },
            onRelease = { webView ->
                try {
                    webView.stopLoading()
                    webView.clearHistory()
                    webView.removeAllViews()
                    webView.destroy()
                } catch (ignored: Exception) {}
            }
        )

        // Floating Search Bar on Map (with Live Autocomplete)
        if (showSearchBar && !isDetailView) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter)
            ) {
                // Search Input Box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Cari di Peta",
                        tint = Color(0xFF0284C7),
                        modifier = Modifier.size(20.dp)
                    )

                    BasicTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            isSearchFocused = true
                        },
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF0F172A)
                        ),
                        singleLine = true,
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Cari halte, stasiun, atau tempat di Bandung...",
                                    fontSize = 13.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            innerTextField()
                        }
                    )

                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchQuery = ""
                                isSearchFocused = false
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Hapus",
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Autocomplete Dropdown List
                if (searchResults.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .padding(vertical = 4.dp)
                        ) {
                            items(searchResults) { place ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedPlace = place
                                            searchQuery = place.name
                                            isSearchFocused = false
                                            webViewRef?.evaluateJavascript(
                                                "window.flyToLocation(${place.lat}, ${place.lng}, 16, '${place.name.replace("'", "\\'")}')",
                                                null
                                            )
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE0F2FE)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                place.type.contains("Kereta") -> Icons.Default.DirectionsTransit
                                                place.type.contains("Terminal") -> Icons.Default.DirectionsBus
                                                else -> Icons.Default.LocationOn
                                            },
                                            contentDescription = null,
                                            tint = Color(0xFF0284C7),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = place.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                        Text(
                                            text = "${place.type} • ${place.address}",
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }

                                    if (place.routes.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFFF1F5F9))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = place.routes.first(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0284C7)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 0.8.dp)
                            }
                        }
                    }
                }
            }
        }

        // Overlay: Top-Right Fullscreen / Expand Toggle
        if (onExpandToggle != null) {
            IconButton(
                onClick = onExpandToggle,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = if (showSearchBar && !isDetailView) 64.dp else 14.dp, end = 14.dp)
                    .size(38.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = if (isExpanded) "Perkecil Peta" else "Perbesar Peta",
                    tint = Color(0xFF0F172A),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Overlay: Bottom-Left Transit Layer Toggles
        if (showLegend && !isDetailView && selectedPlace == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = controlsBottomPadding)
                    .shadow(4.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.95f))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // TMB Filter
                    LayerToggleItem(
                        color = Color(0xFF0284C7),
                        text = "TMB",
                        isActive = isTmbVisible,
                        onClick = {
                            isTmbVisible = !isTmbVisible
                            webViewRef?.evaluateJavascript("window.toggleLayer('TMB', $isTmbVisible)", null)
                        }
                    )
                    // Angkot / TMP Filter
                    LayerToggleItem(
                        color = Color(0xFF10B981),
                        text = "TMP / Angkot",
                        isActive = isAngkotVisible,
                        onClick = {
                            isAngkotVisible = !isAngkotVisible
                            webViewRef?.evaluateJavascript("window.toggleLayer('ANGKOT', $isAngkotVisible)", null)
                        }
                    )
                    // KRD Railway Filter
                    LayerToggleItem(
                        color = Color(0xFF78350F),
                        text = "KRD Rail",
                        isActive = isKrdVisible,
                        onClick = {
                            isKrdVisible = !isKrdVisible
                            webViewRef?.evaluateJavascript("window.toggleLayer('KRD', $isKrdVisible)", null)
                        }
                    )
                }
            }
        }

        // Overlay: Bottom-Right Controls (Zoom In, Zoom Out, Recenter)
        if (showControls && selectedPlace == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = controlsBottomPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Zoom In
                IconButton(
                    onClick = {
                        webViewRef?.evaluateJavascript("window.zoomIn()", null)
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .shadow(3.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Zoom In",
                        tint = Color(0xFF334155),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Zoom Out
                IconButton(
                    onClick = {
                        webViewRef?.evaluateJavascript("window.zoomOut()", null)
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .shadow(3.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Zoom Out",
                        tint = Color(0xFF334155),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Realtime GPS Location / Recenter FAB
                IconButton(
                    onClick = {
                        if (UserLocationHelper.hasLocationPermission(context)) {
                            UserLocationHelper.fetchCurrentLocation(context) { loc ->
                                webViewRef?.evaluateJavascript(
                                    "window.setUserLocation(${loc.latitude}, ${loc.longitude}, '${loc.areaName}')",
                                    null
                                )
                            }
                        } else {
                            webViewRef?.evaluateJavascript("window.recenterBandung()", null)
                        }
                        selectedPlace = null
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFF0284C7))
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Lokasi Saya",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Bottom Selected Place Modal Card
        AnimatedVisibility(
            visible = selectedPlace != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = controlsBottomPadding)
        ) {
            selectedPlace?.let { place ->
                var selectedTransitRoute by remember(place) {
                    mutableStateOf(place.routes.firstOrNull() ?: "TMB-01")
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Header: Name & Close button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = place.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${place.type} • ${place.address}",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            IconButton(
                                onClick = { selectedPlace = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Tutup",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Available Transit Routes Passing Here
                        Text(
                            text = "Rute transit yang melintas:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(place.routes) { routeName ->
                                val isSelected = selectedTransitRoute.equals(routeName, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Color(0xFF0284C7) else Color(0xFFE0F2FE))
                                        .clickable {
                                            selectedTransitRoute = routeName
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = routeName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else Color(0xFF0369A1)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val targetRoute = selectedTransitRoute.ifBlank { place.routes.firstOrNull() ?: "TMB-01" }
                                    selectedPlace = null
                                    onNavigateToDetail?.invoke(targetRoute)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsBus,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Lihat Rute", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    selectedPlace = null
                                    webViewRef?.evaluateJavascript("window.recenterBandung()", null)
                                },
                                modifier = Modifier.height(40.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(text = "Tutup", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerToggleItem(
    color: Color,
    text: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (isActive) color else Color(0xFFCBD5E1))
        )
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            color = if (isActive) Color(0xFF0F172A) else Color(0xFF94A3B8)
        )
    }
}
