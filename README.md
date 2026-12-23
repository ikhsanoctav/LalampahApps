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

## 📖 Apa itu LALAMPAH?

**LALAMPAH** (*Layanan Lacak Mobilitas Pangangkutan Harian*) — yang juga terinspirasi dari kata bahasa Sunda *"lalampah"* (perjalanan/bepergian) — adalah ekosistem platform transportasi publik cerdas (*smart mobility*) yang dirancang untuk layanan angkutan umum perkotaan Kota Bandung dan Bandung Raya, mencakup **Trans Metro Bandung (TMB)**, **Trans Metro Pasundan (TMP)**, dan **Perum DAMRI**.

Platform ini hadir untuk menjawab tantangan utama pengguna maupun pengelola transportasi publik di lapangan: mulai dari ketidakpastian posisi dan waktu kedatangan bus di halte, kemudahan transaksi non-tunai di dalam armada, hingga kebutuhan pemantauan operasional armada secara real-time oleh Dinas Perhubungan (Dishub), operator, petugas halte, dan pengemudi.

Dalam satu ekosistem terintegrasi, **LALAMPAH** menghubungkan tiga bagian utama:
- **Pusat Kendali & Portal Web (`Lalampah-Web`):** Menyediakan peta pemantauan telemetri GPS secara langsung, manajemen koridor dan titik halte berbasis GIS, dashboard khusus untuk 5 peran pengguna, serta REST API sebagai penghubung seluruh layanan.
- **Aplikasi Penumpang (`LalampahApps`):** Memudahkan warga memantau pergerakan bus terdekat di peta, mencari rute antar-halte, membayar ongkos via QRIS onboard, dan menyimpan tiket digital aktif (termasuk integrasi transit bebas biaya 2 jam).
- **Layar Kabin Bus (`LalampahUI`):** Head Unit di dalam bus yang menampilkan QRIS pembayaran dinamis, informasi halte berikutnya beserta jarak dan estimasi waktu tiba, serta pengumuman suara otomatis di kabin.

---

## 🔗 Ekosistem Lalampah

