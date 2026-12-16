package com.lalampah.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.data.api.LalampahSyncRepository
import com.lalampah.app.data.repository.TripHistoryRecord
import com.lalampah.app.data.repository.UserProfileRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Filter Mode Rentang Tanggal
 */
enum class HistoryDateMode {
    BULAN_INI,
    HARI_INI,
    TUJUH_HARI,
    SEMUA,
    KALENDER_KUSTOM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripHistoryScreen(
    onBack: () -> Unit,
    onNavigateToDetail: (routeCode: String) -> Unit,
    onNavigateToNotification: () -> Unit = {}
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        LalampahSyncRepository.syncTicketHistory(context)
    }

    val tripHistory by UserProfileRepository.tripHistory.collectAsState()
    val userProfile by UserProfileRepository.userProfile.collectAsState()

    var selectedTab by remember { mutableStateOf("Semua") } // "Semua", "Perjalanan", "Transaksi"

    // State Rentang Tanggal
    var dateMode by remember { mutableStateOf(HistoryDateMode.BULAN_INI) }
    var calendarStartMillis by remember {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        mutableLongStateOf(cal.timeInMillis)
    }
    var calendarEndMillis by remember {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        mutableLongStateOf(cal.timeInMillis)
    }

    // Flag untuk memunculkan Kalender Langsung
    var showCalendarPicker by remember { mutableStateOf(false) }

