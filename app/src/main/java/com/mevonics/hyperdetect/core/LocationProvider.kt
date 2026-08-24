package com.mevonics.hyperdetect.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.mevonics.hyperdetect.data.model.GeoTag
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Optional GPS tagging for a scan.
 *
 * Location is a nice-to-have here, never a blocker: if permission is missing, the
 * fix times out, or the device has no GPS, [currentTag] returns null and the scan
 * proceeds untagged.
 */
class LocationProvider(private val context: Context) {

    private val client by lazy { LocationServices.getFusedLocationProviderClient(context) }

    val hasPermission: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun currentTag(timeoutMs: Long = 6_000L): GeoTag? {
        if (!hasPermission) return null
        return withTimeoutOrNull(timeoutMs) {
            try {
                // Prefer the cached fix — instant, and accurate enough for a scan tag.
                val cached = client.lastLocation.await()
                val location = cached ?: client.getCurrentLocation(
                    CurrentLocationRequest.Builder()
                        .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                        .setDurationMillis(timeoutMs)
                        .build(),
                    null,
                ).await()

                location?.let {
                    GeoTag(
                        latitude = it.latitude,
                        longitude = it.longitude,
                        accuracyMeters = it.accuracy,
                    )
                }
            } catch (t: Throwable) {
                null
            }
        }
    }

    companion object {
        val PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    }
}
