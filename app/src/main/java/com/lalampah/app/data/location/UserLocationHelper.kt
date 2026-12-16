package com.lalampah.app.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class DeviceLocation(
    val latitude: Double = -6.92186,
    val longitude: Double = 107.60678,
    val areaName: String = "Alun-Alun Bandung",
    val fullAddress: String = "Kota Bandung, Jawa Barat",
    val isLiveGps: Boolean = false,
    val isLoading: Boolean = false
)

object UserLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineLocation || coarseLocation
    }

    /**
     * Dapatkan lokasi real-time pengguna saat ini dari GPS perangkat
     */
    fun fetchCurrentLocation(
        context: Context,
        onLocationReceived: (DeviceLocation) -> Unit
    ) {
        if (!hasLocationPermission(context)) {
            // Jika izin belum diberikan, gunakan lokasi default Bandung dengan status false
            onLocationReceived(
                DeviceLocation(
                    latitude = -6.92186,
                    longitude = 107.60678,
                    areaName = "Kota Bandung",
                    fullAddress = "Izin lokasi diperlukan untuk GPS",
                    isLiveGps = false,
                    isLoading = false
                )
            )
            return
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (locationManager == null) {
            onLocationReceived(DeviceLocation(isLiveGps = false))
            return
        }

        try {
            // Cek apakah GPS atau Network Provider aktif
            val isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val isNetworkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            var lastKnown: Location? = null
            if (isGpsEnabled) {
                lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            }
            if (lastKnown == null && isNetworkEnabled) {
                lastKnown = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            }

            // Jika ada lokasi terakhir yang tersimpan, gunakan langsung sambil menunggu update akurat
            if (lastKnown != null) {
                reverseGeocode(context, lastKnown.latitude, lastKnown.longitude) { area, fullAddr ->
                    onLocationReceived(
                        DeviceLocation(
                            latitude = lastKnown.latitude,
                            longitude = lastKnown.longitude,
                            areaName = area,
                            fullAddress = fullAddr,
                            isLiveGps = true,
                            isLoading = false
                        )
                    )
                }
            }

            // Daftarkan listener untuk pembaharuan lokasi real-time
            val singleUpdateListener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    locationManager.removeUpdates(this)
                    reverseGeocode(context, location.latitude, location.longitude) { area, fullAddr ->
                        onLocationReceived(
                            DeviceLocation(
                                latitude = location.latitude,
                                longitude = location.longitude,
                                areaName = area,
                                fullAddress = fullAddr,
                                isLiveGps = true,
                                isLoading = false
                            )
                        )
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }

            if (isGpsEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    3000L,
                    5f,
                    singleUpdateListener,
                    Looper.getMainLooper()
                )
            } else if (isNetworkEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    3000L,
                    5f,
                    singleUpdateListener,
                    Looper.getMainLooper()
                )
            }
        } catch (e: SecurityException) {
            onLocationReceived(DeviceLocation(isLiveGps = false))
        } catch (e: Exception) {
            onLocationReceived(DeviceLocation(isLiveGps = false))
        }
    }

    /**
     * Mengubah koordinat Latitude & Longitude menjadi nama wilayah nyata (Kecamatan/Kelurahan/Kota)
     */
    private fun reverseGeocode(
        context: Context,
        lat: Double,
        lng: Double,
        callback: (areaName: String, fullAddress: String) -> Unit
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val geocoder = Geocoder(context, Locale("id", "ID"))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    geocoder.getFromLocation(lat, lng, 1) { addresses ->
                        val address = addresses.firstOrNull()
                        val area = address?.subLocality
                            ?: address?.locality
                            ?: address?.subAdminArea
                            ?: "Bandung"
                        val full = address?.getAddressLine(0)
                            ?: "$area, Kota Bandung"

                        CoroutineScope(Dispatchers.Main).launch {
                            callback(area, full)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(lat, lng, 1)
                    val address = addresses?.firstOrNull()
                    val area = address?.subLocality
                        ?: address?.locality
                        ?: address?.subAdminArea
                        ?: "Bandung"
                    val full = address?.getAddressLine(0)
                        ?: "$area, Kota Bandung"

                    withContext(Dispatchers.Main) {
                        callback(area, full)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    callback("Bandung", "Kota Bandung, Jawa Barat")
                }
            }
        }
    }
}
