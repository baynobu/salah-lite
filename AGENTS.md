# AGENTS.md — Panduan Pengembangan salah-lite

Dokumen ini menjadi panduan utama bagi developer dan AI assistant saat memodifikasi repositori `salah-lite`.

## Prinsip Utama
1. **100% Offline & Tanpa Izin Internet**: Jangan pernah menambahkan `<uses-permission android:name="android.permission.INTERNET" />`, SDK iklan, analytics, atau Firebase.
2. **Rust sebagai Single Source of Truth Logika**: Semua rumus astronomi waktu sholat, arah kiblat, dan validasi koordinat wajib berada di `rust/salah-core`. Kotlin hanya bertugas mengelola UI, sensor, lokasi, penyimpanan preferensi, dan alarm OS.
3. **Panic-free Rust**: Hindari `.unwrap()` dan `.expect()` pada jalur kode produksi (`#[deny(clippy::unwrap_used)]`). Validasi semua input dari batas JNI.
4. **Tanpa Database**: Simpan preferensi menggunakan Jetpack DataStore (atomik). Daftar kota Indonesia disimpan sebagai file JSON statis di `android/app/src/main/assets/indonesia_cities.json`.
5. **Minimal Permission**: Gunakan `ACCESS_COARSE_LOCATION` untuk lokasi otomatis, `POST_NOTIFICATIONS` untuk notifikasi Android 13+, `RECEIVE_BOOT_COMPLETED` untuk menjadwalkan ulang alarm pasca-restart, dan `SCHEDULE_EXACT_ALARM` dengan *fallback* aman.

## Konvensi Git & Branching
- **Jangan pernah commit langsung ke `main`.**
- Semua pekerjaan dimulai dari branch fitur/docs/fix baru yang bercabang dari `develop`.
- Gunakan **Conventional Commits** (`feat:`, `fix:`, `docs:`, `ci:`, `chore:`, `security:`, `test:`).
- Buat commit yang kecil dan *atomic* (satu perubahan logis per commit).

## Perintah Verifikasi
- Rust tests: `cd rust && cargo test`
- Rust lint: `cd rust && cargo clippy --all-targets -- -D warnings`
- Rust security audit: `cd rust && cargo audit`
- Android build/lint: `cd android && ./gradlew lintDebug testDebugUnitTest assembleDebug`
