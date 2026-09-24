// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** A [GeoPoint] must never hold a coordinate that is not a real place on Earth. */
class GeoPointTest {

    @Test
    fun isValid_rejectsGarbage() {
        assertTrue(GeoPoint.isValid(0.0, 0.0))
        assertTrue(GeoPoint.isValid(-90.0, 180.0))
        assertFalse(GeoPoint.isValid(90.1, 0.0))
        assertFalse(GeoPoint.isValid(0.0, -180.1))
        assertFalse(GeoPoint.isValid(Double.NaN, 0.0))
        assertFalse(GeoPoint.isValid(0.0, Double.POSITIVE_INFINITY))
    }

    @Test
    fun orNull_returnsAPointOnlyForRealCoordinates() {
        assertEquals(GeoPoint(30.0444, 31.2357), GeoPoint.orNull(30.0444, 31.2357))
        assertNotNull(GeoPoint.orNull(90.0, -180.0))
        assertNull(GeoPoint.orNull(91.0, 0.0))
        assertNull(GeoPoint.orNull(0.0, Double.NaN))
    }

    @Test
    fun constructor_refusesInvalidCoordinates() {
        try {
            GeoPoint(120.0, 0.0)
            fail("expected an IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            // A GeoPoint that exists is always valid.
        }
    }
}
