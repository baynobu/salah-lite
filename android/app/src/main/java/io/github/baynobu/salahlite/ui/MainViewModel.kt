package io.github.baynobu.salahlite.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.baynobu.salahlite.core.NextPrayerResult
import io.github.baynobu.salahlite.core.PrayerTimesResult
import io.github.baynobu.salahlite.core.QiblaResult
import io.github.baynobu.salahlite.core.SalahCoreBridge
import io.github.baynobu.salahlite.data.CityRepository
import io.github.baynobu.salahlite.data.IndonesianCity
import io.github.baynobu.salahlite.data.PreferencesRepository
import io.github.baynobu.salahlite.data.ThemeMode
import io.github.baynobu.salahlite.data.UserPreferences
import io.github.baynobu.salahlite.location.LocationHelper
import io.github.baynobu.salahlite.notifications.PrayerAlarmScheduler
import io.github.baynobu.salahlite.sensor.CompassReading
import io.github.baynobu.salahlite.sensor.QiblaCompassSensor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class SalahUiState(
    val currentTimeText: String = "--:--:--",
    val currentDateText: String = "",
    val prayerTimes: PrayerTimesResult? = null,
    val nextPrayer: NextPrayerResult? = null,
    val qibla: QiblaResult? = null,
    val coreError: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = PreferencesRepository(application)
    private val cityRepo = CityRepository(application)
    private val locationHelper = LocationHelper(application)
    private val compassSensor = QiblaCompassSensor(application)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserPreferences(),
    )

    val compass: StateFlow<CompassReading> = compassSensor.observeHeading().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CompassReading(0f, io.github.baynobu.salahlite.sensor.CompassAccuracy.UNAVAILABLE),
    )

    private val _uiState = MutableStateFlow(SalahUiState())
    val uiState: StateFlow<SalahUiState> = _uiState.asStateFlow()

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd MMMM yyyy")

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                recompute(prefs)
            }
        }
        viewModelScope.launch {
            while (true) {
                recompute(preferences.value)
                delay(1_000L)
            }
        }
    }

    private fun recompute(prefs: UserPreferences) {
        val nowTime = LocalTime.now()
        val today = LocalDate.now()
        val minutesOfDay = nowTime.hour * 60 + nowTime.minute

        val prayerRes = SalahCoreBridge.calculatePrayerTimes(
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            year = today.year,
            month = today.monthValue,
            day = today.dayOfMonth,
            timezoneHours = prefs.timezoneHours,
        )
        val nextRes = SalahCoreBridge.nextPrayer(
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            year = today.year,
            month = today.monthValue,
            day = today.dayOfMonth,
            timezoneHours = prefs.timezoneHours,
            currentMinutesOfDay = minutesOfDay,
        )
        val qiblaRes = SalahCoreBridge.calculateQibla(prefs.latitude, prefs.longitude)

        _uiState.value = SalahUiState(
            currentTimeText = nowTime.format(timeFormatter),
            currentDateText = today.format(dateFormatter),
            prayerTimes = prayerRes.getOrNull(),
            nextPrayer = nextRes.getOrNull(),
            qibla = qiblaRes.getOrNull(),
            coreError = prayerRes.exceptionOrNull()?.message,
        )
    }

    fun searchCities(query: String): List<IndonesianCity> = cityRepo.search(query)

    fun selectManualCity(city: IndonesianCity) {
        viewModelScope.launch {
            prefsRepo.setLocation(
                name = city.name,
                latitude = city.lat,
                longitude = city.lon,
                timezoneHours = city.tzHours,
                autoLocation = false,
            )
            PrayerAlarmScheduler.scheduleNext(getApplication())
        }
    }

    fun refreshAutoLocation() {
        val point = locationHelper.getLastKnownLocation() ?: return
        viewModelScope.launch {
            prefsRepo.setLocation(
                name = "Lokasi GPS Otomatis",
                latitude = point.latitude,
                longitude = point.longitude,
                timezoneHours = point.timezoneHours,
                autoLocation = true,
            )
            PrayerAlarmScheduler.scheduleNext(getApplication())
        }
    }

    fun setAutoLocation(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoLocation(enabled)
            if (enabled) {
                refreshAutoLocation()
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationsEnabled(enabled)
            PrayerAlarmScheduler.scheduleNext(getApplication())
        }
    }

    fun setReminder15MinEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setReminder15MinEnabled(enabled)
            PrayerAlarmScheduler.scheduleNext(getApplication())
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun hasLocationPermission(): Boolean = locationHelper.hasCoarseLocationPermission()
}
