package io.github.baynobu.salahlite.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import java.util.TimeZone

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val timezoneHours: Double,
)

class LocationHelper(private val context: Context) {
    fun hasCoarseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun getLastKnownLocation(): GeoPoint? {
        if (!hasCoarseLocationPermission()) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )

        val best: Location? = providers
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }

        if (best == null || !best.latitude.isFinite() || !best.longitude.isFinite()) {
            return null
        }

        val tzHours = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000.0
        return GeoPoint(
            latitude = best.latitude,
            longitude = best.longitude,
            timezoneHours = tzHours,
        )
    }
}
