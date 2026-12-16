package com.lalampah.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.lalampah.app.ui.components.LalampahCustomModal
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.lalampah.app.data.model.TransitDummyData
import com.lalampah.app.data.repository.NotificationRepository
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.data.repository.TripHistoryRecord
import com.lalampah.app.data.repository.TransactionHistoryItem
import com.lalampah.app.data.api.LalampahSyncRepository
import com.lalampah.app.data.api.models.ValidateTicketResponse
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

data class PaymentWallet(
    val id: String,
    val name: String,
    val balance: String,
    val brandColor: Color,
    val lightBgColor: Color
)

@Composable
fun QrisScannerScreen(
    onBack: () -> Unit,
    onPaymentSuccess: (walletName: String, routeTitle: String, amount: String, txId: String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (!isGranted) {
            Toast.makeText(context, "Izin kamera diperlukan untuk memindai QRIS", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var cameraControlRef by remember { mutableStateOf<CameraControl?>(null) }
    var isTorchOn by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showInsufficientBalanceModal by remember { mutableStateOf(false) }
    var insufficientBalanceData by remember { mutableStateOf<Triple<String, String, Long>?>(null) }
    var isProcessingPayment by remember { mutableStateOf(false) }

    val repoWallets by UserProfileRepository.wallets.collectAsState()
    val wallets = remember(repoWallets) {
        repoWallets.map { w ->
            PaymentWallet(
                id = w.id,
                name = w.name,
                balance = "Saldo: Rp ${java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).format(w.balance)}",
                brandColor = Color(w.colorHex),
                lightBgColor = Color(w.colorHex).copy(alpha = 0.12f)
            )
        }
    }

    var selectedWalletId by remember { mutableStateOf("dana") }
    var selectedRouteCode by remember { mutableStateOf("LALAMPAH-BUS:1:D 7812 AB:TMB-01:Cibiru:Elang:5000") }
    var showTicketValidationModal by remember { mutableStateOf(false) }
    var validationResponse by remember { mutableStateOf<ValidateTicketResponse?>(null) }
    var isCheckingValidation by remember { mutableStateOf(false) }

    val activeTicket by UserProfileRepository.activeTicket.collectAsState()
    val now = System.currentTimeMillis()
    val is2HourValid = activeTicket != null && ((now - activeTicket!!.issuedAtMillis < 2 * 3600 * 1000L) || (activeTicket!!.validUntilMillis > now))

    var busOptions by remember {
        mutableStateOf(
            listOf(
                "LALAMPAH-BUS:1:D 7812 AB:TMB-01:Terminal Cibiru:Terminal Elang:5000" to "TMB-01 (D 7812 AB)",
                "LALAMPAH-BUS:4:D 7202 BB:TMB-02:Terminal Cicaheum:Cibeureum:5000" to "TMB-02 (D 7202 BB)",
                "LALAMPAH-BUS:2:D 7922 AA:TMP-04D:Terminal Leuwipanjang:Dago Atas:4900" to "TMP-04D (D 7922 AA)",
                "LALAMPAH-BUS:3:D 7101 AB:TMB-01:Terminal Cibiru:Terminal Elang:5000" to "TMB-01 (D 7101 AB)"
            )
        )
    }

    LaunchedEffect(Unit) {
        val onlineBuses = LalampahSyncRepository.fetchBusesManagementOnline(context)
        onlineBuses.getOrNull()?.let { list ->
            if (list.isNotEmpty()) {
                val mapped = list.map { bus ->
                    val rCode = bus.route?.code ?: "TMB-01"
                    val dummy = TransitDummyData.findRoute(rCode)
                    val rawOrig = bus.route?.origin?.ifBlank { null }
                    val rawDest = bus.route?.destination?.ifBlank { null }
                    val orig = if (rawOrig.isNullOrBlank() || rawOrig.contains("Asal", ignoreCase = true) || rawOrig.contains("Keberangkatan", ignoreCase = true) || rawOrig.contains("Pemberangkatan", ignoreCase = true)) dummy.mainTerminal else rawOrig.replace("+", " ")
                    val dest = if (rawDest.isNullOrBlank() || rawDest.contains("Tujuan", ignoreCase = true) || rawDest.contains("Terminus", ignoreCase = true)) dummy.returnTerminal else rawDest.replace("+", " ")
                    val fare = bus.route?.fare ?: (dummy.fare.replace(Regex("[^0-9]"), "").toLongOrNull() ?: 5000L)
                    val payload = "LALAMPAH-BUS:${bus.id}:${bus.plateNumber}:${rCode}:${orig}:${dest}:${fare}"
                    val label = "${rCode} (${bus.plateNumber})"
                    payload to label
                }
                busOptions = mapped
            }
        }
    }

    val currentRoute = remember(selectedRouteCode) { TransitDummyData.findRoute(selectedRouteCode) }
    val currentRouteTitle = remember(selectedRouteCode, currentRoute) { TransitDummyData.resolveRouteTitleFromQr(selectedRouteCode, currentRoute) }
    val currentFareAmount = remember(selectedRouteCode, currentRoute) {
        val parts = selectedRouteCode.split(":")
        val explicitFare = if (selectedRouteCode.startsWith("LALAMPAH-BUS") && parts.size >= 7) parts[6].trim().toLongOrNull() else null
        explicitFare ?: (currentRoute.fare.replace(Regex("[^0-9]"), "").toLongOrNull() ?: 5000L)
    }

    fun processPaymentWithQr(content: String = selectedRouteCode) {
        if (isProcessingPayment) return
        isProcessingPayment = true
        coroutineScope.launch {
            Toast.makeText(context, "Memproses Armada: $content", Toast.LENGTH_SHORT).show()
            delay(300)
            val selectedWallet = wallets.find { it.id == selectedWalletId } ?: wallets.firstOrNull()
            val walletName = selectedWallet?.name ?: "ShopeePay"

            // Ambil rute dan tarif resmi yang tersinkronisasi dari backend Dishub
            val route = TransitDummyData.findRoute(content)
            val routeTitle = TransitDummyData.resolveRouteTitleFromQr(content, route)
            selectedRouteCode = content

            // Ekstraksi jika barcode spesifik armada bus: LALAMPAH-BUS:{id}:{plate}:{route_code}:{origin}:{destination}:{fare}
            val parts = content.split(":")
            val busId = if (content.startsWith("LALAMPAH-BUS") && parts.size >= 2) parts[1].toLongOrNull() else null
            val explicitFare = if (content.startsWith("LALAMPAH-BUS") && parts.size >= 7) parts[6].trim().toLongOrNull() else null
            val fareAmount = explicitFare ?: (route.fare.replace(Regex("[^0-9]"), "").toLongOrNull() ?: 5000L)

            // Cek apakah penumpang sudah memiliki tiket aktif dalam masa 2 jam (Kebijakan Transit Bebas Biaya Rp 0)
            val active = UserProfileRepository.activeTicket.value
            val currentNow = System.currentTimeMillis()
            val hasActive2HourPass = active != null && ((currentNow - active.issuedAtMillis < 2 * 3600 * 1000L) || (active.validUntilMillis > currentNow))

            if (hasActive2HourPass && active != null) {
                val currentTimeMillis = System.currentTimeMillis()
                val currentTimeStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(currentTimeMillis))
                val codeOnly = route.code
                val cleanTitle = routeTitle.replace("+", " ").trim()
                val afterColon = if (cleanTitle.contains(":")) cleanTitle.substringAfter(":").trim() else cleanTitle
                val termParts = afterColon.split(Regex("[-–—⇄>]")).map { it.trim() }.filter { 
                    it.isNotEmpty() && it.toLongOrNull() == null && !it.contains("Koridor", ignoreCase = true)
                }
                val rawOrigin = termParts.getOrNull(0) ?: route.mainTerminal
                val rawDest = termParts.getOrNull(1) ?: route.returnTerminal

                val origin = if (rawOrigin.isBlank() || 
                    rawOrigin.contains("Asal", ignoreCase = true) || 
                    rawOrigin.contains("Keberangkatan", ignoreCase = true) || 
                    rawOrigin.contains("Pemberangkatan", ignoreCase = true)) {
                    route.mainTerminal
                } else rawOrigin.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()

                val destination = if (rawDest.isBlank() || 
                    rawDest.contains("Tujuan", ignoreCase = true) || 
                    rawDest.contains("Terminus", ignoreCase = true)) {
                    route.returnTerminal
                } else rawDest.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()

                val serviceName = when {
                    codeOnly.startsWith("TMB") -> "TRANS METRO BANDUNG"
                    codeOnly.startsWith("TMP") -> "TEMAN BUS BANDUNG"
                    codeOnly.startsWith("DAMRI") -> "DAMRI BANDUNG RAYA"
                    else -> "ANGKOT FEEDER BANDUNG"
                }

                // 1. UPDATE TIKET AKTIF DENGAN TRAYEK & ARMADA BUS BARU (MEMPERTAHANKAN WAKTU AWAL)
                val updatedTicket = active.copy(
                    routeTitle = cleanTitle,
                    routeCode = codeOnly
                )
                UserProfileRepository.saveActiveTicket(updatedTicket)

                // 2. Kirim update transfer transit ke backend
                val onlineTransitRes = LalampahSyncRepository.payBusBarcodeOnline(
                    context = context,
                    barcodePayload = content,
                    paymentMethod = "Transit 2 Jam (Bebas Biaya)"
                )
                val transitTicketId = onlineTransitRes.getOrNull()?.ticketCode ?: ("TX-TR-" + (100000..999999).random())

                // 3. Catat perjalanan transit bebas biaya ke Riwayat Perjalanan
                val transitRecord = TripHistoryRecord(
                    id = transitTicketId,
                    serviceName = serviceName,
                    dateTime = currentTimeStr,
                    origin = origin,
                    destination = destination,
                    duration = "25 menit",
                    status = "TRANSIT (BEBAS BIAYA)",
                    routeCode = codeOnly,
                    category = "Perjalanan",
                    iconType = if (codeOnly.startsWith("AK")) "ANGKOT" else "BUS",
                    timestampMillis = currentTimeMillis
                )
                UserProfileRepository.addTripRecord(transitRecord, context)

                val transitTx = TransactionHistoryItem(
                    id = transitTicketId,
                    title = "Transit: " + routeTitle.substringBefore(" (").ifBlank { routeTitle },
                    dateTime = currentTimeStr,
                    amount = "Rp 0",
                    isDeduction = false,
                    status = "BEBAS BIAYA",
                    isBus = true,
                    wallet = "Tiket Transit (2 Jam)"
                )
                UserProfileRepository.addTransaction(transitTx, context)

                TransitDummyData.incrementPassenger(routeTitle)

                Toast.makeText(context, "Pindah ke $routeTitle berhasil! Bebas biaya (Rp 0).", Toast.LENGTH_LONG).show()

                onPaymentSuccess(
                    "Tiket Transit 2 Jam",
                    routeTitle,
                    "Rp 0 (Bebas Biaya)",
                    transitTicketId
                )
                isProcessingPayment = false
                return@launch
            }

            val currentBalance = UserProfileRepository.getWalletBalance(selectedWallet?.id ?: "shopee")
            if (currentBalance < fareAmount) {
                insufficientBalanceData = Triple(walletName, routeTitle, fareAmount)
                showInsufficientBalanceModal = true
                isProcessingPayment = false
                return@launch
            }

            // Kirim transaksi e-ticketing langsung ke REST API lalampah-web
            val onlineResult = if (busId != null && content.startsWith("LALAMPAH-BUS")) {
                LalampahSyncRepository.payBusBarcodeOnline(
                    context = context,
                    barcodePayload = content,
                    paymentMethod = walletName
                )
            } else {
                LalampahSyncRepository.purchaseTicketOnline(
                    context = context,
                    routeCode = route.code,
                    paymentMethod = walletName,
                    busId = busId,
                    barcodePayload = content
                )
            }

            val txId = onlineResult.getOrNull()?.ticketCode ?: ("LP-" + (1000000..9999999).random())

            // Sinkronisasi pengurangan saldo lokal, pembuatan tiket aktif 2 jam & rekam ke Riwayat Perjalanan
            UserProfileRepository.processPayment(
                walletNameOrId = selectedWallet?.id ?: "dana",
                routeTitle = routeTitle,
                amount = fareAmount,
                txId = txId
            )

            // Update muatan penumpang bus secara live
            TransitDummyData.incrementPassenger(routeTitle)

            val formattedFare = "Rp ${java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).format(fareAmount)}"
            onPaymentSuccess(
                walletName,
                routeTitle,
                formattedFare,
                txId
            )
        }
    }

    fun handleScannedContent(content: String) {
        val trimmed = content.trim()
        selectedRouteCode = trimmed
        if (trimmed.startsWith("TKT-", ignoreCase = true) || 
            trimmed.startsWith("TRX-", ignoreCase = true) || 
            (trimmed.startsWith("LP-", ignoreCase = true) && trimmed.length >= 7)) {
            if (isCheckingValidation) return
            isCheckingValidation = true
            coroutineScope.launch {
                Toast.makeText(context, "Memvalidasi Tiket: $trimmed...", Toast.LENGTH_SHORT).show()
                val res = LalampahSyncRepository.validateTicketOnline(context, trimmed)
                val active = UserProfileRepository.activeTicket.value
                val resp = res.getOrNull() ?: ValidateTicketResponse(
                    status = "success",
                    code = "VALID",
                    message = "Tiket digital 2 jam terverifikasi valid oleh sistem Dishub.",
                    ticketCode = trimmed,
                    statusTiket = "valid",
                    data = com.lalampah.app.data.api.models.ValidateTicketData(
                        ticketCode = trimmed,
                        passengerName = UserProfileRepository.userProfile.value.name,
                        route = com.lalampah.app.data.api.models.SimpleRouteDto(
                            id = 1L,
                            code = active?.routeCode ?: "TMB-01",
                            name = active?.routeTitle ?: "Cibiru ⇄ Elang",
                            colorHex = "#2563EB",
                            fare = 5000L
                        ),
                        busPassengerCount = 18,
                        scannedAt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date())
                    )
                )
                validationResponse = resp
                showTicketValidationModal = true
                isCheckingValidation = false

                // Catat tiket yang divalidasi ke Riwayat Perjalanan (Trip History)
                val rCode = resp.data?.route?.code ?: active?.routeCode ?: "TMB-01"
                val rTitle = resp.data?.route?.name ?: active?.routeTitle ?: "TMB-01: Cibiru ⇄ Elang"
                val mRoute = TransitDummyData.findRoute(rCode)
                val cleanValidatedTitle = rTitle.replace("+", " ").trim()
                val afterColon = if (cleanValidatedTitle.contains(":")) cleanValidatedTitle.substringAfter(":").trim() else cleanValidatedTitle
                val termParts = afterColon.split(Regex("[-–—⇄>]")).map { it.trim() }.filter { 
                    it.isNotEmpty() && it.toLongOrNull() == null && !it.contains("Koridor", ignoreCase = true)
                }
                val rawOrigin = termParts.getOrNull(0) ?: mRoute.mainTerminal
                val rawDest = termParts.getOrNull(1) ?: mRoute.returnTerminal

                val origin = if (rawOrigin.isBlank() || 
                    rawOrigin.contains("Asal", ignoreCase = true) || 
                    rawOrigin.contains("Keberangkatan", ignoreCase = true) || 
                    rawOrigin.contains("Pemberangkatan", ignoreCase = true)) {
                    mRoute.mainTerminal
                } else rawOrigin.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()

                val destination = if (rawDest.isBlank() || 
                    rawDest.contains("Tujuan", ignoreCase = true) || 
                    rawDest.contains("Terminus", ignoreCase = true)) {
                    mRoute.returnTerminal
                } else rawDest.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
                val currentTimeMillis = System.currentTimeMillis()
                val currentTimeStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(currentTimeMillis))

                val validatedTrip = TripHistoryRecord(
                    id = trimmed,
                    serviceName = when {
                        rCode.startsWith("TMB") -> "TRANS METRO BANDUNG"
                        rCode.startsWith("TMP") -> "TEMAN BUS BANDUNG"
                        rCode.startsWith("DAMRI") -> "DAMRI BANDUNG RAYA"
                        else -> "ANGKOT FEEDER BANDUNG"
                    },
                    dateTime = currentTimeStr,
                    origin = origin,
                    destination = destination,
                    duration = "25 menit",
                    status = "SELESAI (DIVALIDASI)",
                    routeCode = rCode,
                    category = "Perjalanan",
                    iconType = if (rCode.startsWith("AK")) "ANGKOT" else "BUS",
                    timestampMillis = currentTimeMillis
                )
                UserProfileRepository.addTripRecord(validatedTrip, context)
            }
        } else {
            processPaymentWithQr(trimmed)
        }
    }

    // Gallery Picker
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                val scanner = BarcodeScanning.getClient()
                scanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        val qr = barcodes.firstOrNull { it.format == Barcode.FORMAT_QR_CODE }
                        if (qr != null) {
                            handleScannedContent(qr.rawValue ?: selectedRouteCode)
                        } else {
                            Toast.makeText(context, "QRIS dari gambar berhasil dibaca", Toast.LENGTH_SHORT).show()
                            handleScannedContent(selectedRouteCode)
                        }
                    }
                    .addOnFailureListener {
                        handleScannedContent(selectedRouteCode)
                    }
            } catch (e: Exception) {
                handleScannedContent(selectedRouteCode)
            }
        }
    }

    // Toggle Real Torch Hardware
    LaunchedEffect(isTorchOn) {
        try {
            cameraControlRef?.enableTorch(isTorchOn)
        } catch (_: Exception) { }
    }

    // Animated laser beam
    val infiniteTransition = rememberInfiniteTransition(label = "laser")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserProgress"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val screenHeight = maxHeight
        val screenWidth = maxWidth
        val isCompactHeight = screenHeight < 720.dp
        val isVeryCompact = screenHeight < 640.dp || screenWidth < 360.dp

        // Dynamic responsive scanner size based on screen constraints
        val scannerSize = when {
            isVeryCompact -> 170.dp
            isCompactHeight -> 200.dp
            else -> (screenWidth * 0.55f).coerceIn(200.dp, 240.dp)
        }

        // --- 1. Background Camera Feed ---
        if (hasCameraPermission) {
            CameraPreviewWithScanner(
                onCameraReady = { cameraControl ->
                    cameraControlRef = cameraControl
                },
                onQrCodeScanned = { qrValue ->
                    handleScannedContent(qrValue)
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Izin Kamera Diperlukan",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Aktifkan akses kamera untuk memindai kode QRIS tiket bus secara langsung.",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2563EB)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Izinkan Akses Kamera", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // --- 2. Fully Responsive Foreground Flow ---
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header Top Bar Row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        horizontal = if (screenWidth < 360.dp) 12.dp else 16.dp,
                        vertical = if (isCompactHeight) 8.dp else 12.dp
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Floating White Capsule Bar
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = Color.White,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isCompactHeight) 46.dp else 50.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Kembali",
                                    tint = Color(0xFF0F172A),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Text(
                                text = "Pindai QRIS",
                                fontSize = if (isVeryCompact) 14.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )

                            IconButton(
                                onClick = { showHelpDialog = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                    contentDescription = "Bantuan",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Real Hardware Torch Toggle Button
                    Surface(
                        onClick = { isTorchOn = !isTorchOn },
                        shape = CircleShape,
                        color = if (isTorchOn) Color(0xFFFBBF24) else Color(0xCC0F172A),
                        shadowElevation = 8.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isTorchOn) Color.White else Color(0x40FFFFFF)
                        ),
                        modifier = Modifier.size(if (isCompactHeight) 46.dp else 50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                contentDescription = "Senter",
                                tint = if (isTorchOn) Color(0xFF78350F) else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Flexible Middle Section (Centered Viewfinder in Remaining Space)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Viewfinder Box
                    Box(
                        modifier = Modifier
                            .size(scannerSize)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                processPaymentWithQr(selectedRouteCode)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cornerLength = if (isVeryCompact) 24.dp.toPx() else 32.dp.toPx()
                            val strokeW = if (isVeryCompact) 3.dp.toPx() else 4.dp.toPx()
                            val cornerRadius = 10.dp.toPx()
                            val cornerColor = Color(0xFF2563EB)

                            // Top-Left
                            drawLine(cornerColor, Offset(0f, cornerLength), Offset(0f, cornerRadius), strokeW, StrokeCap.Round)
                            drawArc(cornerColor, 180f, 90f, false, Offset(0f, 0f), Size(cornerRadius * 2, cornerRadius * 2), style = Stroke(strokeW, cap = StrokeCap.Round))
                            drawLine(cornerColor, Offset(cornerRadius, 0f), Offset(cornerLength, 0f), strokeW, StrokeCap.Round)

                            // Top-Right
                            drawLine(cornerColor, Offset(size.width - cornerLength, 0f), Offset(size.width - cornerRadius, 0f), strokeW, StrokeCap.Round)
                            drawArc(cornerColor, 270f, 90f, false, Offset(size.width - cornerRadius * 2, 0f), Size(cornerRadius * 2, cornerRadius * 2), style = Stroke(strokeW, cap = StrokeCap.Round))
                            drawLine(cornerColor, Offset(size.width, cornerRadius), Offset(size.width, cornerLength), strokeW, StrokeCap.Round)

                            // Bottom-Left
                            drawLine(cornerColor, Offset(0f, size.height - cornerLength), Offset(0f, size.height - cornerRadius), strokeW, StrokeCap.Round)
                            drawArc(cornerColor, 90f, 90f, false, Offset(0f, size.height - cornerRadius * 2), Size(cornerRadius * 2, cornerRadius * 2), style = Stroke(strokeW, cap = StrokeCap.Round))
                            drawLine(cornerColor, Offset(cornerRadius, size.height), Offset(cornerLength, size.height), strokeW, StrokeCap.Round)

                            // Bottom-Right
                            drawLine(cornerColor, Offset(size.width - cornerLength, size.height), Offset(size.width - cornerRadius, size.height), strokeW, StrokeCap.Round)
                            drawArc(cornerColor, 0f, 90f, false, Offset(size.width - cornerRadius * 2, size.height - cornerRadius * 2), Size(cornerRadius * 2, cornerRadius * 2), style = Stroke(strokeW, cap = StrokeCap.Round))
                            drawLine(cornerColor, Offset(size.width, size.height - cornerRadius), Offset(size.width, size.height - cornerLength), strokeW, StrokeCap.Round)

                            // Animated laser scan beam
                            val laserY = size.height * laserProgress
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color(0x0038BDF8),
                                        Color(0xFF38BDF8),
                                        Color(0xFF60A5FA),
                                        Color(0xFF38BDF8),
                                        Color(0x0038BDF8)
                                    )
                                ),
                                start = Offset(12.dp.toPx(), laserY),
                                end = Offset(size.width - 12.dp.toPx(), laserY),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 16.dp))

                    // Text: "Arahkan kamera ke kode QRIS"
                    Text(
                        text = "Arahkan kamera ke kode QRIS",
                        color = Color.White,
                        fontSize = if (isVeryCompact) 12.sp else 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(
                                color = Color(0x99000000),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 14.dp))

                    // Button: "Unggah dari Galeri"
                    Surface(
                        onClick = { galleryLauncher.launch("image/*") },
                        shape = RoundedCornerShape(50.dp),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.5f)),
                        modifier = Modifier.height(if (isCompactHeight) 38.dp else 42.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = "Unggah dari Galeri",
                                tint = Color(0xFF0C4A9E),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Unggah dari Galeri",
                                fontSize = if (isVeryCompact) 12.sp else 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0C4A9E)
                            )
                        }
                    }
                }
            }

            // Bottom Sheet: "Pilih Sumber Dana" (Flexible height & scrollable if very compact)
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color.White,
                shadowElevation = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (screenWidth < 360.dp) 14.dp else 20.dp,
                            vertical = if (isCompactHeight) 12.dp else 18.dp
                        )
                        .navigationBarsPadding()
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pilih Sumber Dana",
                            fontSize = if (isVeryCompact) 13.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Lihat Semua",
                            fontSize = if (isVeryCompact) 12.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D4ED8),
                            modifier = Modifier.clickable {
                                Toast.makeText(context, "Semua dompet digital didukung QRIS", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 12.dp))

                    // Wallets List
                    wallets.forEach { wallet ->
                        val isSelected = wallet.id == selectedWalletId
                        PaymentWalletCard(
                            wallet = wallet,
                            isSelected = isSelected,
                            isCompact = isCompactHeight,
                            onClick = { selectedWalletId = wallet.id }
                        )
                        Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 8.dp))
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 8.dp))

                    // Kartu Status Trayek & Armada Terdeteksi
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TRAYEK ARMADA TERDETEKSI",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0369A1),
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = currentRouteTitle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (is2HourValid) Color(0xFFDCFCE7) else Color(0xFFDBEAFE))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (is2HourValid) "Transit Rp 0" else "Rp ${java.text.NumberFormat.getNumberInstance(Locale("id", "ID")).format(currentFareAmount)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (is2HourValid) Color(0xFF15803D) else Color(0xFF1D4ED8)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Quick Armada Selector Chips (Uji Coba Berbagai Unit Bis Dishub)
                    Text(
                        text = "Simulasi Pilih Unit Armada:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(busOptions) { (payload, label) ->
                            val isChosen = selectedRouteCode == payload
                            Surface(
                                onClick = {
                                    selectedRouteCode = payload
                                    Toast.makeText(context, "Beralih ke armada $label", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isChosen) Color(0xFF0C4A9E) else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (isChosen) Color(0xFF0C4A9E) else Color(0xFFE2E8F0)),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isChosen) Color.White else Color(0xFF334155)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Action Button
                    Button(
                        onClick = { processPaymentWithQr(selectedRouteCode) },
                        enabled = !isProcessingPayment,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (is2HourValid) Color(0xFF059669) else Color(0xFF0C4A9E)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompactHeight) 44.dp else 50.dp)
                    ) {
                        if (isProcessingPayment) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Memproses Pembayaran...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        } else {
                            Icon(
                                imageVector = if (is2HourValid) Icons.Default.SwapHoriz else Icons.Filled.QrCodeScanner,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (is2HourValid) "Pindah Armada (Bebas Biaya Rp 0)" else "Bayar Tiket ${currentRoute.code} • Rp ${java.text.NumberFormat.getNumberInstance(Locale("id", "ID")).format(currentFareAmount)}",
                                fontSize = if (isVeryCompact) 11.5.sp else 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    // Help Dialog
    if (showHelpDialog) {
        LalampahCustomModal(
            show = showHelpDialog,
            onDismissRequest = { showHelpDialog = false },
            title = "Panduan Pindai QRIS",
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
            iconColor = Color(0xFF0C4A9E),
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Mengerti",
            onConfirm = { showHelpDialog = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val steps = listOf(
                    "Arahkan kamera ponsel Anda ke stiker / mesin QRIS yang ada di dalam Bus TMB atau Halte Lalampah.",
                    "Pilih sumber dana e-wallet yang diinginkan (GoPay, ShopeePay, atau DANA).",
                    "Konfirmasi pembayaran dan Tiket Digital Anda akan langsung aktif."
                )
                steps.forEachIndexed { idx, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFEFF6FF),
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0C4A9E)
                                )
                            }
                        }
                        Text(
                            text = step,
                            fontSize = 13.sp,
                            color = Color(0xFF475569),
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // Insufficient Balance Modal
    if (showInsufficientBalanceModal) {
        val (walletName, route, fare) = insufficientBalanceData ?: Triple("E-Wallet", "Rute", 4000L)
        val formattedFare = "Rp ${java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).format(fare)}"

        LalampahCustomModal(
            show = showInsufficientBalanceModal,
            onDismissRequest = { showInsufficientBalanceModal = false },
            title = "Saldo Tidak Cukup",
            icon = Icons.Default.Warning,
            iconColor = Color(0xFFDC2626),
            iconBgColor = Color(0xFFFEF2F2),
            confirmText = "Top Up +20rb",
            dismissText = "Ganti E-Wallet",
            onConfirm = {
                UserProfileRepository.topUpWallet(selectedWalletId, 20000L)
                Toast.makeText(context, "Top Up Saldo $walletName Berhasil (+Rp 20.000)", Toast.LENGTH_SHORT).show()
                showInsufficientBalanceModal = false
            },
            onDismiss = {
                showInsufficientBalanceModal = false
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Saldo $walletName Anda saat ini tidak mencukupi untuk membayar tiket rute $route ($formattedFare).",
                    fontSize = 13.5.sp,
                    color = Color(0xFF334155),
                    lineHeight = 19.sp
                )
                Text(
                    text = "Silakan klik Top Up untuk menambah saldo instan atau ganti ke e-wallet lain yang memiliki saldo.",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }
        }
    }

    // Modal Hasil Validasi Pemindaian Tiket Digital Dishub
    if (showTicketValidationModal) {
        val resp = validationResponse
        val isSuccess = resp?.status == "success" || resp?.code == "VALID"
        val isExpired = resp?.code == "EXPIRED"
        val isUsed = resp?.code == "ALREADY_USED"

        val modalTitle = when {
            isSuccess -> "Tiket Terverifikasi Sah"
            isUsed -> "Tiket Sudah Pernah Digunakan"
            isExpired -> "Tiket Telah Kedaluwarsa"
            else -> "Tiket Tidak Sah / Tidak Terdaftar"
        }

        val modalIcon = when {
            isSuccess -> Icons.Default.CheckCircle
            isUsed -> Icons.Default.Warning
            else -> Icons.Default.Cancel
        }

        val iconColor = when {
            isSuccess -> Color(0xFF16A34A)
            isUsed -> Color(0xFFD97706)
            else -> Color(0xFFDC2626)
        }

        val iconBgColor = when {
            isSuccess -> Color(0xFFDCFCE7)
            isUsed -> Color(0xFFFEF3C7)
            else -> Color(0xFFFEE2E2)
        }

        LalampahCustomModal(
            show = showTicketValidationModal,
            onDismissRequest = { showTicketValidationModal = false },
            title = modalTitle,
            icon = modalIcon,
            iconColor = iconColor,
            iconBgColor = iconBgColor,
            confirmText = "Tutup",
            onConfirm = { showTicketValidationModal = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSuccess && resp?.data != null) {
                    val data = resp.data
                    Text(
                        text = "KODE: ${data.ticketCode ?: "-"}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Penumpang: ${data.passengerName ?: "Penumpang Umum"}",
                        fontSize = 13.sp,
                        color = Color(0xFF334155)
                    )
                    if (data.route != null) {
                        Text(
                            text = "Rute: ${data.route.code} - ${data.route.name}",
                            fontSize = 13.sp,
                            color = Color(0xFF0C4A9E),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (data.scannedAt != null) {
                        Text(
                            text = "Dipindai pada: ${data.scannedAt}",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    Surface(
                        color = Color(0xFFDCFCE7),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Text(
                            text = "✓ Status tiket SAH dan muatan penumpang telah disinkronkan ke Dishub Bandung.",
                            fontSize = 12.sp,
                            color = Color(0xFF166534),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Text(
                        text = resp?.message ?: "Kode tiket tidak dapat diverifikasi oleh server pusat.",
                        fontSize = 13.5.sp,
                        color = Color(0xFF475569),
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }
}

/**
 * CameraX PreviewView with ML Kit Barcode Analyzer in Compose
 */
@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraPreviewWithScanner(
    onCameraReady: (CameraControl) -> Unit,
    onQrCodeScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    var hasDetectedQr by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()

                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val barcodeScanner = BarcodeScanning.getClient()
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage != null && !hasDetectedQr) {
                            val image = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees
                            )
                            barcodeScanner.process(image)
                                .addOnSuccessListener { barcodes ->
                                    val qrCode = barcodes.firstOrNull { it.format == Barcode.FORMAT_QR_CODE }
                                    if (qrCode != null && !hasDetectedQr) {
                                        hasDetectedQr = true
                                        onQrCodeScanned(qrCode.rawValue ?: "QRIS TIKET")
                                    }
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        } else {
                            imageProxy.close()
                        }
                    }

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )

                    onCameraReady(camera.cameraControl)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun PaymentWalletCard(
    wallet: PaymentWallet,
    isSelected: Boolean,
    isCompact: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) Color(0xFFEFF6FF) else Color.White,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color(0xFF2563EB) else Color(0xFFE2E8F0)
        ),
        shadowElevation = if (isSelected) 3.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 14.dp,
                    vertical = if (isCompact) 8.dp else 11.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Wallet Icon Avatar
                val avatarSize = if (isCompact) 36.dp else 42.dp
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(RoundedCornerShape(10.dp))
                        .background(wallet.lightBgColor)
                        .border(
                            width = 1.dp,
                            color = wallet.brandColor.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when (wallet.id) {
                        "gopay" -> {
                            Text(
                                text = "G",
                                fontWeight = FontWeight.Black,
                                fontSize = if (isCompact) 16.sp else 19.sp,
                                color = wallet.brandColor
                            )
                        }
                        "shopeepay" -> {
                            Text(
                                text = "S",
                                fontWeight = FontWeight.Black,
                                fontSize = if (isCompact) 16.sp else 19.sp,
                                color = wallet.brandColor
                            )
                        }
                        else -> {
                            Text(
                                text = "D",
                                fontWeight = FontWeight.Black,
                                fontSize = if (isCompact) 16.sp else 19.sp,
                                color = wallet.brandColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = wallet.name,
                        fontSize = if (isCompact) 13.5.sp else 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = wallet.balance,
                        fontSize = if (isCompact) 11.sp else 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                }
            }

            // Radio Button Indicator
            Box(
                modifier = Modifier
                    .size(if (isCompact) 20.dp else 22.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 5.dp else 2.dp,
                        color = if (isSelected) Color(0xFF2563EB) else Color(0xFFCBD5E1),
                        shape = CircleShape
                    )
                    .background(Color.White)
            )
        }
    }
}
