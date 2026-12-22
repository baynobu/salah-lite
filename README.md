# salah-lite

Aplikasi Android **waktu sholat** dan **kompas arah kiblat** yang ringan, **100% offline**, **tanpa iklan**, **tanpa login**, dan **tanpa izin internet**.

Dibangun dengan kombinasi **Rust** (mesin perhitungan astronomi Kemenag RI, arah kiblat, dan validasi input) dan **Kotlin + Jetpack Compose** (antarmuka Android native, sensor kompas, lokasi GPS/manual, dan notifikasi lokal).

## Fitur Utama

- **Waktu sholat real-time (100% offline)** — dihitung lokal menggunakan standar **Kemenag RI** (Subuh 20°, Isya 18°, Ashar Syafi'i, ihtiyati +2 menit) dengan hitung mundur menuju waktu sholat berikutnya.
- **Lokasi otomatis & manual** — GPS (`ACCESS_COARSE_LOCATION`) atau pilih manual dari daftar kota/kabupaten di Indonesia (offline JSON).
- **Notifikasi lokal tanpa Firebase** — teks saja (tanpa audio adzan), otomatis 15 menit sebelum waktu sholat dan saat masuk waktu. Dapat dimatikan/dinyalakan kapan saja.
- **Kompas kiblat offline** — sudut *great-circle azimuth* ke Ka'bah (`21.422487° N, 39.826206° E`) dari Rust + sensor magnetometer/akselerometer Android lengkap dengan indikator akurasi dan panduan kalibrasi.
- **Tema gelap & terang** — mengikuti preferensi sistem atau toggle manual.
- **Tanpa database** — preferensi disimpan lokal secara atomik menggunakan Jetpack DataStore; daftar kota berupa JSON statis *read-only*.

## Struktur Proyek

```text
salah-lite/
├── docs/                  # Source of truth (PRD, arsitektur, rumus, keamanan, tasks)
├── rust/                  # Crate Rust salah-core (astronomi, kiblat, scheduler, JNI)
├── android/               # Aplikasi Android native (Kotlin + Jetpack Compose)
├── .github/workflows/     # CI pipeline (Rust test/clippy/audit & Android build)
├── AGENTS.md              # Panduan kontribusi & konvensi repo
├── LICENSE                # MIT License
└── README.md
```

## Dokumentasi (*Source of Truth*)

- [PRD](docs/PRD.md)
- [Arsitektur](docs/ARCHITECTURE.md)
- [Spesifikasi Perhitungan](docs/CALCULATION_SPEC.md)
- [Keamanan & Hardening](docs/SECURITY.md)
- [Daftar Tugas](docs/TASKS.md)
- [Handoff Pengembangan Berikutnya](docs/HANDOFF.md)

## Build & Menjalankan

### Prasyarat
- Rust (`rustup`, `cargo`, target `aarch64-linux-android`, `armv7-linux-androideabi`, `x86_64-linux-android`)
- `cargo-ndk` (`cargo install cargo-ndk`)
- JDK 17+ (atau JBR bawaan Android Studio) & Android SDK (Platform 35, NDK 28+)
- *(Ukuran release APK ter-minify R8 + 3 ABI Rust: **~2.1 MB**)*

### 1. Uji Core Rust
```bash
cd rust
cargo test
```

### 2. Kompilasi Library Native Rust untuk Android
```bash
cd rust
cargo ndk -t arm64-v8a -t armeabi-v7a -t x86_64 -o ../android/app/src/main/jniLibs build --release
```

### 3. Build APK Android
```bash
cd android
./gradlew assembleDebug
```

## Alur Branching Git

- `main` — branch stabil siap rilis (tidak commit langsung ke `main`).
- `develop` — branch integrasi pengembangan aktif.
- `feat/*`, `docs/*`, `fix/*`, `ci/*` — branch kerja atomic per modul, digabung ke `develop` melalui Pull Request / `--no-ff` merge.

## Lisensi

[MIT](LICENSE)
