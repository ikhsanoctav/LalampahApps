package com.lalampah.app.data.repository

import android.content.Context
import com.lalampah.app.data.api.LalampahApiConfig
import com.lalampah.app.data.model.TransitDummyData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class UserProfile(
    val name: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val rank: String = "WARGA BANDUNG",
    val totalTrips: Int = 0,
    val lalampahPoints: Int = 0,
    val userLevel: Int = 1,
    val mainRegion: String = "Kota Bandung",
    val tripNotificationsEnabled: Boolean = true,
    val promoNotificationsEnabled: Boolean = true,
    val newsNotificationsEnabled: Boolean = true,
    val soundVibrateEnabled: Boolean = true,
    val selectedLanguage: String = "Indonesia",
    val savedFavorites: List<String> = listOf("TMB-01", "TMP-04D", "Halte Alun-Alun Bandung"),
    val avatarUri: String? = null,
    val birthDate: String = "",
    val birthPlace: String = ""
)

data class EWalletItem(
    val id: String,
    val name: String,
    val balance: Long,
    val isActive: Boolean = true,
    val colorHex: Long = 0xFF118EEA
)

data class TransactionHistoryItem(
    val id: String,
    val title: String,
    val dateTime: String,
    val amount: String,
    val isDeduction: Boolean = true,
    val status: String = "SUKSES",
    val isBus: Boolean = true,
    val wallet: String = "ShopeePay"
)

data class TripHistoryRecord(
    val id: String,
    val serviceName: String,
    val dateTime: String,
    val origin: String,
    val destination: String,
    val duration: String,
    val status: String = "SELESAI",
    val routeCode: String = "TMB-01",
    val category: String = "Perjalanan", // "Perjalanan" or "Transaksi"
    val iconType: String = "BUS", // "BUS", "METRO", "ANGKOT", "DAMRI"
    val timestampMillis: Long = 0L
) {
    fun getEffectiveTimestamp(): Long {
        if (timestampMillis > 0L) return timestampMillis
        return UserProfileRepository.parseDateTimeToMillis(dateTime)
    }
}

data class ActiveDigitalTicket(
    val txId: String,
    val routeTitle: String,
    val routeCode: String,
    val amount: String,
    val issuedAtMillis: Long,
    val validUntilMillis: Long,
    val seatNumber: String = "BEBAS",
    val paymentMethod: String = "QRIS Lalampah"
)

object UserProfileRepository {
    private var appContext: Context? = null
    var currentActiveEmail: String = ""
        private set

    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _wallets = MutableStateFlow<List<EWalletItem>>(emptyList())
    val wallets: StateFlow<List<EWalletItem>> = _wallets.asStateFlow()

    private val _recentTransactions = MutableStateFlow<List<TransactionHistoryItem>>(emptyList())
    val recentTransactions: StateFlow<List<TransactionHistoryItem>> = _recentTransactions.asStateFlow()

    private val _tripHistory = MutableStateFlow<List<TripHistoryRecord>>(emptyList())
    val tripHistory: StateFlow<List<TripHistoryRecord>> = _tripHistory.asStateFlow()

    private val _activeTicket = MutableStateFlow<ActiveDigitalTicket?>(null)
    val activeTicket: StateFlow<ActiveDigitalTicket?> = _activeTicket.asStateFlow()

    private fun getUserPrefsName(email: String): String {
        val clean = email.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_")
        return "lalampah_user_$clean"
    }

    private const val KEY_NAME = "profile_name"
    private const val KEY_USERNAME = "profile_username"
    private const val KEY_EMAIL = "profile_email"
    private const val KEY_PHONE = "profile_phone"
    private const val KEY_REGION = "profile_region"
    private const val KEY_NOTIF = "profile_notif"
    private const val KEY_AVATAR = "profile_avatar"
    private const val KEY_FAVORITES = "profile_favorites"
    private const val KEY_LANGUAGE = "profile_language"
    private const val KEY_BIRTH_DATE = "profile_birth_date"
    private const val KEY_BIRTH_PLACE = "profile_birth_place"
    private const val KEY_RANK = "profile_rank"
    private const val KEY_TOTAL_TRIPS = "profile_total_trips"
    private const val KEY_POINTS = "profile_points"
    private const val KEY_LEVEL = "profile_level"
    private const val KEY_TICKET_TX_ID = "active_ticket_tx_id"
    private const val KEY_TICKET_ROUTE_TITLE = "active_ticket_route_title"
    private const val KEY_TICKET_ROUTE_CODE = "active_ticket_route_code"
    private const val KEY_TICKET_AMOUNT = "active_ticket_amount"
    private const val KEY_TICKET_ISSUED_AT = "active_ticket_issued_at"
    private const val KEY_TICKET_VALID_UNTIL = "active_ticket_valid_until"
    private const val KEY_TICKET_SEAT = "active_ticket_seat"
    private const val KEY_TRIP_HISTORY = "user_trip_history_json"
    private const val KEY_RECENT_TRANSACTIONS = "user_recent_transactions_json"

    private fun formatRelativeDate(daysAgo: Int, hour: Int, minute: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(cal.time)
    }

    fun getRelativeDateMillis(daysAgo: Int, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        return cal.timeInMillis
    }