    // Hitung bounds waktu (start & end millis)
    val (activeStartMillis, activeEndMillis) = remember(dateMode, calendarStartMillis, calendarEndMillis) {
        val cal = Calendar.getInstance()
        when (dateMode) {
            HistoryDateMode.SEMUA -> Pair(null, null)
            HistoryDateMode.HARI_INI -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val s = cal.timeInMillis
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                Pair(s, cal.timeInMillis)
            }
            HistoryDateMode.TUJUH_HARI -> {
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                val e = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, e)
            }
            HistoryDateMode.BULAN_INI -> {
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                val e = cal.timeInMillis
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                Pair(cal.timeInMillis, e)
            }
            HistoryDateMode.KALENDER_KUSTOM -> {
                Pair(calendarStartMillis, calendarEndMillis)
            }
        }
    }

    val dateFormatter = remember { SimpleDateFormat("d MMM yyyy", Locale("id", "ID")) }
    val shortDateFormatter = remember { SimpleDateFormat("d MMM", Locale("id", "ID")) }

    // Label untuk badge pill di dalam card
    val activeBadgeLabel = remember(dateMode, activeStartMillis, activeEndMillis) {
        when (dateMode) {
            HistoryDateMode.BULAN_INI -> "Bulan ini"
            HistoryDateMode.HARI_INI -> "Hari ini"
            HistoryDateMode.TUJUH_HARI -> "7 Hari"
            HistoryDateMode.SEMUA -> "Semua"
            HistoryDateMode.KALENDER_KUSTOM -> {
                val s = shortDateFormatter.format(Date(calendarStartMillis))
                val e = shortDateFormatter.format(Date(calendarEndMillis))
                if (s == e) s else "$s – $e"
            }
        }
    }

    val activePeriodDescription = remember(dateMode, activeStartMillis, activeEndMillis) {
        if (activeStartMillis == null || activeEndMillis == null) {
            "Semua waktu riwayat"
        } else {
            val s = dateFormatter.format(Date(activeStartMillis))
            val e = dateFormatter.format(Date(activeEndMillis))
            if (s == e) "Hari ini: $s" else "$s – $e"
        }
    }

    // Filter list riwayat berdasarkan rentang tanggal
    val dateFilteredRecords = remember(tripHistory, activeStartMillis, activeEndMillis) {
        if (activeStartMillis == null || activeEndMillis == null) {
            tripHistory
        } else {
            tripHistory.filter { record ->
                val recordTime = record.getEffectiveTimestamp()
                recordTime in activeStartMillis..activeEndMillis
            }
        }
    }

    // Filter kategori tab (Semua, Perjalanan, Transaksi)
    val filteredRecords = remember(selectedTab, dateFilteredRecords) {
        when (selectedTab) {
            "Perjalanan" -> dateFilteredRecords.filter { it.category == "Perjalanan" }
            "Transaksi" -> dateFilteredRecords.filter { it.category == "Transaksi" }
            else -> dateFilteredRecords
        }
    }

    // Total perjalanan dinamis sesuai tanggal
    val totalTripsInRange = remember(dateFilteredRecords, dateMode) {
        val count = dateFilteredRecords.count { it.category == "Perjalanan" }
        if (dateMode == HistoryDateMode.SEMUA && count == 0) userProfile.totalTrips else count
    }

    val textDark = Color(0xFF0F172A)
    val textMuted = Color(0xFF64748B)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "RIWAYAT PERJALANAN",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = textDark,
                        letterSpacing = 0.5.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = textDark
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToNotification) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifikasi",
                            tint = textDark
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Subtitle Description
            item {
                Text(
                    text = "Pantau seluruh aktivitas perjalanan dan transaksi Anda di sini.",
                    fontSize = 12.5.sp,
                    color = textMuted,
                    lineHeight = 18.sp
                )
            }

            // TOTAL PERJALANAN BIG BLUE STAT CARD
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF0284C7),
                                    Color(0xFF0052CC)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TOTAL PERJALANAN",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.9f),
                                letterSpacing = 1.sp
                            )

                            // Tombol Pill Kalender: Klik langsung membuka kalender rentang tanggal
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showCalendarPicker = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = "Buka Kalender",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = activeBadgeLabel,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        // Jumlah Total Perjalanan Dinamis Sesuai Kalender / Filter
                        Text(
                            text = "$totalTripsInRange",
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Rute ditempuh",
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )

                            Text(
                                text = activePeriodDescription,
                                fontSize = 11.sp,
                                color = Color(0xFFBAE6FD),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // BARIS PILIHAN RENTANG & TOMBOL KALENDER LANGSUNG
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tombol Kalender Utama: Langsung Buka Kalender
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (dateMode == HistoryDateMode.KALENDER_KUSTOM) Color(0xFF0284C7) else Color(0xFFE0F2FE),
                            border = BorderStroke(
                                width = 1.dp,
                                color = Color(0xFF0284C7)
                            ),
                            shadowElevation = if (dateMode == HistoryDateMode.KALENDER_KUSTOM) 2.dp else 0.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showCalendarPicker = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DateRange,
                                    contentDescription = "Pilih di Kalender",
                                    tint = if (dateMode == HistoryDateMode.KALENDER_KUSTOM) Color.White else Color(0xFF0284C7),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (dateMode == HistoryDateMode.KALENDER_KUSTOM) "Rentang: $activeBadgeLabel" else "Pilih Kalender 📅",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dateMode == HistoryDateMode.KALENDER_KUSTOM) Color.White else Color(0xFF0284C7)
                                )
                            }
                        }

                        // Preset 1: Bulan Ini
                        FilterChipItem(
                            label = "Bulan Ini",
                            isSelected = (dateMode == HistoryDateMode.BULAN_INI),
                            onClick = { dateMode = HistoryDateMode.BULAN_INI }
                        )

                        // Preset 2: Hari Ini
                        FilterChipItem(
                            label = "Hari Ini",
                            isSelected = (dateMode == HistoryDateMode.HARI_INI),
                            onClick = { dateMode = HistoryDateMode.HARI_INI }
                        )

                        // Preset 3: 7 Hari
                        FilterChipItem(
                            label = "7 Hari Terakhir",
                            isSelected = (dateMode == HistoryDateMode.TUJUH_HARI),
                            onClick = { dateMode = HistoryDateMode.TUJUH_HARI }
                        )

                        // Preset 4: Semua Waktu
                        FilterChipItem(
                            label = "Semua Waktu",
                            isSelected = (dateMode == HistoryDateMode.SEMUA),
                            onClick = { dateMode = HistoryDateMode.SEMUA }
                        )
                    }

                    // Bar info aktif ketika kalender kustom aktif dengan tombol reset
                    if (dateMode == HistoryDateMode.KALENDER_KUSTOM) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.EventAvailable,
                                        contentDescription = null,
                                        tint = Color(0xFF0284C7),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Kalender: $activePeriodDescription",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF1E40AF)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Ganti",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0284C7),
                                        modifier = Modifier.clickable { showCalendarPicker = true }
                                    )

                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Reset ke Bulan Ini",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { dateMode = HistoryDateMode.BULAN_INI }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // FILTER TABS (Semua, Perjalanan, Transaksi)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("Semua", "Perjalanan", "Transaksi").forEach { tab ->
                        val isSelected = (selectedTab == tab)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) Color(0xFF0284C7) else Color(0xFFE2E8F0))
                                .clickable { selectedTab = tab }
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFF475569)
                            )
                        }
                    }
                }
            }

            // EMPTY STATE JIKA TIDAK ADA RIWAYAT PADA RENTANG TANGGAL TERSEBUT
            if (filteredRecords.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF1F5F9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EventBusy,
                                    contentDescription = null,
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Text(
                                text = "Tidak Ada Riwayat pada Rentang Ini",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Tidak ditemukan catatan aktivitas $selectedTab pada periode $activePeriodDescription.",
                                fontSize = 12.5.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )

                            Button(
                                onClick = {
                                    dateMode = HistoryDateMode.SEMUA
                                    selectedTab = "Semua"
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF0284C7)
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Tampilkan Semua Riwayat",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            } else {
                // JOURNEY CARDS LIST
                items(filteredRecords) { record ->
                    TripHistoryCardItem(
                        record = record,
                        onDetailClick = { onNavigateToDetail(record.routeCode) }
                    )
                }
            }
        }
    }

    // MODAL DIALOG KALENDER RENTANG TANGGAL (Material 3 DateRangePicker Langsung)
    if (showCalendarPicker) {
        LalampahDateRangePickerDialog(
            initialStartMillis = calendarStartMillis,
            initialEndMillis = calendarEndMillis,
            onDismiss = { showCalendarPicker = false },
            onDateRangeSelected = { start, end ->
                calendarStartMillis = start
                calendarEndMillis = end
                dateMode = HistoryDateMode.KALENDER_KUSTOM
                showCalendarPicker = false
            }
        )
    }
}

