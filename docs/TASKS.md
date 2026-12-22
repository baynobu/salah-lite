# Daftar Tugas (Tasks) — salah-lite

## Phase 1: Foundation & Source of Truth
- [x] Rename folder proyek menjadi `salah-lite`
- [x] Inisialisasi Git & sambungkan remote `https://github.com/baynobu/salah-lite.git`
- [x] Setup alur branching (`main`, `develop`, `docs/*`, `feat/*`, `ci/*`)
- [x] Buat dokumentasi *source of truth* (`AGENTS.md`, `PRD.md`, `ARCHITECTURE.md`, `CALCULATION_SPEC.md`, `SECURITY.md`)

## Phase 2: Rust Core (`rust/salah-core`)
- [x] Setup crate `salah-core` dengan profile release hardened
- [x] Implementasi `validation.rs` (bounds check & finite guard)
- [x] Implementasi `astronomy.rs` (rumus Kemenag RI + ihtiyati 2 menit)
- [x] Implementasi `qibla.rs` (*great-circle azimuth* & jarak Haversine ke Ka'bah)
- [x] Implementasi `scheduler.rs` (waktu sholat berikutnya, countdown, pengingat 15 menit)
- [x] Implementasi `jni_bridge.rs` (antarmuka aman untuk Android Kotlin)
- [x] Tambah unit test untuk kota besar Indonesia & edge cases (5/5 lolos)
- [x] Commit `rust/Cargo.lock` agar build deterministik

## Phase 3: Android App (`android/`)
- [x] Setup Gradle Kotlin DSL & `libs.versions.toml`
- [x] Migrasi `kotlinOptions` ke `compilerOptions` (menghilangkan warning deprecation)
- [x] Konfigurasi `AndroidManifest.xml` (zero `INTERNET`, minimal permission, exported hardening) & `proguard-rules.pro`
- [x] Tambah dataset offline `assets/indonesia_cities.json` (82 kota/kabupaten Indonesia)
- [x] Implementasi `SalahCoreBridge.kt` (JNI wrapper)
- [x] Implementasi `PreferencesRepository.kt` (Jetpack DataStore tanpa database)
- [x] Implementasi `PrayerAlarmScheduler.kt`, `PrayerAlarmReceiver.kt`, dan `BootReceiver.kt`
- [x] Implementasi `QiblaCompassSensor.kt` (rotation vector + fallback accelerometer/magnetometer)
- [x] Implementasi UI Compose: Layar Sholat, Layar Kiblat, Layar Pengaturan, Tema Gelap/Terang

## Phase 4: CI, Kualitas & Verifikasi Akhir
- [x] Tambah GitHub Actions workflow `.github/workflows/ci.yml`
- [x] Verifikasi lokal `cargo test` & build APK (`app-debug.apk` sudah diuji berjalan)
- [x] Verifikasi `cargo fmt`, `cargo clippy`, dan build APK release (R8 minify, `~2.10 MB`)
- [x] Sign release APK (`salah-lite-v0.1.0.apk` siap rilis, keystore tersimpan di luar repo)
- [x] Tambah panduan handoff `docs/HANDOFF.md` untuk sesi pengembangan berikutnya
- [x] Push `main` (README bootstrap) dan `develop` (seluruh atomic commits) ke GitHub
- [ ] Buka Pull Request dari `develop` ke `main` di GitHub & publish Release `v0.1.0` (dilakukan pemilik repo)
