package com.lalampah.app.data.api.models

import com.google.gson.annotations.SerializedName

// Generic Response Wrapper
data class ApiResponse<T>(
    @SerializedName("status") val status: String,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: T? = null,
    @SerializedName("items") val items: List<CampaignBannerDto>? = null,
    @SerializedName("count") val count: Int? = null
)

// Auth Requests & Responses
data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class GoogleLoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("name") val name: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class RegisterRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("phone") val phone: String? = null
)

data class AuthResponse(
    @SerializedName("status") val status: String,
    @SerializedName("message") val message: String?,
    @SerializedName("token") val token: String?,
    @SerializedName("user") val user: UserDto?
)

data class UserDto(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("username") val username: String? = null,
    @SerializedName("email") val email: String,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("role") val role: String? = null,
    @SerializedName("main_region") val mainRegion: String? = null,
    @SerializedName("birth_date") val birthDate: String? = null,
    @SerializedName("birth_place") val birthPlace: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class UpdateProfileRequest(
    @SerializedName("name") val name: String,
    @SerializedName("username") val username: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("birth_date") val birthDate: String? = null,
    @SerializedName("birth_place") val birthPlace: String? = null,
    @SerializedName("main_region") val mainRegion: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class ProfileResponse(
    @SerializedName("status") val status: String,
    @SerializedName("user") val user: UserDto
)

// Transit Route DTOs
data class RouteDto(
    @SerializedName("id") val id: Long,
    @SerializedName("code") val code: String,
    @SerializedName("name") val name: String,
    @SerializedName("origin") val origin: String,
    @SerializedName("destination") val destination: String,
    @SerializedName("fare") val fare: Long,
    @SerializedName("color_hex") val colorHex: String?,
    @SerializedName("operating_hours") val operatingHours: String?,
    @SerializedName("service_type") val serviceType: String?,
    @SerializedName("is_active") val isActive: Any?,
    @SerializedName("stops_count") val stopsCount: Int = 0,
    @SerializedName("buses_count") val busesCount: Int = 0,
    @SerializedName("stops") val stops: List<StopDto>? = null,
    @SerializedName("buses") val buses: List<BusDto>? = null
)

data class StopDto(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("sequence_order") val sequenceOrder: Int,
    @SerializedName("has_shelter") val hasShelter: Any?
)

// Bus DTOs
data class BusDto(
    @SerializedName("id") val id: Long,
    @SerializedName("plate_number") val plateNumber: String,
    @SerializedName("operator_name") val operatorName: String?,
    @SerializedName("driver_name") val driverName: String?,
    @SerializedName("driver_id") val driverId: Long? = null,
    @SerializedName("current_lat") val currentLat: Double,
    @SerializedName("current_lng") val currentLng: Double,
    @SerializedName("current_passengers") val currentPassengers: Int = 0,
    @SerializedName("capacity") val capacity: Int = 40,
    @SerializedName("status") val status: String = "active",
    @SerializedName("kir_expiry_date") val kirExpiryDate: String? = null,
    @SerializedName("payment_qr_code") val paymentQrCode: String? = null,
    @SerializedName("route") val route: SimpleRouteDto? = null
)

data class BusBarcodeDto(
    @SerializedName("bus_id") val busId: Long,
    @SerializedName("plate_number") val plateNumber: String,
    @SerializedName("operator_name") val operatorName: String?,
    @SerializedName("driver_name") val driverName: String?,
    @SerializedName("route") val route: SimpleRouteDto?,
    @SerializedName("barcode_payload") val barcodePayload: String,
    @SerializedName("fare") val fare: Long = 5000L
)

data class BusTelematicsRequest(
    @SerializedName("plate_number") val plateNumber: String? = null,
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("current_passengers") val currentPassengers: Int? = null,
    @SerializedName("speed_kmh") val speedKmh: Double? = null,
    @SerializedName("status") val status: String? = null
)

data class SimpleRouteDto(
    @SerializedName("id") val id: Long,
    @SerializedName("code") val code: String,
    @SerializedName("name") val name: String,
    @SerializedName("origin") val origin: String? = null,
    @SerializedName("destination") val destination: String? = null,
    @SerializedName("color_hex") val colorHex: String?,
    @SerializedName("fare") val fare: Long? = null
)

// News Article DTOs
data class NewsArticleDto(
    @SerializedName("id") val id: Long,
    @SerializedName("title") val title: String,
    @SerializedName("category") val category: String?,
    @SerializedName("author") val author: String?,
    @SerializedName("read_time") val readTime: String?,
    @SerializedName("summary") val summary: String?,
    @SerializedName("content") val content: String?,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("published_at") val publishedAt: String?
)

// Ticket Purchase DTOs
data class PurchaseTicketRequest(
    @SerializedName("route_code") val routeCode: String,
    @SerializedName("payment_method") val paymentMethod: String = "QRIS",
    @SerializedName("bus_id") val busId: Long? = null,
    @SerializedName("barcode_payload") val barcodePayload: String? = null
)

data class PayBusBarcodeRequest(
    @SerializedName("barcode_payload") val barcodePayload: String,
    @SerializedName("payment_method") val paymentMethod: String? = null
)

data class TicketDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("ticket_code") val ticketCode: String,
    @SerializedName("fare") val fare: Long,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("status") val status: String,
    @SerializedName("issued_at") val issuedAt: String?,
    @SerializedName("valid_until") val validUntil: String?,
    @SerializedName("route") val route: SimpleRouteDto?,
    @SerializedName("bus") val bus: BusDto? = null
)

// Ticket Validation DTOs
data class ValidateTicketRequest(
    @SerializedName("ticket_code") val ticketCode: String,
    @SerializedName("bus_id") val busId: Long? = null
)

data class ValidateTicketResponse(
    @SerializedName("status") val status: String,
    @SerializedName("code") val code: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("ticket_code") val ticketCode: String? = null,
    @SerializedName("status_tiket") val statusTiket: String? = null,
    @SerializedName("data") val data: ValidateTicketData? = null
)

data class ValidateTicketData(
    @SerializedName("ticket_code") val ticketCode: String? = null,
    @SerializedName("passenger_name") val passengerName: String? = null,
    @SerializedName("route") val route: SimpleRouteDto? = null,
    @SerializedName("bus_passenger_count") val busPassengerCount: Int? = null,
    @SerializedName("scanned_at") val scannedAt: String? = null
)

// Driver Operation DTOs
data class DriverSosRequest(
    @SerializedName("bus_id") val busId: Long,
    @SerializedName("reason") val reason: String? = null
)

data class DriverDutyRequest(
    @SerializedName("bus_id") val busId: Long,
    @SerializedName("action") val action: String // "start" or "stop"
)

// Campaign / Promotional Banner DTO
data class CampaignBannerDto(
    @SerializedName("id") val id: Long,
    @SerializedName("placement") val placement: String?,
    @SerializedName("badge_text") val badgeText: String,
    @SerializedName("tag") val tag: String?,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("target_route_code") val targetRouteCode: String?,
    @SerializedName("bg_color_start") val bgColorStart: String?,
    @SerializedName("bg_color_end") val bgColorEnd: String?,
    @SerializedName("is_active") val isActive: Boolean = true
)

