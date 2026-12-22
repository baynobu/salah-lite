# Daftar Tugas (Tasks) — salah-lite

## Phase 1: Foundation & Source of Truth
- [x] Rename folder proyek menjadi `salah-lite`
- [x] Inisialisasi Git & sambungkan remote `https://github.com/baynobu/salah-lite.git`
- [x] Setup alur branching (`main`, `develop`, `docs/*`, `feat/*`, `ci/*`)
- [x] Buat dokumentasi *source of truth* (`AGENTS.md`, `PRD.md`, `ARCHITECTURE.md`, `CALCULATION_SPEC.md`, `SECURITY.md`)

## Phase 2: Rust Core (`rust/salah-core`)
- [ ] Setup crate `salah-core` dengan profile release hardened
- [ ] Implementasi `validation.rs` (bounds check & finite guard)
- [ ] Implementasi `astronomy.rs` (rumus Kemenag RI + ihtiyati 2 menit)
- [ ] Implementasi `qibla.rs` (*great-circle azimuth* & jarak Haversine ke Ka'bah)
- [ ] Implementasi `scheduler.rs` (waktu sholat berikutnya, countdown, pengingat 15 menit)
- [ ] Implementasi `jni_bridge.rs` (antarmuka aman untuk Android Kotlin)
- [ ] Tambah unit test lengkap untuk kota-kota besar Indonesia & edge cases

## Phase 3: Android App (`android/`)
- [ ] Setup Gradle Kotlin DSL & `libs.versions.toml`
- [ ] Konfigurasi `AndroidManifest.xml` (zero `INTERNET`, minimal permission, exported hardening) & `proguard-rules.pro`
- [ ] Tambah dataset offline `assets/indonesia_cities.json` (kota/kabupaten seluruh Indonesia)
- [ ] Implementasi `SalahCoreBridge.kt` (JNI wrapper)
- [ ] Implementasi `PreferencesRepository.kt` (Jetpack DataStore tanpa database)
- [ ] Implementasi `PrayerAlarmScheduler.kt`, `PrayerAlarmReceiver.kt`, dan `BootReceiver.kt`
- [ ] Implementasi `QiblaCompassSensor.kt` (rotation vector + fallback accelerometer/magnetometer)
- [ ] Implementasi UI Compose: Layar Sholat, Layar Kiblat, Layar Pengaturan, Tema Gelap/Terang

## Phase 4: CI & Verifikasi Akhir
- [ ] Tambah GitHub Actions workflow `.github/workflows/ci.yml`
- [ ] Verifikasi lokal `cargo test` & build APK (memerlukan `rustup`, `cargo-ndk`, dan JDK 17+)
- [ ] Buka Pull Request dari `develop` ke `main` di GitHub
