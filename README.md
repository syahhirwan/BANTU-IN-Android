# BANTU-IN (Android)

Aplikasi mobile Android berbasis Kotlin untuk pencarian mitra layanan on-demand terdekat (Pijat, Cleaning Service, Listrik, dan Sol Sepatu) dengan pelacakan lokasi GPS, perhitungan rute jalan raya, manajemen pesanan aktif, serta fitur chat real-time.

## Tampilan Aplikasi

| Halaman Login | Halaman Customer |
| :---: | :---: |
| ![Login Page](docs/screenshoot/LOGIN_PAGE.jpeg) | ![Customer Page](docs/screenshoot/CUSTOMMER_PAGE.jpeg) |

| Halaman Akun | Dashboard Mitra |
| :---: | :---: |
| ![Account Page](docs/screenshoot/ACCOUNT_PAGE.jpeg) | ![Mitra Dashboard](docs/screenshoot/MITRA_DASHBOARD.jpeg) |

## Fitur Utama
- **Peta & Lokasi Real-Time:** Integrasi `osmdroid` dengan tile **Esri World Street Map** dan `LocationManager` untuk menampilkan posisi pengguna serta marker mitra di sekitar radius pencarian.
- **Kalkulasi Rute & Estimasi:** Menghitung jarak (`KM`) dan estimasi waktu tempuh (`Menit`) menggunakan layanan routing HeiGIT OpenRouteService (`driving-car`) dan menggambar `Polyline` di atas peta.
- **Alur Pesanan Aktif:** Menampilkan kartu status pesanan (`PENDING` / `ACCEPTED`) langsung di `MainActivity` dan akses cepat ke `ChatActivity`.
- **Komunikasi & Backend:** Terhubung dengan layanan backend Node.js/Socket.IO dan database MongoDB Atlas.

## Tech Stack
- **Mobile:** Kotlin, Android SDK, View/XML (`ConstraintLayout`, `CardView`), `osmdroid`, `Retrofit2`, `OkHttp3`
- **Routing & Maps:** HeiGIT OpenRouteService API, Esri World Street Map Tiles
- **Backend & Database:** Node.js, Socket.IO, MongoDB Atlas

## Konfigurasi Lokal & Keamanan
1. **ORS API Key:** Simpan token API di file `local.properties` pada root project (file ini sudah diabaikan Git):
   ```properties
   ORS_API_KEY=isi_token_ors_kamu_di_sini
   ```
   Akses nilainya melalui `BuildConfig.ORS_API_KEY` (hindari meletakkan token mentah langsung di source code pada repository publik).
2. **Backend / VPS:** Pastikan file `.env` dan folder `node_modules/` tidak ikut ter-commit ke repository.

## Struktur Project (Ringkas)
- `MainActivity.kt` — Inisialisasi peta, GPS, pencarian mitra terdekat, penggambaran rute, dan status pesanan aktif.
- `WorkerProfileActivity.kt` — Detail profil mitra dan pembuatan pesanan.
- `ChatActivity.kt` — Antarmuka chat pesanan.
- `AccountActivity.kt` — Informasi akun dan sesi pengguna.
