package com.lalampah.app.data.api

import android.content.Context
import android.util.Log
import com.lalampah.app.data.api.models.*
import com.lalampah.app.data.model.*
import com.lalampah.app.data.repository.ActiveDigitalTicket
import com.lalampah.app.data.repository.AuthSessionManager
import com.lalampah.app.data.repository.NotificationRepository
import com.lalampah.app.data.repository.TripHistoryRecord
import com.lalampah.app.data.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object LalampahSyncRepository {
    private const val TAG = "LalampahSync"

    /**
     * Cek apakah server backend lalampah-web aktif dan dapat dihubungi, dengan auto-fallback otomatis
     */
    suspend fun isBackendAvailable(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val api = ApiClient.getService(context)
            val response = api.getRoutes()
            if (response.isSuccessful) return@withContext true
        } catch (e: Exception) {
            Log.w(TAG, "Backend check pada URL saat ini gagal: ${e.message}")
        }

        // Auto-probe cadangan: jika URL default gagal, uji kandidat URL lain secara otomatis
        val current = LalampahApiConfig.getBaseUrl(context)
        val candidates = listOf(
            LalampahApiConfig.DEFAULT_DEVICE_URL,
            LalampahApiConfig.DEFAULT_WIFI_URL,
            LalampahApiConfig.DEFAULT_EMULATOR_URL
        ).filter { it != current }

        for (candidate in candidates) {
            try {
                LalampahApiConfig.setBaseUrl(context, candidate)
                val testApi = ApiClient.getService(context)
                val response = testApi.getRoutes()
                if (response.isSuccessful) {
                    Log.i(TAG, "Berhasil beralih otomatis ke server aktif: $candidate")
                    return@withContext true
                }
            } catch (e: Exception) {
                Log.w(TAG, "Pemeriksaan kandidat $candidate gagal: ${e.message}")
            }
        }

        // Kembalikan ke URL semula jika semua gagal
        LalampahApiConfig.setBaseUrl(context, current)
        false
    }

    /**
     * Sinkronisasi data rute transit secara menyeluruh dari database MySQL Dishub
     */
    suspend fun syncRoutes(context: Context): Boolean = withContext(Dispatchers.IO) {
        suspend fun attempt(): Boolean {
            try {
                val api = ApiClient.getService(context)
                val response = api.getRoutes()
                if (response.isSuccessful && response.body()?.status == "success") {
                    val routeDtos = response.body()?.data ?: emptyList()
                    if (routeDtos.isNotEmpty()) {
                        val mappedRoutes = routeDtos.map { dto ->
                            mapDtoToTransitRoute(dto)
                        }
                        withContext(Dispatchers.Main) {
                            TransitDummyData.updateFromBackend(mappedRoutes)
                        }
                        Log.d(TAG, "Berhasil sinkronisasi ${mappedRoutes.size} rute dari lalampah-web")
                        return true
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gagal sinkron rute dari backend: ${e.message}")
            }
            return false
        }

        if (attempt()) return@withContext true
        if (isBackendAvailable(context)) {
            return@withContext attempt()
        }
        false
    }

    /**
     * Sinkronisasi posisi GPS bus dan muatan penumpang secara real-time
     */
    suspend fun syncLiveBuses(context: Context): Boolean = withContext(Dispatchers.IO) {
        suspend fun attempt(): Boolean {
            try {
                val api = ApiClient.getService(context)
                val response = api.getLiveBuses()
                if (response.isSuccessful && response.body()?.status == "success") {
                    val buses = response.body()?.data ?: emptyList()
                    if (buses.isNotEmpty()) {
                        withContext(Dispatchers.Main) {
                            TransitDummyData.updateLiveBuses(buses)
                        }
                        Log.d(TAG, "Berhasil sinkronisasi ${buses.size} armada bus GPS live")
                        return true
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gagal sinkron live bus: ${e.message}")
            }
            return false
        }

        if (attempt()) return@withContext true
        if (isBackendAvailable(context)) {
            return@withContext attempt()
        }
        false
    }

    /**
     * Manajemen Armada Bus: Mengambil daftar seluruh bus dari lalampah-web REST API
     */
    suspend fun fetchBusesManagementOnline(
        context: Context,
        status: String? = null,
        routeId: Long? = null,
        operator: String? = null,
        search: String? = null
    ): Result<List<BusDto>> = withContext(Dispatchers.IO) {
        try {
            val api = ApiClient.getService(context)
            val response = api.getBuses(status, routeId, operator, search)
            if (response.isSuccessful && response.body()?.status == "success") {
                val list = response.body()?.data ?: emptyList()
                Result.success(list)
            } else {
                Result.failure(Exception(response.message()))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Mengambil detail armada bus spesifik dari REST API
     */
    suspend fun fetchBusDetailOnline(
        context: Context,
        busId: Long
    ): Result<BusDto> = withContext(Dispatchers.IO) {
        try {
            val api = ApiClient.getService(context)
            val response = api.getBusDetail(busId)
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                Result.success(data)
            } else {
                Result.failure(Exception(response.message()))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Mengambil barcode pembayaran resmi spesifik unit armada bus dari REST API
     */
    suspend fun fetchBusBarcodeOnline(
        context: Context,
        busId: Long
    ): Result<BusBarcodeDto> = withContext(Dispatchers.IO) {
        try {
            val api = ApiClient.getService(context)
            val response = api.getBusBarcode(busId)
            val data = response.body()?.data
            if (response.isSuccessful && data != null) {
                Result.success(data)
            } else {
                Result.failure(Exception(response.message()))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Sinkronisasi berita & siaran darurat resmi dari Dishub Kota Bandung
     */
    suspend fun syncNews(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val api = ApiClient.getService(context)
            val response = api.getNews()
            if (response.isSuccessful && response.body()?.status == "success") {
                val articles = response.body()?.data ?: emptyList()
                if (articles.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        NewsDummyData.updateFromBackend(articles)
                    }
                    Log.d(TAG, "Berhasil sinkron ${articles.size} berita transit dari Dishub")
                    return@withContext true
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gagal sinkron berita: ${e.message}")
        }
        false
    }

    private val _activeCampaign = MutableStateFlow<CampaignBannerDto?>(
        CampaignBannerDto(
            id = 1,
            placement = "routes_screen",
            badgeText = "AYO NAIK BUS",
            tag = "mjt",
            title = "Naik TMB Yuk!",
            description = "Cek jadwal koridor tujuan sekarang",
            targetRouteCode = "TMB-01",
            bgColorStart = "#0A3B80",
            bgColorEnd = "#1E60B5",
            isActive = true
        )
    )
    val activeCampaign: StateFlow<CampaignBannerDto?> = _activeCampaign.asStateFlow()

    private val _activeCampaigns = MutableStateFlow<List<CampaignBannerDto>>(
        listOf(
            CampaignBannerDto(
                id = 1,
                placement = "routes_screen",
                badgeText = "AYO NAIK BUS",
                tag = "mjt",
                title = "Naik TMB Yuk!",
                description = "Cek jadwal koridor tujuan sekarang",
                targetRouteCode = "TMB-01",
                bgColorStart = "#0A3B80",
                bgColorEnd = "#1E60B5",
                isActive = true
            )
        )
    )
    val activeCampaigns: StateFlow<List<CampaignBannerDto>> = _activeCampaigns.asStateFlow()

    /**
     * Sinkronisasi Banner Kampanye Promosi (CTA) dari Dashboard Lalampah-Web
     */
    suspend fun syncActiveCampaign(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val api = ApiClient.getService(context)
            val response = api.getActiveCampaign()
            if (response.isSuccessful && response.body()?.status == "success") {
                val campaign = response.body()?.data
                val items = response.body()?.items ?: listOfNotNull(campaign)
                withContext(Dispatchers.Main) {
                    _activeCampaign.value = campaign
                    if (items.isNotEmpty()) {
                        _activeCampaigns.value = items
                    } else if (campaign != null) {
                        _activeCampaigns.value = listOf(campaign)
                    }
                }
                Log.d(TAG, "Berhasil sinkron kampanye banner: active=${campaign?.isActive}, total=${_activeCampaigns.value.size}")
                return@withContext true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gagal sinkron kampanye banner: ${e.message}")
        }
        false
    }

    /**
     * Autentikasi Penumpang Online (Sanctum Bearer Token)
     */
    suspend fun loginOnline(
        context: Context,
        email: String,
        password: String
    ): Result<UserDto> = withContext(Dispatchers.IO) {
        val currentUrl = LalampahApiConfig.getBaseUrl(context)
        val candidates = listOf(
            currentUrl,
            LalampahApiConfig.DEFAULT_WIFI_URL,
            LalampahApiConfig.DEFAULT_DEVICE_URL,
            LalampahApiConfig.DEFAULT_EMULATOR_URL
        ).distinct()

        var lastException: Exception? = null

        for (targetUrl in candidates) {
            try {
                LalampahApiConfig.setBaseUrl(context, targetUrl)
                val api = ApiClient.getService(context)
                val response = api.login(LoginRequest(email.trim(), password))

                if (response.isSuccessful && response.body()?.status == "success") {
                    val body = response.body()!!
                    val token = body.token
                    val user = body.user

                    if (!token.isNullOrBlank() && user != null) {
                        // Simpan token sesi Sanctum & URL yang berhasil
                        LalampahApiConfig.saveSanctumToken(context, token)
                        AuthSessionManager.saveLoginSession(context, user.email)

                        withContext(Dispatchers.Main) {
                            UserProfileRepository.syncFromUserDto(user, context)
                        }

                        // Muat tiket aktif & riwayat pengguna langsung dari database pusat
                        syncActiveTickets(context)
                        syncTicketHistory(context)

                        Log.i(TAG, "Login online sukses via server: $targetUrl")
                        return@withContext Result.success(user)
                    }
                } else if (response.code() in 400..499) {
                    // Server terhubung dan merespons (misal password salah atau user belum terdaftar)
                    val rawError = response.errorBody()?.string()
                    val errorMsg = try {
                        val json = org.json.JSONObject(rawError ?: "")
                        json.optString("message", "Kredensial tidak valid di server.")
                    } catch (_: Exception) {
                        response.body()?.message ?: "Kredensial tidak cocok."
                    }
                    return@withContext Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                lastException = e
                Log.w(TAG, "Koneksi ke $targetUrl gagal saat login: ${e.message}")
            }
        }

        // Kembalikan ke URL semula jika semua kandidat gagal
        LalampahApiConfig.setBaseUrl(context, currentUrl)
        Result.failure(lastException ?: Exception("Tidak dapat terhubung ke server backend"))
    }

    /**
     * Autentikasi Akun Google Online Terintegrasi ke Backend Dishub
     */
    suspend fun loginWithGoogle(
        context: Context,
        email: String,
        name: String? = null,
        avatarUrl: String? = null
    ): Result<UserDto> = withContext(Dispatchers.IO) {
        val currentUrl = LalampahApiConfig.getBaseUrl(context)
        val candidates = listOf(
            currentUrl,
            LalampahApiConfig.DEFAULT_WIFI_URL,
            LalampahApiConfig.DEFAULT_DEVICE_URL,
            LalampahApiConfig.DEFAULT_EMULATOR_URL
        ).distinct()

        var lastException: Exception? = null

        for (targetUrl in candidates) {
            try {
                LalampahApiConfig.setBaseUrl(context, targetUrl)
                val api = ApiClient.getService(context)
                val req = com.lalampah.app.data.api.models.GoogleLoginRequest(
                    email = email.trim(),
                    name = name,
                    avatarUrl = avatarUrl
                )
                val response = api.loginWithGoogle(req)

                if (response.isSuccessful && response.body()?.status == "success") {
                    val authBody = response.body()!!
                    val user = authBody.user ?: throw Exception("Data user kosong dari server")

                    LalampahApiConfig.saveSanctumToken(context, authBody.token)
                    AuthSessionManager.saveLoginSession(context, user.email)

                    withContext(Dispatchers.Main) {
                        UserProfileRepository.syncFromUserDto(user, context)
                    }

                    // Muat tiket aktif & riwayat pengguna langsung dari database pusat
                    syncActiveTickets(context)
                    syncTicketHistory(context)

                    Log.i(TAG, "Google login online sukses via server: $targetUrl")
                    return@withContext Result.success(user)
                } else if (response.code() in 400..499) {
                    val rawError = response.errorBody()?.string()
                    val errorMsg = try {
                        val json = org.json.JSONObject(rawError ?: "")
                        json.optString("message", "Gagal autentikasi Google di server.")
                    } catch (_: Exception) {
                        response.body()?.message ?: "Gagal autentikasi Google."
                    }
                    return@withContext Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                lastException = e
                Log.w(TAG, "Koneksi ke $targetUrl gagal saat login Google: ${e.message}")
            }
        }

        LalampahApiConfig.setBaseUrl(context, currentUrl)
        Result.failure(lastException ?: Exception("Tidak dapat terhubung ke server backend"))
    }

    /**
     * Memperbarui Data Profil ke Server Backend (Sinkronisasi Cloud)
     */
    suspend fun updateProfileOnline(
        context: Context,
        request: UpdateProfileRequest
    ): Result<UserDto> = withContext(Dispatchers.IO) {
        try {
            var bearer = LalampahApiConfig.getBearerHeader(context)
            if (bearer.isBlank()) {
                ensureAuthenticated(context)
                bearer = LalampahApiConfig.getBearerHeader(context)
            }
            if (bearer.isBlank()) {
                bearer = "Bearer guest"
            }

            val api = ApiClient.getService(context)
            val response = api.updateProfile(bearerToken = bearer, request = request)

            if (response.isSuccessful && response.body()?.status == "success") {
                val user = response.body()!!.user
                withContext(Dispatchers.Main) {
                    UserProfileRepository.syncFromUserDto(user, context)
                }
                return@withContext Result.success(user)
            }

            val errorMsg = response.errorBody()?.string() ?: "Gagal memperbarui profil di server"
            Result.failure(Exception(errorMsg))
        } catch (e: Exception) {
            Log.e(TAG, "Update profile online error: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Mengambil Profil Pengguna Terkini dari Server Backend
     */
    suspend fun syncProfileOnline(context: Context): Result<UserDto> = withContext(Dispatchers.IO) {
        try {
            var bearer = LalampahApiConfig.getBearerHeader(context)
            if (bearer.isBlank()) {
                ensureAuthenticated(context)
                bearer = LalampahApiConfig.getBearerHeader(context)
            }
            if (bearer.isBlank()) {
                bearer = "Bearer guest"
            }

            val api = ApiClient.getService(context)
            val response = api.getProfile(bearerToken = bearer)

            if (response.isSuccessful && response.body()?.status == "success") {
                val user = response.body()!!.user
                withContext(Dispatchers.Main) {
                    UserProfileRepository.syncFromUserDto(user, context)
                }
                return@withContext Result.success(user)
            }

            Result.failure(Exception("Gagal mengambil profil dari server"))
        } catch (e: Exception) {
            Log.e(TAG, "Sync profile online error: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Memastikan sesi token Sanctum tersedia dari penyimpanan lokal yang valid
     */
    suspend fun ensureAuthenticated(context: Context): String? = withContext(Dispatchers.IO) {
        val existingToken = LalampahApiConfig.getSanctumToken(context)
        if (!existingToken.isNullOrBlank()) {
            return@withContext existingToken
        }
        null
    }

    /**
     * Pembelian Tiket Digital QRIS Online Terkoneksi ke Pusat Dishub
     */
    suspend fun purchaseTicketOnline(
        context: Context,
        routeCode: String,
        paymentMethod: String = "QRIS",
        busId: Long? = null,
        barcodePayload: String? = null
    ): Result<TicketDto> = withContext(Dispatchers.IO) {
        try {
            var bearer = LalampahApiConfig.getBearerHeader(context)
            if (bearer.isBlank()) {
                ensureAuthenticated(context)
                bearer = LalampahApiConfig.getBearerHeader(context)
            }
            if (bearer.isBlank()) {
                bearer = "Bearer guest"
            }

            val api = ApiClient.getService(context)
            val response = api.purchaseTicket(
                bearerToken = bearer,
                request = PurchaseTicketRequest(
                    routeCode = routeCode,
                    paymentMethod = paymentMethod,
                    busId = busId,
                    barcodePayload = barcodePayload
                )
            )

            if (response.isSuccessful && response.body()?.status == "success") {
                val ticket = response.body()?.data
                if (ticket != null) {
                    withContext(Dispatchers.Main) {
                        applyActiveTicketToRepository(ticket)
                    }
                    syncTicketHistory(context)
                    return@withContext Result.success(ticket)
                }
            }

            Result.failure(Exception(response.body()?.message ?: "Gagal menerbitkan tiket QRIS"))
        } catch (e: Exception) {
            Log.e(TAG, "Purchase ticket error: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Pembayaran Tiket Langsung Melalui Barcode Bus Spesifik (1 Unit Bus 1 Barcode Trayek)
     */
    suspend fun payBusBarcodeOnline(
        context: Context,
        barcodePayload: String,
        paymentMethod: String = "QRIS Armada Bus"
    ): Result<TicketDto> = withContext(Dispatchers.IO) {
        try {
            var bearer = LalampahApiConfig.getBearerHeader(context)
            if (bearer.isBlank()) {
                ensureAuthenticated(context)
                bearer = LalampahApiConfig.getBearerHeader(context)
            }
            if (bearer.isBlank()) {
                bearer = "Bearer guest"
            }

            val api = ApiClient.getService(context)
            val response = api.payBusBarcode(
                bearerToken = bearer,
                request = PayBusBarcodeRequest(
                    barcodePayload = barcodePayload,
                    paymentMethod = paymentMethod
                )
            )

            if (response.isSuccessful && response.body()?.status == "success") {
                val ticket = response.body()?.data
                if (ticket != null) {
                    withContext(Dispatchers.Main) {
                        applyActiveTicketToRepository(ticket)
                    }
                    syncTicketHistory(context)
                    return@withContext Result.success(ticket)
                }
            }

            Result.failure(Exception(response.body()?.message ?: "Gagal memproses pembayaran barcode bus"))
        } catch (e: Exception) {
            Log.e(TAG, "Pay bus barcode error: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Sinkronisasi Tiket Aktif dari Database Pusat
     */
    suspend fun syncActiveTickets(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            var bearer = LalampahApiConfig.getBearerHeader(context)
            if (bearer.isBlank()) {
                ensureAuthenticated(context)
                bearer = LalampahApiConfig.getBearerHeader(context)
            }
            if (bearer.isBlank()) return@withContext false

            val api = ApiClient.getService(context)
            val response = api.getActiveTickets(bearer)

            if (response.isSuccessful && response.body()?.status == "success") {
                val tickets = response.body()?.data ?: emptyList()
                val latestActive = tickets.firstOrNull { it.status == "active" }

                withContext(Dispatchers.Main) {
                    if (latestActive != null) {
                        applyActiveTicketToRepository(latestActive)
                    } else {
                        UserProfileRepository.clearActiveTicket(context)
                    }
                }
                return@withContext true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gagal sinkron tiket aktif: ${e.message}")
        }
        false
    }

    /**
     * Sinkronisasi Seluruh Riwayat Tiket Digital dari Backend Dishub
     */
    suspend fun syncTicketHistory(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            var bearer = LalampahApiConfig.getBearerHeader(context)
            if (bearer.isBlank()) {
                ensureAuthenticated(context)
                bearer = LalampahApiConfig.getBearerHeader(context)
            }
            if (bearer.isBlank()) return@withContext false

            val api = ApiClient.getService(context)
            val response = api.getTicketHistory(bearer)

            if (response.isSuccessful && response.body()?.status == "success") {
                val tickets = response.body()?.data ?: emptyList()
                val records = tickets.map { mapTicketDtoToTripHistoryRecord(it) }
                withContext(Dispatchers.Main) {
                    UserProfileRepository.setTripHistoryFromBackend(records)
                }
                Log.d(TAG, "Berhasil sinkronisasi ${records.size} riwayat tiket dari backend")
                return@withContext true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gagal sinkron riwayat tiket: ${e.message}")
        }
        false
    }

    /**
     * Validasi Pemindaian Tiket QRIS / Tiket Penumpang Terhubung ke Backend Dishub
     */
    suspend fun validateTicketOnline(
        context: Context,
        ticketCode: String,
        busId: Long? = null
    ): Result<ValidateTicketResponse> = withContext(Dispatchers.IO) {
        try {
            var bearer = LalampahApiConfig.getBearerHeader(context)
            if (bearer.isBlank()) {
                ensureAuthenticated(context)
                bearer = LalampahApiConfig.getBearerHeader(context)
            }
            if (bearer.isBlank()) {
                bearer = "Bearer guest"
            }

            val api = ApiClient.getService(context)
            val response = api.validateTicket(
                bearerToken = bearer,
                request = ValidateTicketRequest(ticketCode = ticketCode.trim(), busId = busId)
            )

            if (response.isSuccessful && response.body() != null) {
                return@withContext Result.success(response.body()!!)
            }

            // Tangani error JSON response 400 (ALREADY_USED, EXPIRED) atau 404 (NOT_FOUND)
            val errorJson = response.errorBody()?.string()
            if (!errorJson.isNullOrBlank()) {
                try {
                    val parsed = com.google.gson.Gson().fromJson(errorJson, ValidateTicketResponse::class.java)
                    if (parsed != null) {
                        return@withContext Result.success(parsed)
                    }
                } catch (_: Exception) {}
            }

            Result.failure(Exception(response.message().ifBlank { "Validasi tiket gagal diproses" }))
        } catch (e: Exception) {
            Log.e(TAG, "Validate ticket online error: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Pengiriman Sinyal Panic SOS Darurat Pengemudi ke Command Center Dishub
     */
    suspend fun triggerDriverSosOnline(
        context: Context,
        busId: Long,
        reason: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            var bearer = LalampahApiConfig.getBearerHeader(context)
            if (bearer.isBlank()) {
                ensureAuthenticated(context)
                bearer = LalampahApiConfig.getBearerHeader(context)
            }
            if (bearer.isBlank()) return@withContext Result.failure(Exception("Sesi login belum aktif"))

            val api = ApiClient.getService(context)
            val response = api.triggerDriverSos(
                bearerToken = bearer,
                request = DriverSosRequest(busId = busId, reason = reason)
            )

            if (response.isSuccessful) {
                return@withContext Result.success(response.body()?.message ?: "Sinyal SOS berhasil terkirim")
            }
            Result.failure(Exception(response.message()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Konversi TicketDto Backend ke Model TripHistoryRecord UI
     */
    private fun mapTicketDtoToTripHistoryRecord(dto: TicketDto): TripHistoryRecord {
        val routeCode = dto.route?.code ?: "TMB-01"
        val routeName = dto.route?.name ?: "Koridor Transit"

        val serviceName = when {
            routeCode.startsWith("TMB") -> "TRANS METRO BANDUNG"
            routeCode.startsWith("TMP") -> "TEMAN BUS BANDUNG"
            routeCode.startsWith("AK") || routeCode.startsWith("ANGKOT") -> "ANGKOT FEEDER BANDUNG"
            routeCode.startsWith("DAMRI") -> "DAMRI BANDUNG RAYA"
            else -> routeName
        }

        val cleanName = routeName.replace(Regex("^Koridor\\s+\\d+\\s*\\(?"), "").replace(")", "").trim()
        val nameParts = cleanName.split(Regex("[-–—⇄>]")).map { it.trim() }.filter { it.isNotEmpty() && it.toLongOrNull() == null }

        val rawOrigin = if (!dto.route?.origin.isNullOrBlank() && !dto.route?.origin.equals("Asal", ignoreCase = true)) {
            dto.route!!.origin
        } else {
            nameParts.getOrNull(0) ?: "Terminal Cibiru"
        }

        val rawDest = if (!dto.route?.destination.isNullOrBlank() && !dto.route?.destination.equals("Tujuan", ignoreCase = true)) {
            dto.route!!.destination
        } else {
            nameParts.getOrNull(1) ?: "Terminal Elang"
        }

        val origin = if (rawOrigin.equals("Asal", ignoreCase = true) || rawOrigin.equals("Halte Keberangkatan", ignoreCase = true)) "Terminal Cibiru" else rawOrigin
        val destination = if (rawDest.equals("Tujuan", ignoreCase = true) || rawDest.equals("Halte Tujuan", ignoreCase = true)) "Terminal Elang" else rawDest

        val formattedDate = formatIsoToDisplay(dto.issuedAt) ?: "Hari ini"

        val isTransit = dto.fare == 0L || dto.paymentMethod.contains("Transit", ignoreCase = true)
        val statusStr = when {
            isTransit -> "TRANSIT (BEBAS BIAYA)"
            dto.status.equals("active", ignoreCase = true) -> "AKTIF (2 JAM)"
            dto.status.equals("in_trip", ignoreCase = true) -> "DALAM PERJALANAN"
            dto.status.equals("used", ignoreCase = true) -> "SELESAI (DIVALIDASI)"
            dto.status.equals("expired", ignoreCase = true) -> "KADALUWARSA"
            else -> dto.status.uppercase()
        }

        val icon = when {
            routeCode.startsWith("AK") || routeCode.startsWith("ANGKOT") -> "ANGKOT"
            routeCode.startsWith("TMP") -> "METRO"
            routeCode.startsWith("DAMRI") -> "DAMRI"
            else -> "BUS"
        }

        val timestampMillis = parseIsoDate(dto.issuedAt) ?: System.currentTimeMillis()

        return TripHistoryRecord(
            id = dto.ticketCode,
            serviceName = serviceName,
            dateTime = formattedDate,
            origin = origin,
            destination = destination,
            duration = "30 menit",
            status = statusStr,
            routeCode = routeCode,
            category = "Perjalanan",
            iconType = icon,
            timestampMillis = timestampMillis
        )
    }

    private fun formatIsoToDisplay(dateStr: String?): String? {
        val millis = parseIsoDate(dateStr) ?: return null
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm 'WIB'", Locale("id", "ID"))
        return sdf.format(Date(millis))
    }

    /**
     * Helper mapping DTO ke Model TransitRoute
     */
    private fun mapDtoToTransitRoute(dto: RouteDto): TransitRoute {
        val colorHexLong = try {
            val hex = dto.colorHex?.trim()?.removePrefix("#") ?: "0C4A9E"
            val fullHex = if (hex.length == 6) "FF$hex" else hex
            fullHex.toLong(16)
        } catch (e: Exception) {
            0xFF0C4A9E
        }

        val type = when {
            dto.code.startsWith("TMB") -> TransitType.TMB
            dto.code.startsWith("TMP") -> TransitType.TEMAN_BUS
            else -> TransitType.ALL
        }

        val stopNames = if (!dto.stops.isNullOrEmpty()) {
            dto.stops.map { it.name }
        } else {
            listOf(dto.origin, "Halte Alun-Alun Bandung", dto.destination)
        }

        val dynamicFleets = if (!dto.buses.isNullOrEmpty()) {
            dto.buses.mapIndexed { idx, bus ->
                BusFleetSchedule(
                    busCode = "${dto.code}.${bus.plateNumber}",
                    mainTerminalName = dto.origin,
                    terminalArrivalTime = "08:00 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:20 WIB",
                    destinationTerminal = dto.destination,
                    etaDestinationTime = "09:05 WIB",
                    status = when (bus.status) {
                        "active" -> BusOperationalStatus.IN_TRANSIT
                        "maintenance" -> BusOperationalStatus.RESTING_MAIN_STOP
                        else -> BusOperationalStatus.STANDBY_TERMINAL
                    },
                    passengerCount = bus.currentPassengers,
                    maxCapacity = bus.capacity
                )
            }
        } else {
            TransitDummyData.createDynamicFleetSchedules(dto.code, dto.origin, dto.destination, stopNames)
        }

        return TransitRoute(
            id = "route_${dto.id}",
            code = dto.code,
            name = dto.name,
            type = type,
            fare = "Rp ${String.format(Locale("id", "ID"), "%,d", dto.fare).replace(',', '.')}",
            operationalHours = dto.operatingHours ?: "05:30 - 21:00 WIB",
            intervalMinutes = 10,
            nextBusEtaMinutes = 4,
            liveBusPlate = dto.buses?.firstOrNull()?.plateNumber ?: "D 7812 AB",
            currentHalte = stopNames.getOrNull(1) ?: dto.origin,
            stopsCount = if (stopNames.isNotEmpty()) stopNames.size else dto.stopsCount,
            colorHex = colorHexLong,
            mainTerminal = dto.origin,
            returnTerminal = dto.destination,
            stops = stopNames,
            fleetSchedules = dynamicFleets
        )
    }

    /**
     * Parse tanggal ISO-8601 dari backend Laravel (UTC) secara aman ke epoch millis
     */
    private fun parseIsoDate(dateStr: String?): Long? {
        if (dateStr.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val format = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val date = format.parse(dateStr)
                if (date != null) return date.time
            } catch (_: Exception) {}
        }
        return null
    }

    /**
     * Pasang Tiket DTO ke Repository Lokal
     */
    private fun applyActiveTicketToRepository(dto: TicketDto) {
        val now = System.currentTimeMillis()
        val parsedValidUntil = parseIsoDate(dto.validUntil)
        val parsedIssuedAt = parseIsoDate(dto.issuedAt)
        val currentActive = UserProfileRepository.activeTicket.value
        val isTransit = dto.fare == 0L || dto.paymentMethod.contains("Transit", ignoreCase = true)

        val issuedAtMillis = when {
            isTransit && currentActive != null && currentActive.issuedAtMillis > 0L -> currentActive.issuedAtMillis
            parsedIssuedAt != null -> parsedIssuedAt
            else -> now
        }

        val validUntilMillis = when {
            isTransit && currentActive != null && currentActive.validUntilMillis > now -> currentActive.validUntilMillis
            parsedValidUntil != null && parsedValidUntil > now -> parsedValidUntil
            else -> issuedAtMillis + (2 * 3600 * 1000L)
        }

        val routeCode = dto.route?.code ?: currentActive?.routeCode ?: "TMB-01"
        val matchedDummy = TransitDummyData.findRoute(routeCode)
        val rawOrigin = dto.route?.origin
        val rawDest = dto.route?.destination

        val validOrigin = if (!rawOrigin.isNullOrBlank() && 
            !rawOrigin.contains("Asal", ignoreCase = true) && 
            !rawOrigin.contains("Keberangkatan", ignoreCase = true) && 
            !rawOrigin.contains("Pemberangkatan", ignoreCase = true)) {
            rawOrigin
        } else {
            matchedDummy.mainTerminal
        }

        val validDest = if (!rawDest.isNullOrBlank() && 
            !rawDest.contains("Tujuan", ignoreCase = true) && 
            !rawDest.contains("Terminus", ignoreCase = true)) {
            rawDest
        } else {
            matchedDummy.returnTerminal
        }

        val oClean = validOrigin.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
        val dClean = validDest.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
        val dynamicTitle = "$routeCode: $oClean ⇄ $dClean"

        val dynamicAmount = if (dto.fare == 0L || dto.paymentMethod.contains("Transit", ignoreCase = true)) {
            "Rp 0 (Transit)"
        } else {
            "Rp ${String.format(Locale("id", "ID"), "%,d", dto.fare).replace(',', '.')}"
        }

        val rawPaymentMethod = dto.paymentMethod.replace(Regex("^QRIS\\s*-\\s*", RegexOption.IGNORE_CASE), "").trim()
        val cleanPaymentMethod = when {
            dto.fare == 0L || rawPaymentMethod.contains("Transit", ignoreCase = true) -> "Transit (Bebas Biaya)"
            rawPaymentMethod.contains("dana", ignoreCase = true) -> "DANA"
            rawPaymentMethod.contains("shopee", ignoreCase = true) -> "ShopeePay"
            rawPaymentMethod.contains("gopay", ignoreCase = true) -> "GoPay"
            rawPaymentMethod.contains("bca", ignoreCase = true) -> "BCA"
            rawPaymentMethod.contains("mandiri", ignoreCase = true) -> "Mandiri"
            rawPaymentMethod.contains("bjb", ignoreCase = true) -> "bjb"
            rawPaymentMethod.contains("ovo", ignoreCase = true) -> "OVO"
            else -> rawPaymentMethod.ifBlank { "DANA" }
        }

        val activeTicket = ActiveDigitalTicket(
            txId = dto.ticketCode,
            routeTitle = dynamicTitle,
            routeCode = routeCode,
            amount = dynamicAmount,
            issuedAtMillis = issuedAtMillis,
            validUntilMillis = validUntilMillis,
            seatNumber = "BEBAS",
            paymentMethod = cleanPaymentMethod
        )

        UserProfileRepository.setActiveTicketDirectly(activeTicket)
        NotificationRepository.addPaymentNotification(
            routeTitle = dto.route?.name ?: dto.route?.code ?: "Tiket Lalampah",
            amount = activeTicket.amount
        )
    }
}

