# Keamanan & Security Hardening — salah-lite

Dokumen ini mencatat seluruh ancaman relevan (*threat model* ringan) dan kontrol keamanan yang diterapkan pada `salah-lite`.

## 1. Profil Privasi & Permukaan Serangan
Karena aplikasi **tidak memiliki backend, tidak memiliki login, dan tidak memakai iklan**, permukaan serangan utamanya adalah:
- Izin OS yang berlebihan (*over-privileged app*).
- *Crash*/undefined behavior dari input JNI atau data lokasi korup.
- Eksposur komponen Android (*exported receivers/activities*).
- *Supply-chain* dependensi pihak ketiga.

## 2. Kontrol Hardening yang Diterapkan

### A. Android Manifest & OS Permissions
- **NO `INTERNET` permission** — aplikasi secara struktural tidak dapat mengirim data keluar perangkat.
- `android:allowBackup="false"` — mencegah salinan data preferensi ke cloud backup pihak ketiga tanpa kontrol.
- `android:usesCleartextTraffic="false"` — pertahanan berlapis meski tidak memakai jaringan.
- Hanya meminta izin minimal:
  - `ACCESS_COARSE_LOCATION` (opsional, hanya saat user mengaktifkan lokasi otomatis).
  - `POST_NOTIFICATIONS` (Android 13+, opsional).
  - `SCHEDULE_EXACT_ALARM` (Android 12+, dengan fallback *inexact alarm* jika ditolak).
  - `RECEIVE_BOOT_COMPLETED` (untuk menjadwalkan ulang alarm lokal).
- Seluruh komponen internal (`PrayerAlarmReceiver`) diberi `android:exported="false"`. Hanya `MainActivity` (`LAUNCHER`) dan `BootReceiver` (`BOOT_COMPLETED`) yang diekspor dengan *intent filter* ketat.

### B. Rust Memory & Panic Safety
- `#![forbid(unsafe_code)]` pada modul logika murni (`validation`, `astronomy`, `qibla`, `scheduler`). Blok `unsafe` hanya diisolasi minimal di `jni_bridge.rs` sesuai kontrak JNI.
- `#![deny(clippy::unwrap_used, clippy::expect_used)]` di `lib.rs` agar tidak ada panic tidak terduga yang menjatuhkan aplikasi Android.
- Validasi ketat di batas input: `latitude ∈ [-90, 90]`, `longitude ∈ [-180, 180]`, nilai harus `is_finite()`, tahun `1970..=2100`, bulan `1..=12`, hari `1..=31`, dan offset zona waktu `[-12.0, 14.0]`.
- Semua error JNI ditangkap secara aman dan dikembalikan sebagai objek JSON `{ "error": "..." }` alih-alih melempar *panic* lintas FFI.

### C. Build & Release Hardening
- `isMinifyEnabled = true` & `isShrinkResources = true` dengan aturan ProGuard/R8 ketat (`proguard-rules.pro`).
- `Cargo.toml` release profile mengaktifkan `lto = true`, `opt-level = "s"`, `strip = true`, dan `panic = "abort"`.
- Lockfile (`Cargo.lock`) & Gradle Version Catalog (`libs.versions.toml`) menjaga build tetap deterministik.

### D. Supply-Chain & CI
- GitHub Actions menjalankan `cargo test`, `cargo clippy`, `cargo audit`, dan Android Lint/build secara otomatis pada setiap Push & Pull Request ke `main`/`develop`.
