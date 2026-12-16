package com.lalampah.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import com.lalampah.app.data.model.TransitDummyData
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.VerifiedUser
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.ui.components.LalampahCustomModal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionDetailScreen(
    walletName: String = "ShopeePay",
    routeTitle: String = "TMB-01: Dago – Leuwi Panjang",
    amount: String = "Rp. 5.000",
    txId: String = "LP-9823412",
    dateTime: String = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date()),
    onClose: () -> Unit,
    onViewTicket: () -> Unit,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showPaymentInfoDialog by remember { mutableStateOf(false) }

    val cleanRouteTitle = remember(routeTitle) {
        var str = routeTitle
        repeat(2) {
            str = try {
                java.net.URLDecoder.decode(str, "UTF-8")
            } catch (_: Exception) {
                str
            }
            str = str.replace("+", " ")
        }
        val cleaned = str.trim()

        val code = when {
            cleaned.contains("TMB-01") -> "TMB-01"
            cleaned.contains("TMB-02") -> "TMB-02"
            cleaned.contains("TMP-04D") -> "TMP-04D"
            cleaned.contains("TMP-02D") -> "TMP-02D"
            cleaned.contains("TMB-05") -> "TMB-05"
            cleaned.contains("DAMRI") -> "DAMRI-01"
            cleaned.contains("AK-") -> "AK-08"
            cleaned.contains(":") -> cleaned.substringBefore(":").substringBefore("(").trim()
            else -> "TMB-01"
        }

        val plate = if (cleaned.contains("(") && cleaned.contains(")")) {
            cleaned.substringAfter("(").substringBefore(")").replace("+", " ").trim()
        } else ""

        val isInvalid = cleaned.contains("Asal", ignoreCase = true) ||
            cleaned.contains("Tujuan", ignoreCase = true) ||
            cleaned.contains(Regex(":\\s*\\d{3,6}")) ||
            cleaned.contains("Koridor", ignoreCase = true) ||
            !cleaned.contains("⇄")

        if (isInvalid) {
            val matched = TransitDummyData.findRoute(code)
            val o = matched.mainTerminal.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
            val d = matched.returnTerminal.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
            val name = "$o ⇄ $d"
            if (plate.isNotEmpty()) "$code ($plate): $name" else "$code: $name"
        } else {
            cleaned
        }
    }
    val cleanWalletName = remember(walletName) {
        walletName.replace("+", " ")
    }
    val cleanAmount = remember(amount) {
        amount.replace("+", " ")
    }

    val walletBrandColor = when (cleanWalletName.lowercase()) {
        "gopay" -> Color(0xFF00AED6)
        "dana" -> Color(0xFF118EEA)
        else -> Color(0xFFEE4D2D)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        val screenHeight = maxHeight
        val screenWidth = maxWidth
        val isSmall = screenHeight < 680.dp || screenWidth < 360.dp
        val horizontalPadding = if (screenWidth < 360.dp) 14.dp else 20.dp

        // Mint Green Ambient Glow from Top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isSmall) 220.dp else 300.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF86EFAC).copy(alpha = 0.55f),
                            Color(0xFFBBF7D0).copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header: Close Button & Title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (screenWidth < 360.dp) 12.dp else 16.dp,
                        vertical = if (isSmall) 8.dp else 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Detail Transaksi",
                    fontSize = if (isSmall) 16.sp else 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = horizontalPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(if (isSmall) 6.dp else 10.dp))

                // Success Circle Icon
                val circleSize = if (isSmall) 62.dp else 74.dp
                Box(
                    modifier = Modifier
                        .size(circleSize)
                        .shadow(10.dp, CircleShape, spotColor = Color(0x3310B981))
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(if (isSmall) 6.dp else 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFF059669)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Sukses",
                            tint = Color.White,
                            modifier = Modifier.size(if (isSmall) 28.dp else 34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isSmall) 10.dp else 14.dp))

                Text(
                    text = "Pembayaran Berhasil",
                    fontSize = if (isSmall) 18.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Tiket Anda telah aktif dan siap\ndigunakan untuk perjalanan.",
                    fontSize = if (isSmall) 12.sp else 13.sp,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                    lineHeight = if (isSmall) 16.sp else 18.sp
                )

                Spacer(modifier = Modifier.height(if (isSmall) 16.dp else 22.dp))

                // Main Receipt Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (isSmall) 16.dp else 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "TOTAL PEMBAYARAN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.5.sp
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = cleanAmount,
                            fontSize = if (isSmall) 24.sp else 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0C4A9E)
                        )

                        Spacer(modifier = Modifier.height(if (isSmall) 12.dp else 16.dp))

                        DashedDivider()

                        Spacer(modifier = Modifier.height(if (isSmall) 12.dp else 16.dp))

                        // Rute Perjalanan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Rute Perjalanan",
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = cleanRouteTitle,
                                    fontSize = if (isSmall) 13.sp else 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFF0C4A9E)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DirectionsBus,
                                    contentDescription = "Bus",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isSmall) 12.dp else 16.dp))

                        // 2 Columns: Waktu & ID Transaksi
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Waktu",
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = dateTime,
                                    fontSize = if (isSmall) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "ID Transaksi",
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = txId,
                                    fontSize = if (isSmall) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isSmall) 12.dp else 16.dp))

                        DottedDivider()

                        Spacer(modifier = Modifier.height(if (isSmall) 12.dp else 16.dp))

                        // Metode Pembayaran & Status
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(walletBrandColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = walletName.take(1),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = walletBrandColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = walletName,
                                    fontSize = if (isSmall) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF16A34A))
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Sukses",
                                    fontSize = if (isSmall) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF16A34A)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isSmall) 12.dp else 16.dp))

                        // Promo Banner inside receipt
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFF7ED),
                            border = BorderStroke(1.dp, Color(0xFFFFEDD5)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showPaymentInfoDialog = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFEA580C)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "S",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp,
                                            color = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = walletName,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                        Text(
                                            text = "Bayar praktis dengan $walletName. Aman, cepat, dan mudah!",
                                            fontSize = 9.5.sp,
                                            color = Color(0xFF64748B),
                                            lineHeight = 12.sp
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isSmall) 14.dp else 20.dp))
            }

            // Bottom Fixed Action Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = if (isSmall) 8.dp else 12.dp)
                    .navigationBarsPadding()
            ) {
                // Primary: Lihat Tiket
                Button(
                    onClick = onViewTicket,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0C4A9E)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isSmall) 44.dp else 50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ConfirmationNumber,
                        contentDescription = "Tiket",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Lihat Tiket",
                        fontSize = if (isSmall) 14.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(if (isSmall) 6.dp else 10.dp))

                // Outlined: Kembali ke Beranda
                OutlinedButton(
                    onClick = onBackToHome,
                    border = BorderStroke(1.5.dp, Color(0xFF0C4A9E)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isSmall) 44.dp else 50.dp)
                ) {
                    Text(
                        text = "Kembali ke Beranda",
                        fontSize = if (isSmall) 13.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0C4A9E)
                    )
                }
            }
        }

        if (showPaymentInfoDialog) {
            LalampahCustomModal(
                show = showPaymentInfoDialog,
                onDismissRequest = { showPaymentInfoDialog = false },
                title = "Detail Pembayaran $walletName",
                icon = Icons.Outlined.VerifiedUser,
                iconColor = Color(0xFF16A34A),
                iconBgColor = Color(0xFFDCFCE7),
                confirmText = "Tutup",
                dismissText = "Salin ID Transaksi",
                onDismiss = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("ID Transaksi Lalampah", txId)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "ID Transaksi $txId disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                },
                onConfirm = { showPaymentInfoDialog = false }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Bukti Pembayaran Elektronik Sah",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Transaksi ini telah divalidasi dan dijamin oleh Bank Indonesia melalui standar QRIS Nasional.",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B),
                        lineHeight = 17.sp
                    )

                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Nomor Transaksi", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                Text(text = txId, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Waktu Sukses", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                Text(text = dateTime, fontSize = 12.sp, color = Color(0xFF0F172A))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Armada & Rute", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                Text(text = routeTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Total Biaya", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                Text(text = amount, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF16A34A))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Asuransi Penumpang", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                Text(text = "Jasa Raharja (Aktif)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2563EB))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashedDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        val pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            pathEffect = pathEffect,
            strokeWidth = 1.5.dp.toPx()
        )
    }
}

@Composable
private fun DottedDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        val pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
        drawLine(
            color = Color(0xFFCBD5E1),
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            pathEffect = pathEffect,
            strokeWidth = 1.2.dp.toPx()
        )
    }
}
