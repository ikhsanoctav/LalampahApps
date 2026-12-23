<p align="center">
  <img src="app/src/main/res/drawable/logo_lalampah_horizontal.png" alt="Logo Lalampah" width="520" />
</p>

# 🚌 LALAMPAH — Aplikasi Mobile Penumpang Transit Terpadu Kota Bandung

**LALAMPAH** (*Layanan Lacak Mobilitas Pangangkutan Harian*) adalah aplikasi Android resmi untuk penumpang angkutan umum perkotaan Kota Bandung dan Bandung Raya (**Trans Metro Bandung / TMB**, **Trans Metro Pasundan / TMP**, dan **DAMRI**).

Aplikasi ini dibangun menggunakan **Kotlin** dan **Jetpack Compose (Material 3)** serta terintegrasi langsung dengan ekosistem backend **[Lalampah-Web](https://github.com/ikhsanoctav/Lalampah-Web)** dan display kabin bus **[LalampahUI](https://github.com/ikhsanoctav/LalampahUI)** untuk menghadirkan pengalaman naik transportasi umum yang lebih pasti, cepat, dan terhubung.

> [!NOTE]
> **Status Prototipe:** Sistem ini masih bersifat prototipe karena masih memerlukan pengembangan lanjutan serta penyesuaian teknis dan operasional agar selaras dengan kondisi terkini di lapangan (seperti integrasi perangkat keras armada/head unit, validasi data koridor dan titik halte secara langsung, serta integrasi sistem pembayaran dan kebijakan operasional mitra terkait). Jika Anda tertarik untuk pengembangan lebih lanjut, kolaborasi, atau implementasi, silakan hubungi melalui Instagram [@ikhsanoctav](https://instagram.com/ikhsanoctav).

---

## ✨ Fitur Utama Aplikasi Penumpang

- **Pelacakan Bus Real-Time & Peta Bandung Interaktif (`MainTrackingScreen`, `bandung_map.html`)**
  - Memantau posisi armada bus aktif, rute koridor, dan titik halte di Kota Bandung secara langsung.
  - Pencarian perjalanan berdasarkan halte asal dan tujuan (`SearchTripScreen`, `RuteScreen`, `DetailRuteScreen`).
- **Pembayaran Onboard QRIS & Tiket Digital (`QrisScannerScreen`, `DigitalTicketScreen`, `PaymentMethodScreen`)**
  - Scan QR Code yang tampil di layar Head Unit bus (`LalampahUI`) untuk pembayaran instan.
  - Tiket digital aktif dengan informasi masa berlaku (integrasi transit bebas biaya dalam 2 jam) serta riwayat transaksi & perjalanan (`TripHistoryScreen`, `TransactionDetailScreen`).
- **Autentikasi Aman & Biometrik (`LoginScreen`, `BiometricUnlockScreen`, `SecurityAuthManager`)**
  - Mendukung login akun, Google Sign-In, pembukaan kunci biometrik (sidik jari), proteksi *brute-force lockout*, dan hashing password **Argon2id** (selaras dengan backend `Lalampah-Web`).
- **Berita & Notifikasi Layanan Dishub (`NewsScreen`, `DetailNewsScreen`, `NotificationScreen`)**
  - Informasi rute baru, jadwal operasional, tarif integrasi, dan pengumuman resmi Dishub Kota Bandung.

---

## 🔗 Ekosistem Lalampah

1. **[Lalampah-Web](https://github.com/ikhsanoctav/Lalampah-Web)** — Portal web publik, dashboard operasional multi-role (Superadmin Dishub, Operator Armada, Petugas Halte, Pengemudi, Penumpang), dan REST API backend (Laravel + React).
2. **[LalampahApps](https://github.com/ikhsanoctav/LalampahApps)** *(Repositori ini)* — Aplikasi mobile Android untuk penumpang komuter.
3. **[LalampahUI](https://github.com/ikhsanoctav/LalampahUI)** — Aplikasi Head Unit / Display Kabin Bus untuk QRIS dinamis, indikator halte berikutnya, dan pengumuman suara otomatis.

---

## 🛠️ Cara Menjalankan Project

### Opsi 1: Menggunakan Android Studio (Disarankan)
1. Buka **Android Studio**.
2. Pilih **Open** (*File > Open*) dan arahkan ke folder `Lalampah`.
3. Tunggu Gradle Sync selesai.
4. Pilih emulator atau perangkat Android fisik, lalu klik **Run** (`Shift + F10`).

### Opsi 2: Menggunakan Terminal / Command Line

```powershell
# Jalankan Unit Test
.\gradlew.bat testDebugUnitTest

# Build Debug APK
.\gradlew.bat assembleDebug
```

APK hasil kompilasi akan berada di `app/build/outputs/apk/debug/app-debug.apk`.
