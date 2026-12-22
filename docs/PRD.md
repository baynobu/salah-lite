# Product Requirements Document (PRD) — salah-lite

## 1. Latar Belakang
Sebagian besar aplikasi waktu sholat di Play Store dipenuhi iklan yang mengganggu pengalaman ibadah (misalnya redirect mendadak ke e-commerce). `salah-lite` dibangun sebagai alternatif pribadi dan *open source* yang ringan, cepat, bersih, dan bebas iklan.

## 2. Tujuan Produk
- Menyediakan jadwal waktu sholat yang akurat dan selalu terbarui setiap hari tanpa bergantung pada server/API.
- Menyediakan kompas arah kiblat yang dapat digunakan 100% offline.
- Menyediakan notifikasi pengingat waktu sholat tanpa Firebase atau layanan pihak ketiga.
- Menjaga privasi pengguna secara maksimal (tanpa login, tanpa iklan, tanpa pelacakan, tanpa izin internet).

## 3. Bukan Tujuan (Non-Goals v1)
- Tidak ada fitur register/login atau sinkronisasi cloud.
- Tidak ada pemutaran audio adzan.
- Tidak ada pencarian kota seluruh dunia secara online.
- Tidak ada database server maupun SQLite.

## 4. Fitur Utama (v1)
1. **Jadwal Waktu Sholat Real-Time (Kemenag RI)**
   - Menampilkan Subuh, Terbit, Dzuhur, Ashar, Maghrib, dan Isya.
   - Menggunakan sudut Subuh 20°, Isya 18°, Ashar Syafi'i (bayangan 1x), dan ihtiyati +2 menit.
   - Menampilkan hitung mundur real-time menuju waktu sholat berikutnya (termasuk transisi tengah malam ke Subuh hari esok).
2. **Pemilihan Lokasi Otomatis & Manual**
   - Mode otomatis memakai lokasi GPS/jaringan perangkat (`ACCESS_COARSE_LOCATION`).
   - Mode manual memilih dari daftar kota/kabupaten Indonesia (offline JSON) yang dapat difilter berdasarkan nama kota/provinsi.
3. **Notifikasi Lokal Otomatis**
   - Teks saja (tanpa audio adzan).
   - Dua notifikasi per waktu sholat: **15 menit sebelum masuk waktu** dan **saat masuk waktu**.
   - Dapat diaktifkan/dinonaktifkan dari layar Pengaturan.
   - Otomatis dijadwalkan ulang setelah perangkat restart (`BOOT_COMPLETED`) atau lokasi berubah.
4. **Kompas Kiblat Offline**
   - Menghitung sudut kiblat (*great-circle azimuth*) terhadap utara sejati (Ka'bah `21.422487° N, 39.826206° E`).
   - Membaca orientasi perangkat dari sensor magnetometer + akselerometer / *rotation vector*.
   - Menampilkan indikator kualitas akurasi sensor dan tips kalibrasi angka 8 saat interferensi magnetik terdeteksi.
5. **Tema Gelap & Terang**
   - Mendukung mode `SYSTEM`, `LIGHT`, dan `DARK`.

## 5. Kriteria Sukses
- APK release berukuran ringan dan berjalan mulus tanpa *network access*.
- Unit test Rust memverifikasi akurasi perhitungan Kemenag RI untuk kota-kota besar Indonesia (Jakarta, Bandung, Surabaya, Makassar, Medan, Jayapura) dengan toleransi ±2 menit terhadap jadwal resmi.
- Tidak ada *crash*/panic pada input ekstrem maupun saat izin lokasi/notifikasi ditolak.
