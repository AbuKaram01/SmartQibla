// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.domain

/**
 * A position on Earth that is valid by construction: both coordinates are
 * finite, latitude is within +/-90 and longitude within +/-180 degrees.
 *
 * Holding a [GeoPoint] instead of two loose doubles means the rest of the app
 * never has to re-check coordinates before doing geographic math with them.
 * Use [orNull] for untrusted input (GPS fixes, saved state).
 */
data class GeoPoint(val latitude: Double, val longitude: Double) {

    init {
        require(isValid(latitude, longitude)) { "Invalid coordinate: $latitude, $longitude" }
    }

    companion object {

        /**
         * Whether [latitude] and [longitude] describe a real point on Earth:
         * both finite, latitude within +/-90 and longitude within +/-180.
         */
        fun isValid(latitude: Double, longitude: Double): Boolean =
            latitude.isFinite() && longitude.isFinite() &&
                    latitude in -90.0..90.0 && longitude in -180.0..180.0

        /** A [GeoPoint] for the given coordinates, or null if they are not a real position. */
        fun orNull(latitude: Double, longitude: Double): GeoPoint? =
            if (isValid(latitude, longitude)) GeoPoint(latitude, longitude) else null
    }
}
