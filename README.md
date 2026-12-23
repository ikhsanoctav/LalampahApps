<p align="center">
  <img src="app/src/main/res/drawable/logo_lalampah_horizontal.png" alt="Logo Lalampah" width="520" />
</p>

# \uD83C\uDFDE\uFE0F Lalampah - Modern Android Kotlin Starter Project

**Lalampah** adalah project starter aplikasi Android modern berbasis **Kotlin** dan **Jetpack Compose** (Material 3) yang dibangun dengan standar **Clean Architecture** (MVVM).

> [!NOTE]
> **Status Prototipe:** Sistem ini masih bersifat prototipe karena masih memerlukan pengembangan lanjutan serta penyesuaian teknis dan operasional agar selaras dengan kondisi terkini di lapangan (seperti integrasi perangkat keras armada/head unit, validasi data koridor dan titik halte secara langsung, serta integrasi sistem pembayaran dan kebijakan operasional mitra terkait). Jika Anda tertarik untuk pengembangan lebih lanjut, kolaborasi, atau implementasi, silakan hubungi melalui Instagram [@ikhsanoctav](https://instagram.com/ikhsanoctav).

---

## \uD83D\uDE80 Fitur & Keunggulan

- **100% Jetpack Compose (Material 3)**: Desain deklaratif modern dengan dukungan Dynamic Theming (Light & Dark Mode) serta tipografi dan palet warna kustom.
- **Clean Architecture & MVVM**:
  - **`domain`**: Entities, Use Cases (`GetDestinationsUseCase`, `ToggleFavoriteUseCase`), dan Repository Interface yang independen dari framework.
  - **`data`**: Implementasi Repository dengan aliran data reaktif menggunakan Kotlin `StateFlow` dan Coroutines.
  - **`presentation`**: UI layer berbasis Compose dengan `Navigation Compose`, `ViewModel`, dan `UiState`.
- **Navigation Compose**: Alur multi-halaman lengkap (Beranda, Jelajah, Destinasi Tersimpan, Profil Pengguna, dan Halaman Detail Wisata).
- **Gradle Version Catalog (`libs.versions.toml`)**: Konfigurasi dependensi terpusat, modular, dan rapi sesuai rekomendasi resmi Google.
- **Coil Async Image**: Pemuatan gambar jaringan yang cepat dan efisien dengan caching otomatis.
- **Unit Testing**: Sudah dilengkapi contoh unit test untuk Use Case.

---

## \uD83D\uDCC2 Struktur Direktori

```text
d:/PROJECT/Lalampah/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── java/com/lalampah/app/
│   │   │   │   ├── LalampahApp.kt             # Application class
│   │   │   │   ├── MainActivity.kt            # Activity entrypoint
│   │   │   │   ├── data/                      # Data layer (Repository impl, Models)
│   │   │   │   │   └── repository/
│   │   │   │   │       └── DestinationRepositoryImpl.kt
│   │   │   │   ├── domain/                    # Business logic & Domain layer
│   │   │   │   │   ├── model/Destination.kt
│   │   │   │   │   ├── repository/DestinationRepository.kt
│   │   │   │   │   └── usecase/
│   │   │   │   │       ├── GetDestinationsUseCase.kt
│   │   │   │   │       └── ToggleFavoriteUseCase.kt
│   │   │   │   ├── presentation/              # Presentation / UI layer
│   │   │   │   │   ├── components/            # Reusable UI (Card, BottomBar, dll)
│   │   │   │   │   │   ├── DestinationCard.kt
│   │   │   │   │   │   └── LalampahBottomBar.kt
│   │   │   │   │   ├── navigation/            # Navigation routing & NavHost
│   │   │   │   │   │   ├── Screen.kt
│   │   │   │   │   │   └── AppNavHost.kt
│   │   │   │   │   ├── screens/               # Screen composables & ViewModels
│   │   │   │   │   │   ├── home/
│   │   │   │   │   │   │   ├── HomeScreen.kt
│   │   │   │   │   │   │   ├── HomeViewModel.kt
│   │   │   │   │   │   │   └── HomeUiState.kt
│   │   │   │   │   │   ├── explore/ExploreScreen.kt
│   │   │   │   │   │   ├── saved/SavedScreen.kt
│   │   │   │   │   │   ├── profile/ProfileScreen.kt
│   │   │   │   │   │   └── detail/DetailScreen.kt
│   │   │   │   └── ui/theme/                  # Material 3 Design Tokens
│   │   │   │       ├── Color.kt
│   │   │   │       ├── Theme.kt
│   │   │   │       └── Type.kt
│   │   │   └── res/                           # Icons, XML, and styles
│   │   └── test/                              # Unit Tests
│   │       └── java/com/lalampah/app/
│   │           └── GetDestinationsUseCaseTest.kt
│   └── build.gradle.kts                       # App module build config
├── gradle/
│   ├── libs.versions.toml                     # Version Catalog
│   └── wrapper/                               # Gradle wrapper binaries & configs
├── build.gradle.kts                           # Root build configuration
├── settings.gradle.kts                        # Gradle project settings
├── local.properties                           # Local Android SDK configuration
└── gradlew / gradlew.bat                      # Gradle wrapper executables
```

---

## \uD83D\uDEE0\uFE0F Cara Menjalankan Project

### Opsi 1: Menggunakan Android Studio (Disarankan)
1. Buka **Android Studio**.
2. Pilih **Open** (atau *File > Open*).
3. Arahkan ke folder: `d:\PROJECT\Lalampah`.
4. Tunggu Gradle Sync selesai (otomatis menggunakan SDK yang sudah terkonfigurasi di `local.properties`).
5. Pilih emulator atau device fisik Anda, lalu klik tombol **Run \u25B6\uFE0F** (`Shift + F10`).

### Opsi 2: Menggunakan Terminal / Command Line
Untuk menjalankan build atau unit test melalui command line (menggunakan Java dari Android Studio):

```powershell
# Set JAVA_HOME ke Java runtime Android Studio
$env:JAVA_HOME = "D:\INSTALLAN\jbr"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

# Jalankan Unit Test
.\gradlew.bat test

# Build Debug APK
.\gradlew.bat assembleDebug
```
APK hasil kompilasi akan berada di: `app/build/outputs/apk/debug/app-debug.apk`.