/**
 * Chip Item Helper
 */
@Composable
private fun FilterChipItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) Color(0xFF0284C7) else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) Color(0xFF0284C7) else Color(0xFFCBD5E1)
        ),
        shadowElevation = if (isSelected) 2.dp else 0.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else Color(0xFF334155),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/**
 * Dialog Kalender Rentang Tanggal Resmi (Material 3 DateRangePicker)
 * Menampilkan kalender visual bulan penuh dengan seleksi tanggal awal dan akhir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LalampahDateRangePickerDialog(
    initialStartMillis: Long,
    initialEndMillis: Long,
    onDismiss: () -> Unit,
    onDateRangeSelected: (startMillis: Long, endMillis: Long) -> Unit
) {
    // Konversi local millis ke UTC midnight untuk DateRangePickerState
    val utcInitialStart = remember(initialStartMillis) {
        localToUtcMidnight(initialStartMillis)
    }
    val utcInitialEnd = remember(initialEndMillis) {
        localToUtcMidnight(initialEndMillis)
    }

    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = utcInitialStart,
        initialSelectedEndDateMillis = utcInitialEnd
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val rawStart = state.selectedStartDateMillis
                    val rawEnd = state.selectedEndDateMillis ?: rawStart
                    if (rawStart != null && rawEnd != null) {
                        val localStart = utcMidnightToLocalDayBounds(rawStart, isEndOfDay = false)
                        val localEnd = utcMidnightToLocalDayBounds(rawEnd, isEndOfDay = true)
                        onDateRangeSelected(localStart, localEnd)
                    }
                },
                enabled = state.selectedStartDateMillis != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0284C7)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Terapkan",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Batal",
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        colors = DatePickerDefaults.colors(
            containerColor = Color.White
        )
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(
                    text = "RENTANG TANGGAL PERJALANAN",
                    modifier = Modifier.padding(start = 24.dp, top = 20.dp, end = 24.dp),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0284C7),
                    letterSpacing = 0.8.sp
                )
            },
            headline = {
                DateRangePickerDefaults.DateRangePickerHeadline(
                    selectedStartDateMillis = state.selectedStartDateMillis,
                    selectedEndDateMillis = state.selectedEndDateMillis,
                    displayMode = state.displayMode,
                    dateFormatter = remember { DatePickerDefaults.dateFormatter() },
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
                )
            },
            showModeToggle = false,
            modifier = Modifier.weight(1f),
            colors = DatePickerDefaults.colors(
                containerColor = Color.White,
                selectedDayContainerColor = Color(0xFF0284C7),
                selectedDayContentColor = Color.White,
                dayInSelectionRangeContainerColor = Color(0xFFE0F2FE),
                dayInSelectionRangeContentColor = Color(0xFF0284C7),
                todayDateBorderColor = Color(0xFF0284C7),
                todayContentColor = Color(0xFF0284C7)
            )
        )
    }
}

/**
 * Konversi waktu lokal ke UTC Midnight (karena DateRangePicker Compose bekerja di UTC)
 */
