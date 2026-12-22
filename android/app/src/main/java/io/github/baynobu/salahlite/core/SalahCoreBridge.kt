package io.github.baynobu.salahlite.core

import org.json.JSONObject

data class PrayerTimesResult(
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
) {
    fun rows(): List<Pair<String, String>> = listOf(
        "Subuh" to fajr,
        "Terbit" to sunrise,
        "Dzuhur" to dhuhr,
        "Ashar" to asr,
        "Maghrib" to maghrib,
        "Isya" to isha,
    )
}

data class QiblaResult(
    val bearingDegrees: Double,
    val distanceKm: Double,
)

data class NextPrayerResult(
    val name: String,
    val timeHhmm: String,
    val prayerMinutesOfDay: Int,
    val minutesUntilPrayer: Int,
    val reminderLeadMinutes: Int,
    val isTomorrow: Boolean,
)

object SalahCoreBridge {
    private val nativeLoaded: Boolean = try {
        System.loadLibrary("salah_core")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    private external fun nativeCalculatePrayerTimes(
        latitude: Double,
        longitude: Double,
        year: Int,
        month: Int,
        day: Int,
        timezoneHours: Double,
    ): String?

    private external fun nativeCalculateQibla(
        latitude: Double,
        longitude: Double,
    ): String?

    private external fun nativeNextPrayer(
        latitude: Double,
        longitude: Double,
        year: Int,
        month: Int,
        day: Int,
        timezoneHours: Double,
        currentMinutesOfDay: Int,
    ): String?

    fun isNativeReady(): Boolean = nativeLoaded

    fun calculatePrayerTimes(
        latitude: Double,
        longitude: Double,
        year: Int,
        month: Int,
        day: Int,
        timezoneHours: Double,
    ): Result<PrayerTimesResult> {
        if (!nativeLoaded) {
            return Result.failure(IllegalStateException("Library native libsalah_core.so belum terpasang"))
        }
        val raw = nativeCalculatePrayerTimes(latitude, longitude, year, month, day, timezoneHours)
            ?: return Result.failure(IllegalStateException("Gagal memanggil core Rust"))
        val json = JSONObject(raw)
        if (json.has("error")) {
            return Result.failure(IllegalArgumentException(json.optString("error", "unknown_error")))
        }
        return Result.success(
            PrayerTimesResult(
                fajrMinutes = json.getInt("fajr_minutes"),
                sunriseMinutes = json.getInt("sunrise_minutes"),
                dhuhrMinutes = json.getInt("dhuhr_minutes"),
                asrMinutes = json.getInt("asr_minutes"),
                maghribMinutes = json.getInt("maghrib_minutes"),
                ishaMinutes = json.getInt("isha_minutes"),
                fajr = json.getString("fajr"),
                sunrise = json.getString("sunrise"),
                dhuhr = json.getString("dhuhr"),
                asr = json.getString("asr"),
                maghrib = json.getString("maghrib"),
                isha = json.getString("isha"),
            )
        )
    }

    fun calculateQibla(latitude: Double, longitude: Double): Result<QiblaResult> {
        if (!nativeLoaded) {
            return Result.failure(IllegalStateException("Library native libsalah_core.so belum terpasang"))
        }
        val raw = nativeCalculateQibla(latitude, longitude)
            ?: return Result.failure(IllegalStateException("Gagal memanggil core Rust"))
        val json = JSONObject(raw)
        if (json.has("error")) {
            return Result.failure(IllegalArgumentException(json.optString("error", "unknown_error")))
        }
        return Result.success(
            QiblaResult(
                bearingDegrees = json.getDouble("bearing_degrees"),
                distanceKm = json.getDouble("distance_km"),
            )
        )
    }

    fun nextPrayer(
        latitude: Double,
        longitude: Double,
        year: Int,
        month: Int,
        day: Int,
        timezoneHours: Double,
        currentMinutesOfDay: Int,
    ): Result<NextPrayerResult> {
        if (!nativeLoaded) {
            return Result.failure(IllegalStateException("Library native libsalah_core.so belum terpasang"))
        }
        val raw = nativeNextPrayer(
            latitude,
            longitude,
            year,
            month,
            day,
            timezoneHours,
            currentMinutesOfDay,
        ) ?: return Result.failure(IllegalStateException("Gagal memanggil core Rust"))
        val json = JSONObject(raw)
        if (json.has("error")) {
            return Result.failure(IllegalArgumentException(json.optString("error", "unknown_error")))
        }
        return Result.success(
            NextPrayerResult(
                name = json.getString("name"),
                timeHhmm = json.getString("time_hhmm"),
                prayerMinutesOfDay = json.getInt("prayer_minutes_of_day"),
                minutesUntilPrayer = json.getInt("minutes_until_prayer"),
                reminderLeadMinutes = json.getInt("reminder_lead_minutes"),
                isTomorrow = json.getBoolean("is_tomorrow"),
            )
        )
    }
}
