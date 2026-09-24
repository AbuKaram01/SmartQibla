// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks [QiblaCalculator] against well-known Qibla bearings (as published by
 * standard Qibla finders) and against its degenerate edge cases.
 */
class QiblaCalculatorTest {

    @Test
    fun bearing_matchesKnownCities() {
        assertEquals(118.99, QiblaCalculator.bearingTo(51.5074, -0.1278), 0.5)   // London
        assertEquals(58.48, QiblaCalculator.bearingTo(40.7128, -74.0060), 0.5)   // New York
        assertEquals(136.14, QiblaCalculator.bearingTo(30.0444, 31.2357), 0.5)   // Cairo
        assertEquals(295.15, QiblaCalculator.bearingTo(-6.2088, 106.8456), 0.5)  // Jakarta
        assertEquals(277.5, QiblaCalculator.bearingTo(-33.8688, 151.2093), 0.5)  // Sydney
    }

    @Test
    fun bearing_isAlwaysInCanonicalRange() {
        for (lat in -90..90 step 15) {
            for (lng in -180..180 step 30) {
                val bearing = QiblaCalculator.bearingTo(lat.toDouble(), lng.toDouble())
                assertTrue("bearing $bearing at ($lat, $lng)", bearing >= 0.0 && bearing < 360.0)
            }
        }
    }

    @Test
    fun bearing_atTheKaabaIsDefinedAndZero() {
        val bearing = QiblaCalculator.bearingTo(QiblaCalculator.KAABA_LAT, QiblaCalculator.KAABA_LNG)
        assertEquals(0.0, bearing, 1e-9)
    }

    @Test
    fun bearing_isIndependentOfLongitudeRepresentation() {
        // 170 and -190 are the same meridian.
        assertEquals(
            QiblaCalculator.bearingTo(10.0, 170.0),
            QiblaCalculator.bearingTo(10.0, -190.0),
            1e-9
        )
    }

    @Test
    fun distance_matchesKnownCities() {
        assertEquals(4794.0, QiblaCalculator.distanceKm(51.5074, -0.1278), 50.0)
        assertEquals(10306.0, QiblaCalculator.distanceKm(40.7128, -74.0060), 100.0)
        assertEquals(1287.0, QiblaCalculator.distanceKm(30.0444, 31.2357), 20.0)
    }

    @Test
    fun distance_isZeroAtTheKaaba() {
        assertEquals(
            0.0,
            QiblaCalculator.distanceKm(QiblaCalculator.KAABA_LAT, QiblaCalculator.KAABA_LNG),
            1e-6
        )
    }

    @Test
    fun distance_toTheAntipodeIsHalfTheCircumferenceAndNeverNaN() {
        val antipodeLat = -QiblaCalculator.KAABA_LAT
        val antipodeLng = QiblaCalculator.KAABA_LNG - 180.0
        val distance = QiblaCalculator.distanceKm(antipodeLat, antipodeLng)
        assertFalse(distance.isNaN())
        assertEquals(Math.PI * 6371.0, distance, 1.0)
    }

    @Test
    fun results_areFiniteAtThePoles() {
        assertTrue(QiblaCalculator.bearingTo(90.0, 0.0).isFinite())
        assertTrue(QiblaCalculator.bearingTo(-90.0, 0.0).isFinite())
        assertTrue(QiblaCalculator.distanceKm(90.0, 0.0).isFinite())
    }

    @Test
    fun geoPointOverloads_matchTheCoordinateBasedFunctions() {
        val cairo = GeoPoint(30.0444, 31.2357)
        assertEquals(
            QiblaCalculator.bearingTo(cairo.latitude, cairo.longitude),
            QiblaCalculator.qiblaBearing(cairo),
            0.0
        )
        assertEquals(
            QiblaCalculator.distanceKm(cairo.latitude, cairo.longitude),
            QiblaCalculator.kaabaDistanceKm(cairo),
            0.0
        )
    }
}