| Komponen | Peran dalam Ekosistem | Repositori |
| :--- | :--- | :--- |
| **Lalampah-Web** | Portal publik, dashboard multi-role (5 peran), peta GIS telemetri, & REST API backend | [ikhsanoctav/Lalampah-Web](https://github.com/ikhsanoctav/Lalampah-Web) |
| **LalampahApps** *(Repo ini)* | Aplikasi Android penumpang untuk tracking bus, scan QRIS onboard, & tiket digital | [ikhsanoctav/LalampahApps](https://github.com/ikhsanoctav/LalampahApps) |
| **LalampahUI** | Aplikasi Head Unit / Display Kabin Bus untuk QRIS dinamis, info halte, & pengumuman suara | [ikhsanoctav/LalampahUI](https://github.com/ikhsanoctav/LalampahUI) |

---

## 🔄 Alur Kerja dalam Ekosistem

1. **Sinkronisasi Data Transit:** Aplikasi mengambil daftar koridor, halte, posisi bus real-time, berita Dishub, dan status tiket dari REST API **Lalampah-Web** (`/api/v1/`).
2. **Perencanaan & Pelacakan Perjalanan:** Penumpang mencari rute asal–tujuan, melihat estimasi kedatangan bus terdekat, dan memantau posisi armada di peta Bandung interaktif.
3. **Pembayaran Onboard QRIS:** Saat naik ke dalam bus, penumpang memindai QR Code dinamis yang tampil di layar kabin **LalampahUI** menggunakan kamera aplikasi.
4. **Konfirmasi Instan:** Backend memvalidasi pembayaran, menerbitkan tiket digital aktif (berlaku integrasi transit 2 jam bebas biaya), dan mengirim notifikasi ke layar kabin **LalampahUI** serta dashboard pengemudi/operator di **Lalampah-Web**.

---

## ✨ Fitur Utama Aplikasi Penumpang

### 1. Pelacakan Bus Real-Time & Peta Bandung (`MainTrackingScreen`, `InteractiveTransitMap`)
- Menampilkan pergerakan posisi armada bus aktif (TMB, TMP, DAMRI) secara langsung di peta interaktif (`bandung_map.html`).
- Informasi jalur koridor berwarna, daftar halte pemberhentian, dan kapasitas kursi bus.
- Pencarian perjalanan berdasarkan halte asal & tujuan (`SearchTripScreen`, `RuteScreen`, `DetailRuteScreen`).

### 2. Pembayaran Onboard QRIS & Tiket Digital (`QrisScannerScreen`, `DigitalTicketScreen`, `PaymentMethodScreen`)
- Pemindaian QR Code bus secara cepat menggunakan **CameraX** dan **Google ML Kit Barcode Scanning** (lengkap dengan kontrol lampu *torch*).
- Tiket digital aktif (`ActiveTicketDrawer`, `DigitalTicketScreen`) dengan kode tiket resmi, status aktif, dan informasi masa berlaku **Transit 2 Jam Bebas Biaya**.
- Riwayat perjalanan dan rincian transaksi (`TripHistoryScreen`, `TransactionDetailScreen`).

### 3. Keamanan Akun & Autentikasi (`LoginScreen`, `BiometricUnlockScreen`, `SecurityAuthManager`)
- Mendukung login dengan **Email / NIP / User ID**, **Google Sign-In**, serta pembukaan kunci cepat menggunakan **Biometrik / Sidik Jari** (`androidx.biometric`).
- Proteksi *brute-force lockout* (pembatasan percobaan gagal login + hitung mundur).
- Penyimpanan hash kata sandi menggunakan **Argon2id** (`m=65536, t=4, p=1` melalui BouncyCastle) dengan *salt* acak kriptografis 16-byte yang selaras dengan backend **Lalampah-Web** (serta migrasi otomatis dari hash lama saat login).

### 4. Warta, Notifikasi & Profil (`NewsScreen`, `NotificationScreen`, `ProfileScreen`, `EditProfileScreen`)
- Berita resmi dan pengumuman operasional dari Dishub Kota Bandung (`NewsScreen`, `DetailNewsScreen`).
- Pusat notifikasi perjalanan & transaksi (`NotificationScreen`).
- Manajemen profil penumpang (`ProfileScreen`, `EditProfileScreen`) yang tersinkronisasi ke server.

---

## 📂 Struktur Direktori

```text
Lalampah/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── assets/
│   │   │   │   └── bandung_map.html             # Peta interaktif Bandung Raya
│   │   │   ├── java/com/lalampah/app/
│   │   │   │   ├── LalampahApp.kt               # Application entrypoint
│   │   │   │   ├── MainActivity.kt              # Single-Activity Compose host
│   │   │   │   ├── data/
│   │   │   │   │   ├── api/                     # Retrofit client, endpoint & sync repo
│   │   │   │   │   ├── location/                # Helper lokasi GPS pengguna
│   │   │   │   │   ├── model/                   # Model berita, notifikasi, & rute
│   │   │   │   │   └── repository/              # AuthSessionManager, SecurityAuthManager (Argon2id), dll.
│   │   │   │   ├── domain/                      # Entities, Repository interface, & UseCases
│   │   │   │   ├── ui/
│   │   │   │   │   ├── components/              # ActiveTicketDrawer, BatikOrnaments, QRISDialog, Map, dll.
│   │   │   │   │   ├── navigation/              # AppNavigation & Screen routes
│   │   │   │   │   ├── screens/                 # Splash, Onboarding, Login, Home, Rute, Scanner, Tiket, Profil
│   │   │   │   │   └── theme/                   # Color.kt, Theme.kt, Type.kt (Brand Lalampah)
│   │   │   └── res/                             # Drawable Batik Megamendung, logo, & resource XML
│   │   └── test/                                # Unit Tests (UseCase & SecurityAuthManagerTest)
│   └── build.gradle.kts
├── gradle/libs.versions.toml                    # Version Catalog dependensi
└── gradlew / gradlew.bat
```

---

## 🌐 Integrasi REST API (`LalampahApiService`)

Aplikasi terhubung ke backend **Lalampah-Web** (`/api/v1/`) dengan endpoint utama:
- **Autentikasi:** `POST auth/login`, `POST auth/google`, `POST auth/register`, `GET/PUT auth/profile`, `POST auth/logout`
- **Data Transit Publik:** `GET routes`, `GET routes/{code}`, `GET buses/live`, `GET buses`

---

## 🛠️ Teknologi yang Digunakan

- **Bahasa & UI:** Kotlin 2.2, Jetpack Compose (Material 3), Navigation Compose
- **Kamera & QR Scanner:** AndroidX CameraX 1.4, Google ML Kit Barcode Scanning
- **Networking:** Retrofit 2.11, OkHttp Logging Interceptor, Gson
- **Keamanan:** AndroidX Biometric, BouncyCastle (`Argon2id`)
- **Media & Gambar:** Coil Compose

---

## 🚀 Cara Menjalankan Project

### 1. Melalui Android Studio (Direkomendasikan)
1. Buka **Android Studio** → **Open** → arahkan ke folder `Lalampah`.
2. Tunggu hingga proses **Gradle Sync** selesai.
3. Pastikan backend **Lalampah-Web** sudah berjalan (default untuk emulator mengarah ke `http://10.0.2.2:8000/api/v1/`; untuk perangkat fisik, sesuaikan base URL di `LalampahApiConfig.kt`).
4. Pilih emulator atau perangkat Android fisik, lalu klik **Run** (`Shift + F10`).

### 2. Melalui Terminal / Command Line

```powershell
# Jalankan Unit Test (termasuk verifikasi Argon2id)
.\gradlew.bat testDebugUnitTest

# Build Debug APK
.\gradlew.bat assembleDebug
```

Hasil kompilasi APK tersimpan di `app/build/outputs/apk/debug/app-debug.apk`.
