# Handoff Guide — salah-lite (Next Development Session)

Dokumen ini menjadi ringkasan siap pakai saat melanjutkan pengembangan **`salah-lite`** di sesi chat baru.

## 1. Identitas & Lokasi Proyek
- **Repository:** `https://github.com/baynobu/salah-lite.git`
- **Path Lokal:** `C:\Users\HAMI\Downloads\baynobu\Project\salah-lite`
- **Package ID:** `io.github.baynobu.salahlite`
- **Versi Saat Ini:** `0.1.0` (`rust/salah-core/Cargo.toml` & `android/app/build.gradle.kts`)
- **Branch Aktif:** `develop` (`main` hanya berisi bootstrap `README.md`, `LICENSE`, `.gitignore` — menunggu PR & merge manual dari pemilik repo)

## 2. Arsitektur & Keputusan yang Sudah Dikunci
- **Stack:** Native Android (**Kotlin + Jetpack Compose Material 3**) + **Rust Core** (`salah-core` via JNI `SalahCoreBridge.kt`).
- **Metode Hisab:** Default **Kemenag RI** (Subuh -20°, Terbit/Maghrib -0.833°, Isya -18°, Ashar Syafi'i, ihtiyati +2 menit).
- **Privasi & Security Hardening:**
  - **Tanpa izin `INTERNET`** di `AndroidManifest.xml` (100% offline, bebas iklan/tracker/Firebase).
  - `allowBackup="false"`, `usesCleartextTraffic="false"`, `PrayerAlarmReceiver` `exported="false"`.
  - `#![forbid(unsafe_code)]` pada modul logika murni Rust (`validation`, `astronomy`, `qibla`, `scheduler`), `#![deny(clippy::unwrap_used, clippy::expect_used)]`.
  - R8 minify & resource shrink aktif di build `release`.
- **Tanpa Database:**
  - Preferensi disimpan di Jetpack DataStore (`PreferencesRepository.kt`).
  - Kota/kabupaten Indonesia disimpan statis di `android/app/src/main/assets/indonesia_cities.json` (82 kota).
- **Notifikasi Lokal (Tanpa Firebase):**
  - Teks saja via `AlarmManager` + `BroadcastReceiver` + `BootReceiver` (15 menit sebelum masuk waktu + saat masuk waktu, bisa di-toggle on/off).

## 3. Status Terakhir (Per 2026-12-22)
- `cargo fmt --all -- --check`: **lolos**
- `cargo clippy --all-targets -- -D warnings`: **lolos**
- `cargo test --all-targets`: **5/5 lolos**
- `cargo ndk` (3 ABI: `arm64-v8a`, `armeabi-v7a`, `x86_64`): **berhasil** (`libsalah_core.so`)
- `app-debug.apk` (**17.17 MB**): **sudah diuji berjalan di perangkat fisik**
- `salah-lite-v0.1.0.apk` (**2.10 MB**, R8 minified + signed dengan `C:\Users\HAMI\salah-lite-release.jks`): **siap di-upload ke GitHub Releases**
- `origin/main` dan `origin/develop`: **sudah ter-push**
- **GitHub Actions CI:** `.github/workflows/ci.yml` aktif (fmt, clippy, test, cargo-audit)

> **Peringatan Keamanan:** File keystore `C:\Users\HAMI\salah-lite-release.jks` berada **di luar** folder repo. Jangan pernah memindahkannya ke dalam repo atau meng-upload-nya ke GitHub.

## 4. Environment & Gotcha Lokal (Windows)
- Rust (`rustc`, `cargo`, `cargo-ndk`) + 3 target Android sudah terpasang di `%USERPROFILE%\.cargo\bin`.
- **MSVC Build Tools** diperlukan di Windows karena `link.exe` milik Git for Windows bisa bentrok dengan toolchain MSVC jika belum terpasang.
- Android Studio JBR (OpenJDK 25) tersedia di `C:\Program Files\Android\Android Studio\jbr`; Java global masih JDK 11.
- Gradle cached tersedia di `%USERPROFILE%\.gradle\wrapper\dists\gradle-9.3.1-all`.
- NDK tersedia di `C:\Users\HAMI\AppData\Local\Android\Sdk\ndk\28.2.13676358`.
- **Build release cepat via CLI:**
  ```powershell
  $gradleBin = Get-ChildItem "$env:USERPROFILE\.gradle\wrapper\dists\gradle-9.3.1-all" -Filter 'gradle.bat' -Recurse | Select-Object -First 1 -ExpandProperty FullName
  $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
  $env:Path = "$env:JAVA_HOME\bin;$env:Path"
  cd C:\Users\HAMI\Downloads\baynobu\Project\salah-lite\android
  & $gradleBin assembleRelease --no-daemon
  ```

## 5. Backlog / Next Steps untuk Chat Berikutnya
1. **Merge PR `develop` → `main`** di GitHub dan pastikan CI hijau (termasuk `cargo audit`).
2. **Publish GitHub Release `v0.1.0`** dan upload `salah-lite-v0.1.0.apk`.
3. **Perluas data kota offline:** dari 82 kota utama menjadi seluruh ~514 kota/kabupaten Indonesia (`indonesia_cities.json`).
4. **Uji lapangan jangka panjang di HP fisik:** notifikasi 15 menit sebelum adzan, akurasi *Exact Alarm* saat mode Doze (Android 12+), dan `BOOT_COMPLETED` pasca-restart.
5. **Fitur opsional v0.2 / v1.0:**
   - Bump versi ke `1.0.0` setelah uji lapangan selesai.
   - Tambah widget layar utama Android (Glance / AppWidget).
   - Tambah tanggal Hijriah & opsi koreksi deklinasi magnetik offline.
   - Tambah GitHub Actions workflow rilis otomatis saat push tag `v*`.
6. **Baca Source of Truth** sebelum mulai coding:
   - `AGENTS.md`, `docs/PRD.md`, `docs/ARCHITECTURE.md`, `docs/CALCULATION_SPEC.md`, `docs/SECURITY.md`, `docs/TASKS.md`.