    fun parseDateTimeToMillis(dateTimeStr: String): Long {
        if (dateTimeStr.isBlank()) return System.currentTimeMillis()
        val cleaned = dateTimeStr.replace("WIB", "").trim()
        val formats = listOf(
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")),
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ENGLISH),
            SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")),
            SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")),
            SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH),
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        )
        for (sdf in formats) {
            try {
                val d = sdf.parse(cleaned)
                if (d != null) return d.time
            } catch (_: Exception) {}
        }
        val cal = Calendar.getInstance()
        if (dateTimeStr.contains("Hari ini", ignoreCase = true)) {
            return cal.timeInMillis
        }
        if (dateTimeStr.contains("Kemarin", ignoreCase = true)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            return cal.timeInMillis
        }
        return System.currentTimeMillis()
    }

    private fun getDemoTrips(): List<TripHistoryRecord> {
        return listOf(
            TripHistoryRecord(
                id = "tr1",
                serviceName = "TRANS METRO BANDUNG",
                dateTime = formatRelativeDate(0, 8, 30),
                origin = "Cibiru",
                destination = "Kebon Kalapa",
                duration = "45 menit",
                status = "SELESAI",
                routeCode = "TMB-01",
                category = "Perjalanan",
                iconType = "BUS",
                timestampMillis = getRelativeDateMillis(0, 8, 30)
            ),
            TripHistoryRecord(
                id = "tr2",
                serviceName = "Metro Jabar Trans K-2",
                dateTime = formatRelativeDate(1, 15, 30),
                origin = "Leuwi Panjang",
                destination = "Dago",
                duration = "30 Menit",
                status = "SELESAI",
                routeCode = "TMP-04D",
                category = "Perjalanan",
                iconType = "METRO",
                timestampMillis = getRelativeDateMillis(1, 15, 30)
            ),
            TripHistoryRecord(
                id = "tr3",
                serviceName = "ANGKOT FEEDER KORIDOR 1 (FD 1)",
                dateTime = formatRelativeDate(2, 11, 20),
                origin = "Soekarno-Hatta",
                destination = "Alun-Alun",
                duration = "50 Menit",
                status = "SELESAI",
                routeCode = "ANGKOT-01",
                category = "Perjalanan",
                iconType = "ANGKOT",
                timestampMillis = getRelativeDateMillis(2, 11, 20)
            ),
            TripHistoryRecord(
                id = "tr4",
                serviceName = "TRANS METRO BANDUNG",
                dateTime = formatRelativeDate(3, 10, 15),
                origin = "Cicaheum",
                destination = "Alun-Alun",
                duration = "35 menit",
                status = "SELESAI",
                routeCode = "TMB-02",
                category = "Perjalanan",
                iconType = "BUS",
                timestampMillis = getRelativeDateMillis(3, 10, 15)
            ),
            TripHistoryRecord(
                id = "tr5",
                serviceName = "DAMRI BANDUNG RAYA",
                dateTime = formatRelativeDate(5, 16, 45),
                origin = "Elang",
                destination = "Jatinangor",
                duration = "60 Menit",
                status = "SELESAI",
                routeCode = "DAMRI-08",
                category = "Perjalanan",
                iconType = "DAMRI",
                timestampMillis = getRelativeDateMillis(5, 16, 45)
            )
        )
    }

    private fun getDemoTransactions(): List<TransactionHistoryItem> {
        val cal = Calendar.getInstance()
        val currentHour = cal.get(Calendar.HOUR_OF_DAY)
        return listOf(
            TransactionHistoryItem(
                id = "tx1",
                title = "Koridor 1",
                dateTime = formatRelativeDate(0, (currentHour - 2).coerceAtLeast(6), 12),
                amount = "-Rp 5.000",
                isDeduction = true,
                status = "SUKSES",
                isBus = true,
                wallet = "ShopeePay"
            ),
            TransactionHistoryItem(
                id = "tx2",
                title = "Integrasi",
                dateTime = formatRelativeDate(1, 12, 15),
                amount = "-Rp 3.500",
                isDeduction = true,
                status = "SUKSES",
                isBus = false,
                wallet = "DANA"
            ),
            TransactionHistoryItem(
                id = "tx3",
                title = "Koridor 5",
                dateTime = formatRelativeDate(2, 8, 5),
                amount = "-Rp 5.000",
                isDeduction = true,
                status = "SUKSES",
                isBus = true,
                wallet = "ShopeePay"
            )
        )
    }

    private fun createDefaultWallets(email: String): List<EWalletItem> {
        val isDemo = email.equals("ikhsanocta12@gmail.com", ignoreCase = true)
        return if (isDemo) {
            listOf(
                EWalletItem("dana", "DANA", 100000L, isActive = true, colorHex = 0xFF118EEA),
                EWalletItem("shopee", "ShopeePay", 45500L, isActive = true, colorHex = 0xFFEE4D2D),
                EWalletItem("gopay", "GoPay", 25000L, isActive = true, colorHex = 0xFF00AED6)
            )
        } else {
            listOf(
                EWalletItem("dana", "DANA", 50000L, isActive = true, colorHex = 0xFF118EEA),
                EWalletItem("shopee", "ShopeePay", 20000L, isActive = true, colorHex = 0xFFEE4D2D),
                EWalletItem("gopay", "GoPay", 15000L, isActive = true, colorHex = 0xFF00AED6)
            )
        }
    }

    private fun createDefaultProfile(email: String, name: String? = null): UserProfile {
        val clean = email.trim().lowercase()
        val isDemo = clean == "ikhsanocta12@gmail.com"
        if (isDemo) {
            return UserProfile(
                name = "Ikhsanocta12",
                username = "ikhsanocta12",
                email = "ikhsanocta12@gmail.com",
                phone = "+62 812 3456 7890",
                rank = "PENJELAJAH KOTA",
                totalTrips = 42,
                lalampahPoints = 2100,
                userLevel = 10,
                mainRegion = "Kota Bandung",
                birthDate = "15/08/1998",
                birthPlace = "Bandung"
            )
        }

        val userPart = clean.substringBefore("@")
        val fallbackName = name?.ifBlank { null } ?: userPart.split(".", "_", "-")
            .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }

        return UserProfile(
            name = fallbackName.ifBlank { "Penumpang Lalampah" },
            username = userPart,
            email = clean,
            phone = "",
            rank = "WARGA BANDUNG",
            totalTrips = 0,
            lalampahPoints = 0,
            userLevel = 1,
            mainRegion = "Kota Bandung",
            birthDate = "",
            birthPlace = ""
        )
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        val loggedInEmail = AuthSessionManager.getSavedEmail(context)
        if (AuthSessionManager.isLoggedIn(context) && loggedInEmail.isNotBlank()) {
            loadUserDataFor(loggedInEmail, context)
        } else {
            logout(context)
        }
    }

    fun loadUserDataFor(email: String, context: Context?) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isEmpty()) return
        currentActiveEmail = cleanEmail
        val ctx = context ?: appContext

        if (ctx == null) {
            val defaultProfile = createDefaultProfile(cleanEmail)
            _userProfile.value = defaultProfile
            _wallets.value = createDefaultWallets(cleanEmail)
            _tripHistory.value = if (cleanEmail == "ikhsanocta12@gmail.com") getDemoTrips() else emptyList()
            _recentTransactions.value = if (cleanEmail == "ikhsanocta12@gmail.com") getDemoTransactions() else emptyList()
            _activeTicket.value = null
            return
        }

        val userPrefsName = getUserPrefsName(cleanEmail)
        val prefs = ctx.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)

        if (!prefs.contains(KEY_EMAIL)) {
            // Pengguna baru pertama kali login di HP ini
            val defaultProfile = createDefaultProfile(cleanEmail)
            _userProfile.value = defaultProfile
            _wallets.value = createDefaultWallets(cleanEmail)
            val initialTrips = if (cleanEmail == "ikhsanocta12@gmail.com") getDemoTrips() else emptyList()
            _tripHistory.value = initialTrips
            val initialTxs = if (cleanEmail == "ikhsanocta12@gmail.com") getDemoTransactions() else emptyList()
            _recentTransactions.value = initialTxs
            _activeTicket.value = null

            saveProfileToPrefs(defaultProfile, ctx)
            saveWalletsToPrefs(ctx)
            saveTripHistoryToPrefs(ctx)
            saveRecentTransactionsToPrefs(ctx)
            saveActiveTicket(null)
        } else {
            // Data spesifik pengguna ini sudah tersimpan
            val savedName = prefs.getString(KEY_NAME, "") ?: ""
            val savedUsername = prefs.getString(KEY_USERNAME, "") ?: ""
            val savedPhone = prefs.getString(KEY_PHONE, "") ?: ""
            val savedRegion = prefs.getString(KEY_REGION, "Kota Bandung") ?: "Kota Bandung"
            val savedNotif = prefs.getBoolean(KEY_NOTIF, true)
            val savedAvatar = prefs.getString(KEY_AVATAR, null)
            val savedLang = prefs.getString(KEY_LANGUAGE, "Indonesia") ?: "Indonesia"
            val savedBirthDate = prefs.getString(KEY_BIRTH_DATE, "") ?: ""
            val savedBirthPlace = prefs.getString(KEY_BIRTH_PLACE, "") ?: ""
            val savedRank = prefs.getString(KEY_RANK, if (cleanEmail == "ikhsanocta12@gmail.com") "PENJELAJAH KOTA" else "WARGA BANDUNG") ?: "WARGA BANDUNG"
            val savedTrips = prefs.getInt(KEY_TOTAL_TRIPS, if (cleanEmail == "ikhsanocta12@gmail.com") 42 else 0)
            val savedPoints = prefs.getInt(KEY_POINTS, if (cleanEmail == "ikhsanocta12@gmail.com") 2100 else 0)
            val savedLevel = prefs.getInt(KEY_LEVEL, if (cleanEmail == "ikhsanocta12@gmail.com") 10 else 1)
            val savedFavs = prefs.getStringSet(KEY_FAVORITES, setOf("TMB-01", "TMP-04D", "Halte Alun-Alun Bandung"))?.toList()
                ?: listOf("TMB-01", "TMP-04D", "Halte Alun-Alun Bandung")

            _userProfile.value = UserProfile(
                name = savedName.ifBlank { cleanEmail.substringBefore("@") },
                username = savedUsername.ifBlank { cleanEmail.substringBefore("@") },
                email = cleanEmail,
                phone = savedPhone,
                rank = savedRank,
                totalTrips = savedTrips,
                lalampahPoints = savedPoints,
                userLevel = savedLevel,
                mainRegion = savedRegion,
                tripNotificationsEnabled = savedNotif,
                avatarUri = savedAvatar,
                selectedLanguage = savedLang,
                birthDate = savedBirthDate,
                birthPlace = savedBirthPlace,
                savedFavorites = savedFavs
            )

            loadWalletsFromPrefs(ctx)
            loadTripHistoryFromPrefs(ctx)
            loadRecentTransactionsFromPrefs(ctx)
            loadActiveTicketFromPrefs(ctx)
        }
    }

    fun syncFromUserDto(user: com.lalampah.app.data.api.models.UserDto, context: Context?) {
        val cleanEmail = user.email.trim().lowercase()
        val ctx = context ?: appContext

        if (currentActiveEmail != cleanEmail) {
            loadUserDataFor(cleanEmail, ctx)
        }

        val usernameVal = user.username ?: cleanEmail.substringBefore("@")
        val accountAvatar = ctx?.let { c ->
            val prefs = c.getSharedPreferences(getUserPrefsName(cleanEmail), Context.MODE_PRIVATE)
            val local = prefs.getString("avatar_uri_$cleanEmail", null)
            if (!local.isNullOrBlank()) local else user.avatarUrl
        } ?: user.avatarUrl

        _userProfile.update { current ->
            current.copy(
                name = user.name,
                username = usernameVal,
                email = user.email,
                phone = user.phone ?: "",
                mainRegion = user.mainRegion ?: "Kota Bandung",
                birthDate = user.birthDate ?: "",
                birthPlace = user.birthPlace ?: "",
                avatarUri = accountAvatar
            )
        }

        ctx?.let { c ->
            saveProfileToPrefs(_userProfile.value, c)
        }
    }

    fun onUserLogin(enteredEmail: String, context: Context? = null) {
        val trimmed = enteredEmail.trim().lowercase()
        if (trimmed.isEmpty()) return
        val ctx = context ?: appContext
        loadUserDataFor(trimmed, ctx)
    }

    fun logout(context: Context) {
        currentActiveEmail = ""
        appContext = context.applicationContext

        AuthSessionManager.clearSession(context)
        LalampahApiConfig.clearAuthToken(context)

        _userProfile.value = UserProfile()
        _wallets.value = emptyList()
        _recentTransactions.value = emptyList()
        _tripHistory.value = emptyList()
        _activeTicket.value = null
    }

    fun setTripHistoryFromBackend(records: List<TripHistoryRecord>) {
        _tripHistory.value = records
        _userProfile.update { it.copy(totalTrips = records.size) }

        if (records.isNotEmpty()) {
            val txList = records.map { trip ->
                TransactionHistoryItem(
                    id = "tx_${trip.id}",
                    title = "${trip.routeCode} (${trip.origin} → ${trip.destination})",
                    dateTime = trip.dateTime,
                    amount = "-Rp 5.000",
                    isDeduction = true,
                    status = "SUKSES",
                    isBus = trip.iconType == "BUS",
                    wallet = "QRIS Lalampah"
                )
            }
            _recentTransactions.value = txList
        } else {
            _recentTransactions.value = emptyList()
        }

        appContext?.let { ctx ->
            saveTripHistoryToPrefs(ctx)
            saveRecentTransactionsToPrefs(ctx)
            saveProfileToPrefs(_userProfile.value, ctx)
        }
    }

    fun addTripRecord(record: TripHistoryRecord, context: Context? = null) {
        _tripHistory.update { current ->
            (listOf(record) + current.filter { it.id != record.id })
        }
        _userProfile.update { it.copy(totalTrips = _tripHistory.value.size) }
        val ctx = context ?: appContext
        ctx?.let {
            saveTripHistoryToPrefs(it)
            saveProfileToPrefs(_userProfile.value, it)
        }
    }

    fun addTransaction(tx: TransactionHistoryItem, context: Context? = null) {
        _recentTransactions.update { current ->
            (listOf(tx) + current.filter { it.id != tx.id })
        }
        val ctx = context ?: appContext
        ctx?.let { saveRecentTransactionsToPrefs(it) }
    }

    fun clearActiveTicket(context: Context? = null) {
        saveActiveTicket(null)
    }

    fun setActiveTicketDirectly(ticket: ActiveDigitalTicket) {
        saveActiveTicket(ticket)
    }

    fun saveActiveTicket(ticket: ActiveDigitalTicket?) {
        _activeTicket.value = ticket
        val ctx = appContext ?: return
        if (currentActiveEmail.isBlank()) return
        val userPrefsName = getUserPrefsName(currentActiveEmail)
        val prefs = ctx.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)

        if (ticket != null) {
            prefs.edit()
                .putString(KEY_TICKET_TX_ID, ticket.txId)
                .putString(KEY_TICKET_ROUTE_TITLE, ticket.routeTitle)
                .putString(KEY_TICKET_ROUTE_CODE, ticket.routeCode)
                .putString(KEY_TICKET_AMOUNT, ticket.amount)
                .putLong(KEY_TICKET_ISSUED_AT, ticket.issuedAtMillis)
                .putLong(KEY_TICKET_VALID_UNTIL, ticket.validUntilMillis)
                .putString(KEY_TICKET_SEAT, ticket.seatNumber)
                .putString("active_ticket_payment_method", ticket.paymentMethod)
                .apply()
        } else {
            prefs.edit()
                .remove(KEY_TICKET_TX_ID)
                .remove(KEY_TICKET_ROUTE_TITLE)
                .remove(KEY_TICKET_ROUTE_CODE)
                .remove(KEY_TICKET_AMOUNT)
                .remove(KEY_TICKET_ISSUED_AT)
                .remove(KEY_TICKET_VALID_UNTIL)
                .remove(KEY_TICKET_SEAT)
                .remove("active_ticket_payment_method")
                .apply()
        }
    }

    private fun loadActiveTicketFromPrefs(context: Context) {
        if (currentActiveEmail.isBlank()) {
            _activeTicket.value = null
            return
        }
        val userPrefsName = getUserPrefsName(currentActiveEmail)
        val prefs = context.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)

        val savedTxId = prefs.getString(KEY_TICKET_TX_ID, null)
        val savedIssuedAt = prefs.getLong(KEY_TICKET_ISSUED_AT, 0L)
        val savedValidUntil = prefs.getLong(KEY_TICKET_VALID_UNTIL, 0L)
        val now = System.currentTimeMillis()
        val isWithin2Hours = (savedIssuedAt > 0L && (now - savedIssuedAt) < (2 * 3600 * 1000L)) || (savedValidUntil > now)

        if (!savedTxId.isNullOrBlank() && isWithin2Hours) {
            val effectiveValidUntil = if (savedValidUntil > now) savedValidUntil else (savedIssuedAt + 2 * 3600 * 1000L)
            _activeTicket.value = ActiveDigitalTicket(
                txId = savedTxId,
                routeTitle = prefs.getString(KEY_TICKET_ROUTE_TITLE, "TMB-01: Cibiru – Elang") ?: "TMB-01",
                routeCode = prefs.getString(KEY_TICKET_ROUTE_CODE, "TMB-01") ?: "TMB-01",
                amount = prefs.getString(KEY_TICKET_AMOUNT, "Rp 5.000") ?: "Rp 5.000",
                issuedAtMillis = if (savedIssuedAt > 0L) savedIssuedAt else now,
                validUntilMillis = effectiveValidUntil,
                seatNumber = prefs.getString(KEY_TICKET_SEAT, "BEBAS") ?: "BEBAS",
                paymentMethod = prefs.getString("active_ticket_payment_method", "QRIS Lalampah") ?: "QRIS Lalampah"
            )
        } else {
            _activeTicket.value = null
            if (!savedTxId.isNullOrBlank()) {
                prefs.edit()
                    .remove(KEY_TICKET_TX_ID)
                    .remove(KEY_TICKET_ROUTE_TITLE)
                    .remove(KEY_TICKET_ROUTE_CODE)
                    .remove(KEY_TICKET_AMOUNT)
                    .remove(KEY_TICKET_ISSUED_AT)
                    .remove(KEY_TICKET_VALID_UNTIL)
                    .remove(KEY_TICKET_SEAT)
                    .apply()
            }
        }
    }

    private fun saveProfileToPrefs(profile: UserProfile, context: Context) {
        val userPrefsName = getUserPrefsName(profile.email.ifBlank { currentActiveEmail })
        val prefs = context.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_NAME, profile.name)
            .putString(KEY_USERNAME, profile.username)
            .putString(KEY_EMAIL, profile.email)
            .putString(KEY_PHONE, profile.phone)
            .putString(KEY_REGION, profile.mainRegion)
            .putBoolean(KEY_NOTIF, profile.tripNotificationsEnabled)
            .putString(KEY_AVATAR, profile.avatarUri)
            .putString(KEY_LANGUAGE, profile.selectedLanguage)
            .putString(KEY_BIRTH_DATE, profile.birthDate)
            .putString(KEY_BIRTH_PLACE, profile.birthPlace)
            .putString(KEY_RANK, profile.rank)
            .putInt(KEY_TOTAL_TRIPS, profile.totalTrips)
            .putInt(KEY_POINTS, profile.lalampahPoints)
            .putInt(KEY_LEVEL, profile.userLevel)
            .putStringSet(KEY_FAVORITES, profile.savedFavorites.toSet())
            .apply()
    }

    private fun saveWalletsToPrefs(context: Context) {
        if (currentActiveEmail.isBlank()) return
        val userPrefsName = getUserPrefsName(currentActiveEmail)
        val prefs = context.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        _wallets.value.forEach { wallet ->
            editor.putLong("wallet_balance_${wallet.id}", wallet.balance)
        }
        editor.apply()
    }

    private fun loadWalletsFromPrefs(context: Context) {
        if (currentActiveEmail.isBlank()) return
        val userPrefsName = getUserPrefsName(currentActiveEmail)
        val prefs = context.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)
        val defaults = createDefaultWallets(currentActiveEmail)
        _wallets.value = defaults.map { defaultWallet ->
            val saved = prefs.getLong("wallet_balance_${defaultWallet.id}", defaultWallet.balance)
            defaultWallet.copy(balance = saved)
        }
    }

    private fun saveTripHistoryToPrefs(context: Context) {
        if (currentActiveEmail.isBlank()) return
        try {
            val jsonArray = JSONArray()
            _tripHistory.value.forEach { record ->
                val obj = JSONObject().apply {
                    put("id", record.id)
                    put("serviceName", record.serviceName)
                    put("dateTime", record.dateTime)
                    put("origin", record.origin)
                    put("destination", record.destination)
                    put("duration", record.duration)
                    put("status", record.status)
                    put("routeCode", record.routeCode)
                    put("category", record.category)
                    put("iconType", record.iconType)
                    put("timestampMillis", record.getEffectiveTimestamp())
                }
                jsonArray.put(obj)
            }
            val userPrefsName = getUserPrefsName(currentActiveEmail)
            val prefs = context.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_TRIP_HISTORY, jsonArray.toString()).apply()
        } catch (_: Exception) {}
    }

    private fun loadTripHistoryFromPrefs(context: Context) {
        if (currentActiveEmail.isBlank()) {
            _tripHistory.value = emptyList()
            return
        }
        try {
            val userPrefsName = getUserPrefsName(currentActiveEmail)
            val prefs = context.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)
            val jsonStr = prefs.getString(KEY_TRIP_HISTORY, null)
            if (!jsonStr.isNullOrBlank()) {
                val jsonArray = JSONArray(jsonStr)
                val list = mutableListOf<TripHistoryRecord>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val rCode = obj.optString("routeCode", "TMB-01")
                    val rawOrigin = obj.optString("origin", "").replace("+", " ").trim()
                    val rawDest = obj.optString("destination", "").replace("+", " ").trim()

                    val matched = TransitDummyData.findRoute(rCode)
                    val fixedOrigin = if (rawOrigin.isEmpty() || 
                        rawOrigin.equals("Asal", ignoreCase = true) || 
                        rawOrigin.equals("Halte Keberangkatan", ignoreCase = true) || 
                        rawOrigin.equals("Pemberangkatan Awal", ignoreCase = true) || 
                        rawOrigin.toLongOrNull() != null) {
                        matched.mainTerminal
                    } else rawOrigin

                    val fixedDest = if (rawDest.isEmpty() || 
                        rawDest.equals("Tujuan", ignoreCase = true) || 
                        rawDest.equals("Halte Tujuan", ignoreCase = true) || 
                        rawDest.equals("Terminus Akhir", ignoreCase = true)) {
                        matched.returnTerminal
                    } else rawDest

                    val dateStr = obj.optString("dateTime", "Hari ini")
                    val savedTs = obj.optLong("timestampMillis", 0L)
                    val effectiveTs = if (savedTs > 0L) savedTs else parseDateTimeToMillis(dateStr)

                    list.add(
                        TripHistoryRecord(
                            id = obj.optString("id", "tr_$i"),
                            serviceName = obj.optString("serviceName", "TRANS METRO BANDUNG"),
                            dateTime = dateStr,
                            origin = fixedOrigin,
                            destination = fixedDest,
                            duration = obj.optString("duration", "30 Menit"),
                            status = obj.optString("status", "SELESAI"),
                            routeCode = rCode,
                            category = obj.optString("category", "Perjalanan"),
                            iconType = obj.optString("iconType", "BUS"),
                            timestampMillis = effectiveTs
                        )
                    )
                }
                _tripHistory.value = list
            } else {
                _tripHistory.value = if (currentActiveEmail == "ikhsanocta12@gmail.com") getDemoTrips() else emptyList()
            }
        } catch (_: Exception) {
            _tripHistory.value = emptyList()
        }
    }

    private fun saveRecentTransactionsToPrefs(context: Context) {
        if (currentActiveEmail.isBlank()) return
        try {
            val jsonArray = JSONArray()
            _recentTransactions.value.forEach { tx ->
                val obj = JSONObject().apply {
                    put("id", tx.id)
                    put("title", tx.title)
                    put("dateTime", tx.dateTime)
                    put("amount", tx.amount)
                    put("isDeduction", tx.isDeduction)
                    put("status", tx.status)
                    put("isBus", tx.isBus)
                    put("wallet", tx.wallet)
                }
                jsonArray.put(obj)
            }
            val userPrefsName = getUserPrefsName(currentActiveEmail)
            val prefs = context.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_RECENT_TRANSACTIONS, jsonArray.toString()).apply()
        } catch (_: Exception) {}
    }

    private fun loadRecentTransactionsFromPrefs(context: Context) {
        if (currentActiveEmail.isBlank()) {
            _recentTransactions.value = emptyList()
            return
        }
        try {
            val userPrefsName = getUserPrefsName(currentActiveEmail)
            val prefs = context.getSharedPreferences(userPrefsName, Context.MODE_PRIVATE)
            val jsonStr = prefs.getString(KEY_RECENT_TRANSACTIONS, null)
            if (!jsonStr.isNullOrBlank()) {
                val jsonArray = JSONArray(jsonStr)
                val list = mutableListOf<TransactionHistoryItem>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    list.add(
                        TransactionHistoryItem(
                            id = obj.optString("id", "tx_$i"),
                            title = obj.optString("title", "Pembayaran Bus"),
                            dateTime = obj.optString("dateTime", "Hari ini"),
                            amount = obj.optString("amount", "Rp 5.000"),
                            isDeduction = obj.optBoolean("isDeduction", true),
                            status = obj.optString("status", "SUKSES"),
                            isBus = obj.optBoolean("isBus", true),
                            wallet = obj.optString("wallet", "ShopeePay")
                        )
                    )
                }
                _recentTransactions.value = list
            } else {
                _recentTransactions.value = if (currentActiveEmail == "ikhsanocta12@gmail.com") getDemoTransactions() else emptyList()
            }
        } catch (_: Exception) {
            _recentTransactions.value = emptyList()
        }
    }

    fun getTotalIntegratedBalance(): Long {
        return _wallets.value.sumOf { it.balance }
    }

    fun getWalletBalance(walletNameOrId: String): Long {
        return _wallets.value.find {
            it.id.equals(walletNameOrId, ignoreCase = true) || it.name.equals(walletNameOrId, ignoreCase = true)
        }?.balance ?: 0L
    }

    fun canPay(walletNameOrId: String, amount: Long): Boolean {
        return getWalletBalance(walletNameOrId) >= amount
    }

    fun toggleFavoriteRoute(routeCode: String, context: Context? = null) {
        _userProfile.update { current ->
            val updated = current.savedFavorites.toMutableList()
            if (updated.contains(routeCode)) {
                updated.remove(routeCode)
            } else {
                updated.add(routeCode)
            }
            val ctx = context ?: appContext
            ctx?.let { c ->
                saveProfileToPrefs(current.copy(savedFavorites = updated), c)
            }
            current.copy(savedFavorites = updated)
        }
    }

    fun isFavoriteRoute(routeCode: String): Boolean {
        return _userProfile.value.savedFavorites.any { it.equals(routeCode, ignoreCase = true) }
    }

    fun updateProfile(
        context: Context? = null,
        name: String,
        username: String,
        email: String,
        phone: String,
        mainRegion: String,
        tripNotifications: Boolean,
        avatarUri: String? = _userProfile.value.avatarUri,
        birthDate: String = _userProfile.value.birthDate,
        birthPlace: String = _userProfile.value.birthPlace
    ) {
        _userProfile.update {
            it.copy(
                name = name,
                username = username,
                email = email,
                phone = phone,
                mainRegion = mainRegion,
                tripNotificationsEnabled = tripNotifications,
                avatarUri = avatarUri,
                birthDate = birthDate,
                birthPlace = birthPlace
            )
        }
        val ctx = context ?: appContext
        ctx?.let { c ->
            saveProfileToPrefs(_userProfile.value, c)
        }
    }

    fun updateLanguage(newLanguage: String, context: Context? = null) {
        _userProfile.update { it.copy(selectedLanguage = newLanguage) }
        val ctx = context ?: appContext
        ctx?.let { c ->
            saveProfileToPrefs(_userProfile.value, c)
        }
    }

    fun topUpWallet(walletId: String, amount: Long) {
        _wallets.update { list ->
            list.map {
                if (it.id.equals(walletId, ignoreCase = true) || it.name.equals(walletId, ignoreCase = true)) {
                    it.copy(balance = it.balance + amount)
                } else {
                    it
                }
            }
        }
        appContext?.let { saveWalletsToPrefs(it) }
    }

    fun processPayment(
        walletNameOrId: String,
        routeTitle: String,
        amount: Long,
        txId: String
    ): Boolean {
        if (!canPay(walletNameOrId, amount)) {
            return false
        }

        _wallets.update { list ->
            list.map { item ->
                if (item.id.equals(walletNameOrId, ignoreCase = true) || item.name.equals(walletNameOrId, ignoreCase = true)) {
                    val newBalance = (item.balance - amount).coerceAtLeast(0L)
                    item.copy(balance = newBalance)
                } else {
                    item
                }
            }
        }
        appContext?.let { saveWalletsToPrefs(it) }

        val currentTimeMillis = System.currentTimeMillis()
        val currentTimeStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(currentTimeMillis)
        val formattedAmount = "-Rp ${String.format(Locale("id", "ID"), "%,d", amount).replace(',', '.')}"

        val selectedWalletName = _wallets.value.find {
            it.id.equals(walletNameOrId, ignoreCase = true) || it.name.equals(walletNameOrId, ignoreCase = true)
        }?.name ?: "Lalampah Pay"

        val newTransaction = TransactionHistoryItem(
            id = txId,
            title = routeTitle.substringBefore(" (").ifBlank { routeTitle },
            dateTime = currentTimeStr,
            amount = formattedAmount,
            isDeduction = true,
            status = "SUKSES",
            isBus = true,
            wallet = selectedWalletName
        )
        addTransaction(newTransaction, appContext)

        val cleanRouteTitle = routeTitle.substringBefore(" (").ifBlank { routeTitle }
        val codeOnly = cleanRouteTitle.substringBefore(":").trim()
        val routeTerminals = cleanRouteTitle.substringAfter(":").trim()
        val parts = routeTerminals.split(Regex("[–—\\-]")).map { it.trim() }

        val matchedRoute = TransitDummyData.findRoute(codeOnly)
        val originClean = if (parts.isNotEmpty() && parts[0].isNotEmpty()) parts[0] else matchedRoute.mainTerminal
        val destClean = if (parts.size > 1 && parts[1].isNotEmpty()) parts[1] else matchedRoute.returnTerminal

        val finalOrigin = if (originClean.isEmpty() || 
            originClean.equals("Asal", ignoreCase = true) || 
            originClean.equals("Halte Keberangkatan", ignoreCase = true) ||
            originClean.equals("Pemberangkatan Awal", ignoreCase = true) ||
            originClean.toLongOrNull() != null) {
            matchedRoute.mainTerminal
        } else originClean

        val finalDest = if (destClean.isEmpty() || 
            destClean.equals("Tujuan", ignoreCase = true) || 
            destClean.equals("Halte Tujuan", ignoreCase = true) || 
            destClean.equals("Terminus Akhir", ignoreCase = true)) {
            matchedRoute.returnTerminal
        } else destClean

        val serviceName = when {
            codeOnly.startsWith("TMB") -> "TRANS METRO BANDUNG"
            codeOnly.startsWith("TMP") -> "TEMAN BUS BANDUNG"
            codeOnly.startsWith("DAMRI") -> "DAMRI BANDUNG RAYA"
            else -> "ANGKOT FEEDER BANDUNG"
        }

        val icon = when {
            codeOnly.startsWith("AK") || codeOnly.startsWith("ANGKOT") -> "ANGKOT"
            codeOnly.startsWith("TMP") -> "METRO"
            codeOnly.startsWith("DAMRI") -> "DAMRI"
            else -> "BUS"
        }

        val newTrip = TripHistoryRecord(
            id = txId,
            serviceName = serviceName,
            dateTime = currentTimeStr,
            origin = finalOrigin,
            destination = finalDest,
            duration = "25 menit",
            status = "AKTIF (2 JAM)",
            routeCode = codeOnly,
            category = "Perjalanan",
            iconType = icon,
            timestampMillis = currentTimeMillis
        )
        addTripRecord(newTrip, appContext)

        val existingActive = _activeTicket.value
        val now = currentTimeMillis
        val isExistingValid = existingActive != null && ((now - existingActive.issuedAtMillis < 2 * 3600 * 1000L) || (existingActive.validUntilMillis > now))

        val issuedAt = if (isExistingValid && existingActive != null) existingActive.issuedAtMillis else currentTimeMillis
        val validUntil = if (isExistingValid && existingActive != null) {
            if (existingActive.validUntilMillis > now) existingActive.validUntilMillis else (existingActive.issuedAtMillis + 2 * 3600 * 1000L)
        } else {
            currentTimeMillis + (2 * 60 * 60 * 1000L)
        }

        saveActiveTicket(
            ActiveDigitalTicket(
                txId = txId,
                routeTitle = cleanRouteTitle,
                routeCode = codeOnly,
                amount = formattedAmount,
                issuedAtMillis = issuedAt,
                validUntilMillis = validUntil,
                seatNumber = "BEBAS",
                paymentMethod = selectedWalletName
            )
        )

        NotificationRepository.addPaymentNotification(
            routeTitle = routeTitle.substringBefore(" (").ifBlank { routeTitle },
            amount = formattedAmount
        )

        _userProfile.update { current ->
            val updatedTrips = current.totalTrips + 1
            val updatedPoints = current.lalampahPoints + 50
            val updatedLevel = if (updatedTrips % 5 == 0) current.userLevel + 1 else current.userLevel
            val updated = current.copy(
                totalTrips = updatedTrips,
                lalampahPoints = updatedPoints,
                userLevel = updatedLevel
            )
            appContext?.let { c -> saveProfileToPrefs(updated, c) }
            updated
        }

        return true
    }

    fun redeemPoints(pointsCost: Int, rewardName: String, context: Context? = null): Boolean {
        if (_userProfile.value.lalampahPoints < pointsCost) {
            return false
        }
        _userProfile.update { current ->
            val updated = current.copy(lalampahPoints = current.lalampahPoints - pointsCost)
            val ctx = context ?: appContext
            ctx?.let { c -> saveProfileToPrefs(updated, c) }
            updated
        }
        NotificationRepository.addRewardNotification(rewardName, pointsCost)
        return true
    }

    fun updateNotificationPreferences(
        tripNotif: Boolean,
        promoNotif: Boolean,
        newsNotif: Boolean,
        soundVibrate: Boolean,
        context: Context? = null
    ) {
        _userProfile.update { current ->
            val updated = current.copy(
                tripNotificationsEnabled = tripNotif,
                promoNotificationsEnabled = promoNotif,
                newsNotificationsEnabled = newsNotif,
                soundVibrateEnabled = soundVibrate
            )
            val ctx = context ?: appContext
            ctx?.let { c -> saveProfileToPrefs(updated, c) }
            updated
        }
    }
}
