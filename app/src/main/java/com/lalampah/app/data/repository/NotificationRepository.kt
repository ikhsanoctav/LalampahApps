package com.lalampah.app.data.repository

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.Color
import com.lalampah.app.data.model.NotificationModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationRepository {
    private const val PREFS_NAME = "lalampah_notifications"
    private const val KEY_READ_IDS = "read_notification_ids"

    private fun getDynamicDefaultNotifications(): List<NotificationModel> {
        val cal = java.util.Calendar.getInstance()
        val currentHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val divertHour = (currentHour + 1).coerceAtMost(23)
        val divertTimeStr = String.format(java.util.Locale.getDefault(), "%02d:00", divertHour)

        return listOf(
            NotificationModel(
                id = "n1",
                badgeText = "PEMBAYARAN",
                badgeColor = Color(0xFF1EA75A),
                timeAgo = "2 menit yang lalu",
                content = "Pembayaran Berhasil! Tiket rute TMB-01: Dago - Leuwi Panjang telah aktif.",
                isContentBold = false,
                icon = Icons.Default.Check,
                iconBgColor = Color(0xFFDCFCE7),
                iconTint = Color(0xFF15803D),
                isRead = false,
                isRecent = true,
                detailTitle = "Tiket Perjalanan Aktif",
                detailBody = "Pembayaran sebesar Rp 5.000 telah terverifikasi via QRIS Lalampah. Tiket digital koridor TMB-01 (Dago - Leuwi Panjang) aktif selama 2 jam. Tunjukkan QR tiket kepada petugas saat menaiki bus.",
                actionType = "TICKET",
                actionPayload = "TMB-01: Dago - Leuwi Panjang#LP-9823412",
                actionLabel = "Buka Tiket Digital"
            ),
            NotificationModel(
                id = "n2",
                badgeText = "LALU LINTAS",
                badgeColor = Color(0xFFDC2626),
                timeAgo = "1 jam yang lalu",
                content = "Penting: Pengalihan Rute Koridor 2 mulai pukul $divertTimeStr WIB karena perbaikan jalan.",
                isContentBold = true,
                icon = Icons.Default.Warning,
                iconBgColor = Color(0xFFFEE2E2),
                iconTint = Color(0xFFDC2626),
                isRead = false,
                isRecent = true,
                detailTitle = "Pengalihan Arus Koridor 2",
                detailBody = "Dinas Perhubungan Kota Bandung memberlakukan rekayasa lalu lintas di sekitar koridor mulai pukul $divertTimeStr WIB akibat pengerjaan perbaikan drainase. Armada dialihkan sementara. Silakan periksa peta rute untuk halte transit alternatif.",
                actionType = "ROUTE",
                actionPayload = "TMB-02",
                actionLabel = "Lihat Rute Alternatif"
            ),
            NotificationModel(
                id = "n3",
                badgeText = "INFO LAYANAN",
                badgeColor = Color(0xFF2563EB),
                timeAgo = "3 jam yang lalu",
                content = "Info Layanan: Penyesuaian tarif Angkot (Feeder) Bandung Raya per hari ini.",
                isContentBold = false,
                icon = Icons.Default.Info,
                iconBgColor = Color(0xFFDBEAFE),
                iconTint = Color(0xFF2563EB),
                isRead = true,
                isRecent = false,
                detailTitle = "Integrasi Tarif Feeder & TMB",
                detailBody = "Mulai hari ini, tarif flat integrasi satu harga Rp 5.000 resmi diberlakukan untuk perjalanan transit antara TMB dan Angkot Feeder dalam rentang waktu 90 menit tanpa biaya tambahan.",
                actionType = "NEWS",
                actionPayload = "news-tarif-integrasi",
                actionLabel = "Baca Berita Selengkapnya"
            )
        )
    }

    private val _notifications = MutableStateFlow(getDynamicDefaultNotifications())
    val notifications: StateFlow<List<NotificationModel>> = _notifications.asStateFlow()

    private var sharedPrefsInitialized = false

    fun init(context: Context) {
        if (sharedPrefsInitialized) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val readIds = prefs.getStringSet(KEY_READ_IDS, emptySet()) ?: emptySet()

        _notifications.value = getDynamicDefaultNotifications().map { item ->
            if (readIds.contains(item.id)) {
                item.copy(isRead = true)
            } else {
                item
            }
        }
        sharedPrefsInitialized = true
    }

    fun markAsRead(id: String, context: Context? = null) {
        val current = _notifications.value
        val updated = current.map {
            if (it.id == id) it.copy(isRead = true) else it
        }
        _notifications.value = updated

        context?.let { ctx ->
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val currentRead = prefs.getStringSet(KEY_READ_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
            currentRead.add(id)
            prefs.edit().putStringSet(KEY_READ_IDS, currentRead).apply()
        }
    }

    fun markAllAsRead(context: Context? = null) {
        val current = _notifications.value
        val updated = current.map { it.copy(isRead = true) }
        _notifications.value = updated

        context?.let { ctx ->
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val allIds = current.map { it.id }.toSet()
            prefs.edit().putStringSet(KEY_READ_IDS, allIds).apply()
        }
    }

    fun hasUnread(): Boolean {
        return _notifications.value.any { !it.isRead }
    }

    fun addNotification(notification: NotificationModel) {
        _notifications.value = listOf(notification) + _notifications.value
    }

    fun addPaymentNotification(routeTitle: String, amount: String) {
        val txId = "LP-${(1000000..9999999).random()}"
        val newNotif = NotificationModel(
            id = "n_pay_${System.currentTimeMillis()}",
            badgeText = "PEMBAYARAN",
            badgeColor = Color(0xFF1EA75A),
            timeAgo = "Baru saja",
            content = "Pembayaran Berhasil! Tiket rute $routeTitle ($amount) telah aktif.",
            isContentBold = false,
            icon = Icons.Default.Check,
            iconBgColor = Color(0xFFDCFCE7),
            iconTint = Color(0xFF15803D),
            isRead = false,
            isRecent = true,
            detailTitle = "Tiket Perjalanan Aktif",
            detailBody = "Pembayaran tiket $routeTitle sebesar $amount telah terverifikasi via QRIS Lalampah. Tiket digital Anda aktif selama 2 jam.",
            actionType = "TICKET",
            actionPayload = "$routeTitle#$txId",
            actionLabel = "Buka Tiket Digital"
        )
        addNotification(newNotif)
    }

    fun addRewardNotification(rewardName: String, pointsCost: Int) {
        val newNotif = NotificationModel(
            id = "n_reward_${System.currentTimeMillis()}",
            badgeText = "HADIAH",
            badgeColor = Color(0xFFD97706),
            timeAgo = "Baru saja",
            content = "Penukaran Berhasil! Kamu menukar $pointsCost Poin dengan '$rewardName'. Kupon siap digunakan.",
            isContentBold = false,
            icon = Icons.Default.Check,
            iconBgColor = Color(0xFFFEF3C7),
            iconTint = Color(0xFFB45309),
            isRead = false,
            isRecent = true,
            detailTitle = "Kupon Hadiah Aktif",
            detailBody = "Voucher penukaran poin '$rewardName' telah tersimpan di akun Anda dan siap ditukarkan di mitra Lalampah.",
            actionType = "INFO",
            actionLabel = "Mengerti"
        )
        addNotification(newNotif)
    }
}
