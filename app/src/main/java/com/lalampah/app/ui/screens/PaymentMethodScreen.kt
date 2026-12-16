package com.lalampah.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lalampah.app.data.repository.UserProfileRepository
import com.lalampah.app.ui.components.LalampahCustomModal
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentMethodScreen(
    onBack: () -> Unit,
    onNavigateToAllHistory: () -> Unit,
    onNavigateToTransactionDetail: (wallet: String, title: String, amount: String, txId: String) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    val wallets by UserProfileRepository.wallets.collectAsState()
    val recentTransactions by UserProfileRepository.recentTransactions.collectAsState()

    var showTopUpDialogFor by remember { mutableStateOf<String?>(null) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showConnectGuideDialog by remember { mutableStateOf(false) }
    var showPaymentHelpDialog by remember { mutableStateOf(false) }

    val primaryBlue = Color(0xFF2563EB)
    val backgroundLight = Color(0xFFF8FAFC)
    val textDark = Color(0xFF0F172A)
    val textMuted = Color(0xFF64748B)

    // Calculate total integrated balance dynamically
    val totalIntegratedBalance = remember(wallets) {
        UserProfileRepository.getTotalIntegratedBalance()
    }

    val idrFormatter = remember {
        NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
            maximumFractionDigits = 0
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Metode Pembayaran",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textDark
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
                    Box {
                        IconButton(onClick = { showOptionsMenu = !showOptionsMenu }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Menu",
                                tint = textDark
                            )
                        }
                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Hubungkan E-Wallet Baru") },
                                onClick = {
                                    showOptionsMenu = false
                                    showConnectGuideDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Bantuan Pembayaran") },
                                onClick = {
                                    showOptionsMenu = false
                                    showPaymentHelpDialog = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        containerColor = backgroundLight
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // BIG CARD: SALDO TERINTEGRASI
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .shadow(6.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF1E3A8A),
                                Color(0xFF1D4ED8),
                                Color(0xFF0284C7)
                            )
                        )
                    )
                    .padding(20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = "SALDO TERINTEGRASI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.8f),
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Rp ${NumberFormat.getNumberInstance(Locale("id", "ID")).format(totalIntegratedBalance)}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Dapat digunakan untuk TMB, Teman Bus, dan Feeder Angkot",
                        fontSize = 10.5.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            // SECTION: E-Wallet Header with [3 AKTIF] pill
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "E-Wallet",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textDark
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFDCFCE7))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${wallets.count { it.isActive }} AKTIF",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF16A34A)
                        )
                    }
                }

                // Horizontal list of E-Wallets
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(wallets) { wallet ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .width(140.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Brand badge icon
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(wallet.colorHex)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = wallet.name.take(2).uppercase(),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }

                                    if (wallet.isActive) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Aktif",
                                            tint = Color(0xFF16A34A),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = wallet.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textMuted
                                )

                                Text(
                                    text = "Rp ${NumberFormat.getNumberInstance(Locale("id", "ID")).format(wallet.balance)}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textDark
                                )

                                Text(
                                    text = "Top Up",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryBlue,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { showTopUpDialogFor = wallet.id }
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // SECTION: Transaksi Terakhir
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Transaksi Terakhir",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = textDark
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        recentTransactions.forEachIndexed { index, tx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onNavigateToTransactionDetail(
                                            tx.wallet,
                                            tx.title,
                                            tx.amount.replace("-", ""),
                                            "LP-${tx.id.hashCode().toString().takeLast(6)}"
                                        )
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (tx.isBus) Color(0xFFE0E7FF) else Color(0xFFFFEDD5)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (tx.isBus) Icons.Outlined.DirectionsBus else Icons.Outlined.SwapHoriz,
                                        contentDescription = null,
                                        tint = if (tx.isBus) Color(0xFF4F46E5) else Color(0xFFEA580C),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.title,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textDark
                                    )
                                    Text(
                                        text = tx.dateTime,
                                        fontSize = 11.sp,
                                        color = textMuted
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = tx.amount,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFDC2626)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFFDCFCE7))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = tx.status,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF16A34A)
                                        )
                                    }
                                }
                            }

                            if (index < recentTransactions.size - 1) {
                                HorizontalDivider(color = Color(0xFFF1F5F9))
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                        Spacer(modifier = Modifier.height(12.dp))

                        // "Lihat Semua Riwayat >" centered link
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToAllHistory() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Lihat Semua Riwayat >",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryBlue
                            )
                        }
                    }
                }
            }

            // PROMO BANNER: GoPay Cashback
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFEFF6FF),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        Toast.makeText(context, "Promo cashback otomatis diterapkan saat scan QRIS GoPay!", Toast.LENGTH_SHORT).show()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF00AED6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "gopay",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gunakan Gopay dan dapatkan Cashback 35%",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = textDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Untuk perjalanan berikutnya dengan Gopay.",
                            fontSize = 11.sp,
                            color = textMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showTopUpDialogFor != null) {
        val wallet = wallets.firstOrNull { it.id == showTopUpDialogFor }
        var topUpAmount by remember { mutableStateOf("20000") }

        LalampahCustomModal(
            show = showTopUpDialogFor != null,
            onDismissRequest = { showTopUpDialogFor = null },
            title = "Top Up ${wallet?.name ?: "Dompet Digital"}",
            icon = Icons.Outlined.AccountBalanceWallet,
            iconColor = primaryBlue,
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Top Up Sekarang",
            dismissText = "Batal",
            onDismiss = { showTopUpDialogFor = null },
            onConfirm = {
                val amount = topUpAmount.toLongOrNull() ?: 0L
                if (amount > 0 && wallet != null) {
                    UserProfileRepository.topUpWallet(wallet.id, amount)
                    Toast.makeText(context, "Top Up ${wallet.name} sebesar Rp $topUpAmount berhasil!", Toast.LENGTH_SHORT).show()
                }
                showTopUpDialogFor = null
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih atau masukkan nominal top-up saldo:",
                    fontSize = 13.sp,
                    color = textMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("10000", "20000", "50000").forEach { nominal ->
                        FilterChip(
                            selected = (topUpAmount == nominal),
                            onClick = { topUpAmount = nominal },
                            label = { Text("Rp $nominal") }
                        )
                    }
                }
                OutlinedTextField(
                    value = topUpAmount,
                    onValueChange = { topUpAmount = it },
                    label = { Text("Nominal (Rp)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showConnectGuideDialog) {
        LalampahCustomModal(
            show = showConnectGuideDialog,
            onDismissRequest = { showConnectGuideDialog = false },
            title = "Panduan Hubungkan E-Wallet",
            icon = Icons.Outlined.AccountBalanceWallet,
            iconColor = primaryBlue,
            iconBgColor = Color(0xFFEFF6FF),
            confirmText = "Tutup Panduan",
            onConfirm = { showConnectGuideDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Langkah Aktivasi Dompet Digital:",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textDark
                )
                Text(
                    text = "1. Pastikan nomor handphone akun Lalampah sama dengan nomor akun e-wallet Anda (GoPay, OVO, ShopeePay, atau DANA).\n" +
                            "2. Saldo e-wallet Anda akan otomatis tersinkronisasi saat melakukan transaksi scan QRIS.\n" +
                            "3. Tidak ada biaya admin untuk pembayaran tiket transit rute Kota Bandung.",
                    fontSize = 12.5.sp,
                    color = textMuted,
                    lineHeight = 18.sp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Tips: Pastikan saldo dompet digital Anda minimal Rp 5.000 sebelum naik bus agar proses validasi tiket berlangsung lancar.",
                        fontSize = 11.5.sp,
                        color = Color(0xFF334155),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }

    if (showPaymentHelpDialog) {
        LalampahCustomModal(
            show = showPaymentHelpDialog,
            onDismissRequest = { showPaymentHelpDialog = false },
            title = "Bantuan Tiket & Pembayaran",
            icon = Icons.Outlined.HeadsetMic,
            iconColor = Color(0xFF16A34A),
            iconBgColor = Color(0xFFDCFCE7),
            confirmText = "Selesai",
            onConfirm = { showPaymentHelpDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Jika Anda mengalami kendala pembayaran QRIS terpotong ganda atau tiket tidak terbit:",
                    fontSize = 12.5.sp,
                    color = textMuted,
                    lineHeight = 18.sp
                )

                // Call Center
                Surface(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))
                        context.startActivity(intent)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(imageVector = Icons.Outlined.Phone, contentDescription = null, tint = primaryBlue)
                        Column {
                            Text(text = "Call Center 112 (Bebas Pulsa)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textDark)
                            Text(text = "Layanan darurat & pengaduan Dishub 24 Jam", fontSize = 11.sp, color = textMuted)
                        }
                    }
                }

                // WhatsApp CS
                Surface(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/628112223333"))
                        context.startActivity(intent)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(imageVector = Icons.Outlined.Chat, contentDescription = null, tint = Color(0xFF16A34A))
                        Column {
                            Text(text = "WhatsApp Helpdesk Tiket", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textDark)
                            Text(text = "+62 811-222-3333 (Respon cepat)", fontSize = 11.sp, color = textMuted)
                        }
                    }
                }
            }
        }
    }
}

