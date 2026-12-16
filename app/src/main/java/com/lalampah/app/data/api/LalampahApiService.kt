package com.lalampah.app.data.api

import com.lalampah.app.data.api.models.*
import retrofit2.Response
import retrofit2.http.*

interface LalampahApiService {

    // 1. AUTENTIKASI PENUMPANG
    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<AuthResponse>

    @POST("auth/google")
    suspend fun loginWithGoogle(
        @Body request: com.lalampah.app.data.api.models.GoogleLoginRequest
    ): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<AuthResponse>

    @GET("auth/profile")
    suspend fun getProfile(
        @Header("Authorization") bearerToken: String
    ): Response<ProfileResponse>

    @PUT("auth/profile")
    suspend fun updateProfile(
        @Header("Authorization") bearerToken: String,
        @Body request: UpdateProfileRequest
    ): Response<ProfileResponse>

    @POST("auth/logout")
    suspend fun logout(
        @Header("Authorization") bearerToken: String
    ): Response<ApiResponse<Any>>

    // 2. DATA TRANSIT PUBLIK
    @GET("routes")
    suspend fun getRoutes(): Response<ApiResponse<List<RouteDto>>>

    @GET("routes/{code}")
    suspend fun getRouteDetail(
        @Path("code") code: String
    ): Response<ApiResponse<RouteDto>>

    @GET("buses/live")
    suspend fun getLiveBuses(): Response<ApiResponse<List<BusDto>>>

    @GET("buses")
    suspend fun getBuses(
        @Query("status") status: String? = null,
        @Query("route_id") routeId: Long? = null,
        @Query("operator") operator: String? = null,
        @Query("search") search: String? = null
    ): Response<ApiResponse<List<BusDto>>>

    @GET("buses/{id}")
    suspend fun getBusDetail(
        @Path("id") id: Long
    ): Response<ApiResponse<BusDto>>

    @GET("buses/{id}/barcode")
    suspend fun getBusBarcode(
        @Path("id") id: Long
    ): Response<ApiResponse<BusBarcodeDto>>

    @POST("buses/{id}/telematics")
    suspend fun updateBusTelematics(
        @Header("Authorization") bearerToken: String,
        @Path("id") id: Long,
        @Body request: BusTelematicsRequest
    ): Response<ApiResponse<Any>>

    @GET("news")
    suspend fun getNews(): Response<ApiResponse<List<NewsArticleDto>>>

    @GET("campaigns/active")
    suspend fun getActiveCampaign(
        @Query("placement") placement: String = "routes_screen"
    ): Response<ApiResponse<CampaignBannerDto>>

    @GET("campaigns")
    suspend fun getCampaigns(
        @Query("placement") placement: String = "routes_screen"
    ): Response<ApiResponse<List<CampaignBannerDto>>>

    // 3. E-TICKETING QRIS & VALIDASI
    @POST("tickets/purchase")
    suspend fun purchaseTicket(
        @Header("Authorization") bearerToken: String,
        @Body request: PurchaseTicketRequest
    ): Response<ApiResponse<TicketDto>>

    @POST("tickets/pay-bus-barcode")
    suspend fun payBusBarcode(
        @Header("Authorization") bearerToken: String,
        @Body request: PayBusBarcodeRequest
    ): Response<ApiResponse<TicketDto>>

    @GET("tickets/active")
    suspend fun getActiveTickets(
        @Header("Authorization") bearerToken: String
    ): Response<ApiResponse<List<TicketDto>>>

    @GET("tickets/history")
    suspend fun getTicketHistory(
        @Header("Authorization") bearerToken: String
    ): Response<ApiResponse<List<TicketDto>>>

    @POST("tickets/validate")
    suspend fun validateTicket(
        @Header("Authorization") bearerToken: String,
        @Body request: ValidateTicketRequest
    ): Response<ValidateTicketResponse>

    // 4. OPERASIONAL DRIVER
    @POST("driver/sos")
    suspend fun triggerDriverSos(
        @Header("Authorization") bearerToken: String,
        @Body request: DriverSosRequest
    ): Response<ApiResponse<Any>>

    @POST("driver/duty")
    suspend fun updateDriverDuty(
        @Header("Authorization") bearerToken: String,
        @Body request: DriverDutyRequest
    ): Response<ApiResponse<Any>>
}