private fun localToUtcMidnight(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
    }
    return utcCal.timeInMillis
}

/**
 * Konversi UTC Midnight kembali ke waktu lokal awal/akhir hari
 */
private fun utcMidnightToLocalDayBounds(utcMidnightMillis: Long, isEndOfDay: Boolean): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMidnightMillis
    }
    val localCal = Calendar.getInstance().apply {
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH)
        )
        if (isEndOfDay) {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        } else {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    return localCal.timeInMillis
}

@Composable
private fun TripHistoryCardItem(
    record: TripHistoryRecord,
    onDetailClick: () -> Unit
) {
    val textDark = Color(0xFF0F172A)
    val textMuted = Color(0xFF64748B)

    val (offOrigin, offDest) = remember(record.routeCode) {
        val code = record.routeCode.uppercase()
        when {
            code.startsWith("TMB-01") -> "Terminal Cibiru" to "Terminal Elang"
            code.startsWith("TMB-02") -> "Terminal Cicaheum" to "Cibeureum"
            code.startsWith("TMP-04D") -> "Terminal Leuwipanjang" to "Dago Atas"
            code.startsWith("TMP-02D") -> "IKEA KBP" to "Alun-Alun Bandung"
            code.startsWith("TMB-05") -> "Terminal Antapani" to "Stasiun Hall Bandung"
            code.startsWith("DAMRI") -> "Terminal Cicaheum" to "Terminal Leuwipanjang"
            else -> "Terminal Cibiru" to "Terminal Elang"
        }
    }

    val displayOrigin = if (record.origin.isBlank() || 
        record.origin.contains("Asal", ignoreCase = true) || 
        record.origin.contains("Keberangkatan", ignoreCase = true) || 
        record.origin.contains("Pemberangkatan", ignoreCase = true)) {
        offOrigin
    } else {
        record.origin.replace("+", " ").trim()
    }

    val displayDestination = if (record.destination.isBlank() || 
        record.destination.contains("Tujuan", ignoreCase = true) || 
        record.destination.contains("Terminus", ignoreCase = true)) {
        offDest
    } else {
        record.destination.replace("+", " ").trim()
    }

    val (iconBgColor, iconTint, icon) = when (record.iconType) {
        "ANGKOT" -> Triple(Color(0xFFDCFCE7), Color(0xFF16A34A), Icons.Outlined.AirportShuttle)
        "METRO" -> Triple(Color(0xFFFFEDD5), Color(0xFFEA580C), Icons.Outlined.DirectionsTransit)
        else -> Triple(Color(0xFFE0F2FE), Color(0xFF0284C7), Icons.Outlined.DirectionsBus)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Icon + Title + Time + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.serviceName,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textDark
                    )
                    Text(
                        text = record.dateTime,
                        fontSize = 10.5.sp,
                        color = textMuted
                    )
                }

                val (badgeBg, badgeText) = when {
                    record.status.contains("TRANSIT", ignoreCase = true) || record.status.contains("BEBAS", ignoreCase = true) ->
                        Pair(Color(0xFFDCFCE7), Color(0xFF16A34A))
                    record.status.contains("AKTIF", ignoreCase = true) ->
                        Pair(Color(0xFFE0F2FE), Color(0xFF0284C7))
                    else ->
                        Pair(Color(0xFFDCFCE7), Color(0xFF16A34A))
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = record.status,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Route Visualization (Origin -> Line -> Destination) & Duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Route Nodes Line
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.height(44.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0284C7))
                        )
                        Canvas(
                            modifier = Modifier
                                .width(1.5.dp)
                                .weight(1f)
                        ) {
                            drawLine(
                                color = Color(0xFFCBD5E1),
                                start = Offset(0f, 0f),
                                end = Offset(0f, size.height),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFB45309))
                        )
                    }

                    Column(
                        modifier = Modifier.height(48.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = displayOrigin,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayDestination,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Duration Section
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Durasi",
                        fontSize = 10.sp,
                        color = textMuted
                    )
                    Text(
                        text = record.duration,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(8.dp))

            // Footer link: "Detail >"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDetailClick() }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Detail >",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0284C7)
                )
            }
        }
    }
}
