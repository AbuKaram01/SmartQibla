// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure geographic math for the Qibla direction. Deliberately has no
 * dependency on android.location.Location so it can be unit-tested and
 * reasoned about on its own.
 *
 * Uses the standard spherical great-circle bearing and haversine distance
 * formulas rather than android.location.Location's built-in (ellipsoidal)
 * versions. The difference from the ellipsoidal result is a small fraction
 * of a degree / well under 1% of distance - negligible next to the several
 * degrees of real-world uncertainty in GPS-based calibration - and in
 * exchange this logic becomes fully independent of the Android framework.
 *
 * The coordinate-based functions are total: they never throw, and they
 * perform no input validation. Callers should check coordinates with
 * [GeoPoint.isValid] (or work with a [GeoPoint], which is valid by
 * construction) before trusting a result. Two degenerate cases are worth
 * knowing about: standing exactly on the Kaaba yields a bearing of 0° (the
 * direction is mathematically undefined there), and at the geographic poles
 * every direction is valid, so the result is merely one of them.
 */
object QiblaCalculator {

    /** Latitude of the Kaaba in decimal degrees (north positive). */
    const val KAABA_LAT = 21.4225

    /** Longitude of the Kaaba in decimal degrees (east positive). */
    const val KAABA_LNG = 39.8262

    /** Mean Earth radius used by the haversine formula. */
    private const val EARTH_RADIUS_KM = 6371.0

    /** Qibla bearing, in degrees `[0, 360)` clockwise from true north, as seen from [from]. */
    fun qiblaBearing(from: GeoPoint): Double = bearingTo(from.latitude, from.longitude)

    /** Great-circle distance, in kilometers, from [from] to the Kaaba. */
    fun kaabaDistanceKm(from: GeoPoint): Double = distanceKm(from.latitude, from.longitude)

    /**
     * Initial great-circle bearing, in degrees `[0, 360)` clockwise from true
     * north, from the given point to the Kaaba.
     */
    fun bearingTo(
        fromLat: Double,
        fromLng: Double,
        toLat: Double = KAABA_LAT,
        toLng: Double = KAABA_LNG
    ): Double {
        val lat1 = Math.toRadians(fromLat)
        val lat2 = Math.toRadians(toLat)
        val deltaLng = Math.toRadians(toLng - fromLng)

        val y = sin(deltaLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLng)
        return AngleMath.normalizeDegrees(Math.toDegrees(atan2(y, x)))
    }

    /** Great-circle (haversine) distance, in kilometers, from the given point to the Kaaba. */
    fun distanceKm(
        fromLat: Double,
        fromLng: Double,
        toLat: Double = KAABA_LAT,
        toLng: Double = KAABA_LNG
    ): Double {
        val lat1 = Math.toRadians(fromLat)
        val lat2 = Math.toRadians(toLat)
        val dLat = Math.toRadians(toLat - fromLat)
        val dLng = Math.toRadians(toLng - fromLng)

        val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLng / 2).pow(2)
        // Floating-point error can push `a` marginally outside [0, 1] for
        // antipodal points, which would make sqrt(1 - a) return NaN.
        val clamped = a.coerceIn(0.0, 1.0)
        val c = 2 * atan2(sqrt(clamped), sqrt(1 - clamped))
        return EARTH_RADIUS_KM * c
    }
}
