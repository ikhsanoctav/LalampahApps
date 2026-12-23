<p align="center">
  <img src="app/src/main/res/drawable/logo_lalampah_horizontal.png" alt="Logo Lalampah" width="520" />
</p>

<h1 align="center">LALAMPAH — Aplikasi Mobile Penumpang Transit Kota Bandung</h1>

<p align="center">
  <strong>Layanan Lacak Mobilitas Pangangkutan Harian</strong><br/>
  Aplikasi Android resmi untuk penumpang angkutan umum perkotaan Kota Bandung dan Bandung Raya (<strong>Trans Metro Bandung / TMB</strong>, <strong>Trans Metro Pasundan / TMP</strong>, dan <strong>Perum DAMRI</strong>).
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Min%20SDK-Android%207.0%20(API%2024)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 24+" />
  <img src="https://img.shields.io/badge/Security-Argon2id%20%2B%20Biometric-1EA75A?style=flat-square" alt="Argon2id + Biometric" />
</p>

> [!NOTE]
> **Status Prototipe:** Sistem ini masih bersifat prototipe karena masih memerlukan pengembangan lanjutan serta penyesuaian teknis dan operasional agar selaras dengan kondisi terkini di lapangan (seperti integrasi perangkat keras armada/head unit, validasi data koridor dan titik halte secara langsung, serta integrasi sistem pembayaran dan kebijakan operasional mitra terkait). Jika Anda tertarik untuk pengembangan lebih lanjut, kolaborasi, atau implementasi, silakan hubungi melalui Instagram [@ikhsanoctav](https://instagram.com/ikhsanoctav).

---

## 🔗 Ekosistem Lalampah

| Komponen | Peran dalam Ekosistem | Repositori |
| :--- | :--- | :--- |
| **Lalampah-Web** | Portal publik, dashboard multi-role (5 peran), peta GIS telemetri, & REST API backend | [ikhsanoctav/Lalampah-Web](https://github.com/ikhsanoctav/Lalampah-Web) |
| **LalampahApps** *(Repo ini)* | Aplikasi Android penumpang untuk tracking bus, scan QRIS onboard, & tiket digital | [ikhsanoctav/LalampahApps](https://github.com/ikhsanoctav/LalampahApps) |
| **LalampahUI** | Aplikasi Head Unit / Display Kabin Bus untuk QRIS dinamis, info halte, & pengumuman suara | [ikhsanoctav/LalampahUI](https://github.com/ikhsanoctav/LalampahUI) |

---

## ✨ Fitur Utama

- **Pelacakan Bus Real-Time & Peta Bandung (`MainTrackingScreen`, `bandung_map.html`)**
  - Memantau posisi armada aktif, jalur koridor, serta titik halte secara langsung.
  - Pencarian rute & halte asal-tujuan (`SearchTripScreen`, `RuteScreen`, `DetailRuteScreen`).
- **Pembayaran Onboard QRIS & Tiket Digital (`QrisScannerScreen`, `DigitalTicketScreen`, `PaymentMethodScreen`)**
  - Pemindaian QR Code dinamis yang tampil pada layar Head Unit kabin bus (`LalampahUI`) menggunakan CameraX + ML Kit.
  - Tiket digital aktif dengan masa berlaku 2 jam (integrasi transit bebas biaya) serta riwayat perjalanan & transaksi (`TripHistoryScreen`, `TransactionDetailScreen`).
- **Keamanan Akun & Biometrik (`LoginScreen`, `BiometricUnlockScreen`, `SecurityAuthManager`)**
  - Login multi-metode (Email/NIP/User ID & Google Sign-In), verifikasi sidik jari (`androidx.biometric`), proteksi *brute-force lockout*, dan hashing password **Argon2id** (`m=65536, t=4, p=1` via BouncyCastle) yang selaras dengan backend `Lalampah-Web`.
- **Warta & Notifikasi Dishub (`NewsScreen`, `DetailNewsScreen`, `NotificationScreen`)**
  - Informasi rute baru, jadwal operasional, tarif terintegrasi, dan pengumuman resmi Dishub Kota Bandung.

---

## 🛠️ Teknologi yang Digunakan

- **Bahasa & UI**: Kotlin, Jetpack Compose (Material 3), Navigation Compose
- **Kamera & QR Scanner**: AndroidX CameraX, Google ML Kit Barcode Scanning
- **Networking**: Retrofit 2, OkHttp Logging Interceptor, Gson
- **Keamanan**: AndroidX Biometric, BouncyCastle (`Argon2id`)
- **Media & Gambar**: Coil Compose

---

## 🚀 Cara Menjalankan Project

### 1. Melalui Android Studio (Direkomendasikan)
1. Buka **Android Studio** → **Open** → arahkan ke folder `Lalampah`.
2. Tunggu hingga proses **Gradle Sync** selesai.
3. Pastikan backend `Lalampah-Web` sudah berjalan (default mengarah ke `http://10.0.2.2:8000/api/v1/` untuk emulator, atau sesuaikan base URL di `LalampahApiConfig.kt` untuk perangkat fisik).
4. Pilih emulator atau perangkat Android fisik, lalu klik **Run** (`Shift + F10`).

### 2. Melalui Terminal / Command Line

```powershell
# Jalankan Unit Test
.\gradlew.bat testDebugUnitTest

# Build Debug APK
.\gradlew.bat assembleDebug
```

Hasil kompilasi APK tersimpan di `app/build/outputs/apk/debug/app-debug.apk`.
