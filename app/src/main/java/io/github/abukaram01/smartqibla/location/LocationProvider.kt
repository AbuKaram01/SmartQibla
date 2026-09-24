// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.location

import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.location.LocationListenerCompat
import io.github.abukaram01.smartqibla.calibration.GpsFixSource
import io.github.abukaram01.smartqibla.domain.GeoPoint
import io.github.abukaram01.smartqibla.domain.GpsFix

/**
 * Thin wrapper around [LocationManager]. Centralizes every raw location API
 * call the app makes so the rest of the app deals with plain [GpsFix] values
 * and simple callbacks instead of provider strings, listener objects, and
 * manual cleanup.
 *
 * Only one location request is ever active at a time - starting a new one
 * implicitly stops whatever was running before.
 *
 * The app deliberately uses the GPS provider only: the walking calibration
 * derives the user's heading from the GPS course-over-ground, which network
 * (cell / Wi-Fi) fixes never provide.
 */
class LocationProvider(private val locationManager: LocationManager) : GpsFixSource {

    private companion object {
        /** A cached fix older than this is considered stale and is not reused. */
        const val MAX_CACHED_LOCATION_AGE_NS = 10L * 60L * 1_000_000_000L

        /**
         * Minimum speed for the GPS course-over-ground to mean anything: below
         * it the reported bearing is just receiver noise.
         */
        const val WALK_MIN_SPEED_MPS = 0.5f

        const val WALK_UPDATE_INTERVAL_MS = 500L
    }

    /** The listener of the request that is currently running, if any. */
    private var activeListener: LocationListener? = null

    /** Whether this device has a GPS provider at all (some tablets do not). */
    fun hasGpsProvider(): Boolean =
        locationManager.allProviders.contains(LocationManager.GPS_PROVIDER)

    /** Whether the user currently has the GPS provider switched on. */
    fun isGpsEnabled(): Boolean =
        try {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        } catch (_: IllegalArgumentException) {
            false
        }

    /**
     * The most accurate cached fix that is still fresh, taken across every
     * enabled provider, or null if there is none (or its coordinates are corrupt).
     */
    override fun bestRecentFix(): GpsFix? = bestRecentLocation()?.toGpsFix()

    /**
     * Starts continuous GPS updates for the walking calibration. Fixes with
     * corrupt coordinates (NaN, out of range) are dropped rather than
     * delivered.
     *
     * @return false if the request itself could not be made (no GPS provider
     * on this device, or the location permission was revoked) - callers should
     * treat that as an immediate failure rather than waiting for a callback.
     */
    @SuppressLint("MissingPermission")
    override fun startUpdates(onFix: (GpsFix) -> Unit, onGpsDisabled: () -> Unit): Boolean {
        stop()
        // LocationListenerCompat (instead of the raw LocationListener) supplies
        // the callbacks that only exist on newer Android versions. Without it,
        // devices running Android 10 (our minSdk) can crash with an
        // AbstractMethodError when the platform calls onStatusChanged().
        val listener = object : LocationListenerCompat {
            override fun onLocationChanged(location: Location) {
                // A batch of fixes may still be in flight after stop() was
                // called from inside a previous callback; drop those.
                if (activeListener !== this) return
                location.toGpsFix()?.let(onFix)
            }

            override fun onProviderDisabled(provider: String) {
                if (activeListener === this && provider == LocationManager.GPS_PROVIDER) {
                    onGpsDisabled()
                }
            }
        }
        activeListener = listener
        return try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, WALK_UPDATE_INTERVAL_MS, 0f, listener
            )
            true
        } catch (_: IllegalArgumentException) {
            // The device has no GPS provider.
            activeListener = null
            false
        } catch (_: SecurityException) {
            // The permission was revoked between the check and the request.
            activeListener = null
            false
        }
    }

    /** Stops whatever request is currently active, if any. Safe to call repeatedly. */
    override fun stop() {
        activeListener?.let { locationManager.removeUpdates(it) }
        activeListener = null
    }

    /**
     * Freshness is judged first and accuracy second: an old but very
     * accurate fix must never shadow a recent, slightly coarser one.
     */
    private fun bestRecentLocation(): Location? {
        var best: Location? = null
        for (provider in locationManager.getProviders(true)) {
            val candidate = lastKnownLocation(provider) ?: continue
            if (!isFresh(candidate)) continue
            if (best == null || accuracyOf(candidate) < accuracyOf(best)) best = candidate
        }
        return best
    }

    @SuppressLint("MissingPermission")
    private fun lastKnownLocation(provider: String): Location? =
        try {
            locationManager.getLastKnownLocation(provider)
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    /**
     * Age is measured on the monotonic elapsed-realtime clock rather than the
     * wall clock, so a user changing the device time (or a fix stamped in the
     * future) cannot make an ancient fix look fresh.
     */
    private fun isFresh(location: Location): Boolean {
        val ageNs = SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos
        return ageNs in 0..MAX_CACHED_LOCATION_AGE_NS
    }

    /** Accuracy radius in meters; fixes that report none sort last. */
    private fun accuracyOf(location: Location): Float =
        if (location.hasAccuracy()) location.accuracy else Float.MAX_VALUE

    /** Reduces a platform [Location] to a [GpsFix], or null if its coordinates are corrupt. */
    private fun Location.toGpsFix(): GpsFix? {
        val position = GeoPoint.orNull(latitude, longitude) ?: return null
        return GpsFix(position, walkingCourse())
    }

    /**
     * The walking direction carried by this fix, in degrees clockwise from
     * true north, or null when it has none.
     *
     * This is deliberately permissive - any fix that carries a bearing and a
     * speed above [WALK_MIN_SPEED_MPS] counts. Quality control is
     * [io.github.abukaram01.smartqibla.domain.HeadingEstimator]'s job and must never
     * block a calibration: an earlier version also rejected fixes with a large
     * reported bearing accuracy (or a high speed), and on many phones that
     * discarded every single reading, so the calibration always timed out.
     */
    private fun Location.walkingCourse(): Float? {
        if (!hasBearing() || speed <= WALK_MIN_SPEED_MPS) return null
        return bearing.takeIf { it.isFinite() }
    }
}
