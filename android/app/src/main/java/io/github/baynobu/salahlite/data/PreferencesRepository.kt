package io.github.baynobu.salahlite.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "salah_lite_prefs")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserPreferences(
    val autoLocation: Boolean = false,
    val locationName: String = "Jakarta Pusat",
    val latitude: Double = -6.1862,
    val longitude: Double = 106.8341,
    val timezoneHours: Double = 7.0,
    val notificationsEnabled: Boolean = true,
    val reminder15MinEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val AUTO_LOCATION = booleanPreferencesKey("auto_location")
        val LOCATION_NAME = stringPreferencesKey("location_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE_HOURS = doublePreferencesKey("timezone_hours")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_15_MIN = booleanPreferencesKey("reminder_15_min")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeRaw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeRaw) }.getOrDefault(ThemeMode.SYSTEM)
        UserPreferences(
            autoLocation = prefs[Keys.AUTO_LOCATION] ?: false,
            locationName = prefs[Keys.LOCATION_NAME] ?: "Jakarta Pusat",
            latitude = prefs[Keys.LATITUDE] ?: -6.1862,
            longitude = prefs[Keys.LONGITUDE] ?: 106.8341,
            timezoneHours = prefs[Keys.TIMEZONE_HOURS] ?: 7.0,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            reminder15MinEnabled = prefs[Keys.REMINDER_15_MIN] ?: true,
            themeMode = theme,
        )
    }

    suspend fun setLocation(
        name: String,
        latitude: Double,
        longitude: Double,
        timezoneHours: Double,
        autoLocation: Boolean,
    ) {
        if (!latitude.isFinite() || !longitude.isFinite()) return
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCATION] = autoLocation
            prefs[Keys.LOCATION_NAME] = name.take(64)
            prefs[Keys.LATITUDE] = latitude
            prefs[Keys.LONGITUDE] = longitude
            prefs[Keys.TIMEZONE_HOURS] = timezoneHours.coerceIn(-12.0, 14.0)
        }
    }

    suspend fun setAutoLocation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_LOCATION] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setReminder15MinEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDER_15_MIN] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }
}
