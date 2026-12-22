# Arsitektur Sistem — salah-lite

## 1. Gambaran Umum
`salah-lite` menggunakan arsitektur **Hybrid Native Android + Rust Core** untuk menggabungkan performa, efisiensi memori, dan keamanan Rust dengan integrasi sistem operasi Android yang solid.

```mermaid
flowchart TD
    UI["Jetpack Compose UI (Kotlin)"] --> VM["MainViewModel (StateFlow)"]
    VM --> Repo["PreferencesRepository (DataStore)"]
    VM --> Loc["LocationHelper (GPS Coarse)"]
    VM --> Cities["CityRepository (assets/indonesia_cities.json)"]
    VM --> Bridge["SalahCoreBridge (JNI)"]
    VM --> Alarm["PrayerAlarmScheduler (AlarmManager)"]
    Alarm --> Recv["PrayerAlarmReceiver & BootReceiver"]
    Recv --> Notif["NotificationHelper (Local Text)"]
    Bridge --> Rust["rust/salah-core (Astronomy, Qibla, Validation)"]
    Recv --> Bridge
```

## 2. Lapisan Komponen

### A. Rust Core (`rust/salah-core`)
- **`validation.rs`**: Validasi koordinat (latitude `[-90, 90]`, longitude `[-180, 180]`, anti `NaN`/`Inf`), tanggal, dan offset zona waktu.
- **`astronomy.rs`**: Perhitungan deklinasi matahari, *equation of time*, *hour angle*, serta jadwal waktu sholat sesuai standar Kemenag RI (+ ihtiyati 2 menit).
- **`qibla.rs`**: Rumus *great-circle forward azimuth* menuju koordinat Ka'bah (`21.422487° N, 39.826206° E`) dan jarak ke Ka'bah (km) menggunakan *Haversine*.
- **`scheduler.rs`**: Menentukan waktu sholat berikutnya, sisa durasi hitung mundur, dan waktu pengingat 15 menit sebelumnya.
- **`jni_bridge.rs`**: Ekspor fungsi C/JNI aman ke Kotlin tanpa `.unwrap()` dan mengembalikan hasil terstruktur JSON.

### B. Aplikasi Android (`android/`)
- **Package ID**: `io.github.baynobu.salahlite`
- **SDK**: `minSdk 26`, `targetSdk 35`, `compileSdk 35`
- **UI**: Jetpack Compose Material 3 dengan tema gelap/terang (`ThemeMode`).
- **Navigasi 3 Tab Ringkas**:
  1. **Sholat** — Jam real-time, lokasi aktif, hitung mundur ke sholat berikutnya, daftar 6 waktu sholat hari ini.
  2. **Kiblat** — Kompas visual offline, derajat kiblat, jarak ke Ka'bah, indikator akurasi sensor, tips kalibrasi.
  3. **Pengaturan** — Lokasi otomatis/manual (pencarian kota Indonesia), toggle notifikasi (masuk waktu & 15 menit sebelum), tema (Sistem/Terang/Gelap).
- **Penyimpanan Tanpa Database**:
  - Preferensi user disimpan di **Jetpack DataStore** (atomik, *type-safe*).
  - Daftar kota/kabupaten Indonesia dimuat dari `assets/indonesia_cities.json` (read-only).
- **Notifikasi Lokal Tanpa Firebase**:
  - `AlarmManager` menjadwalkan alarm tepat waktu (`setExactAndAllowWhileIdle` bila diizinkan, fallback `setAndAllowWhileIdle`).
  - `BootReceiver` otomatis menjadwalkan ulang setelah HP menyala kembali.
