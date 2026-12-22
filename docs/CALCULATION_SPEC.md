# Spesifikasi Perhitungan Astronomi & Kiblat

## 1. Konstanta Standar Kemenag RI
| Parameter | Nilai | Keterangan |
| --- | --- | --- |
| Sudut Subuh (Fajr) | `-20.0°` | Posisi matahari di bawah ufuk timur |
| Sudut Terbit (Sunrise) | `-0.833°` | Koreksi refraksi atmosfer & radius matahari |
| Sudut Maghrib | `-0.833°` | Sama dengan terbenam matahari |
| Sudut Isya (Isha) | `-18.0°` | Posisi matahari di bawah ufuk barat |
| Faktor Ashar | `1.0` | Mazhab Syafi'i (panjang bayangan = tinggi benda + bayangan dzuhur) |
| Ihtiyati (pengaman) | `+2 menit` | Ditambahkan pada Subuh, Dzuhur, Ashar, Maghrib, Isya (Terbit `-2 menit`) |

## 2. Alur Perhitungan Waktu Sholat (Rust)
1. Hitung *Julian Date* (`JD`) pada tanggal lokal (pukul 00:00).
2. Hitung `D = JD - 2451545.0`.
3. Hitung *mean anomaly* (`g`), *mean longitude* (`q`), *ecliptic longitude* (`L`), dan *obliquity of ecliptic* (`e`).
4. Hitung *declination* (`δ`) dan *equation of time* (`EqT` dalam jam).
5. Hitung *transit* / Dzuhur (solar noon):
   $$T_{\text{noon}} = 12 + \text{tz} - \frac{\text{lon}}{15} - \text{EqT}$$
6. Hitung *hour angle* untuk sudut matahari $\alpha$:
   $$\cos(H) = \frac{\sin(\alpha) - \sin(\phi)\sin(\delta)}{\cos(\phi)\cos(\delta)}$$
7. Waktu sholat:
   - Subuh = $T_{\text{noon}} - H(-20^\circ) + \frac{2}{60}$
   - Terbit = $T_{\text{noon}} - H(-0.833^\circ) - \frac{2}{60}$
   - Dzuhur = $T_{\text{noon}} + \frac{2}{60}$
   - Ashar = $T_{\text{noon}} + H(\alpha_{\text{asr}}) + \frac{2}{60}$ dengan $\alpha_{\text{asr}} = \text{atan}\left(\frac{1}{1 + \tan|\phi - \delta|}\right)$
   - Maghrib = $T_{\text{noon}} + H(-0.833^\circ) + \frac{2}{60}$
   - Isya = $T_{\text{noon}} + H(-18^\circ) + \frac{2}{60}$
8. Lakukan pembulatan ke menit terdekat secara konsisten dan tangani *rollover* jam 24:00 ke hari berikutnya.

## 3. Rumus Arah Kiblat (*Great-Circle Forward Azimuth*)
Koordinat Ka'bah (Masjidil Haram, Makkah):
- $\phi_K = 21.422487^\circ\text{ N}$
- $\lambda_K = 39.826206^\circ\text{ E}$

Dengan $\Delta\lambda = \lambda_K - \lambda$:
$$\theta = \text{atan2}\left(\sin(\Delta\lambda),\; \cos(\phi)\tan(\phi_K) - \sin(\phi)\cos(\Delta\lambda)\right)$$
Normalisasi $\theta$ ke rentang `[0°, 360°)` searah jarum jam dari utara sejati.

## 4. Deklinasi Magnetik & Akurasi Kompas
- Di wilayah Indonesia, deklinasi magnetik berkisar antara `-1°` hingga `+3°` (sangat kecil untuk orientasi harian).
- Aplikasi menggunakan `Sensor.TYPE_ROTATION_VECTOR` (prioritas) atau kombinasi `ACCELEROMETER + MAGNETIC_FIELD` sebagai *fallback*.
- Jika `accuracy` sensor `LOW` atau `UNRELIABLE`, UI wajib menampilkan peringatan kalibrasi angka 8.
