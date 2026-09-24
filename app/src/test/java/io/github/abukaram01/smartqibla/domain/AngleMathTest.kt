// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Wrap-around and rounding edge cases of [AngleMath]. */
class AngleMathTest {

    private val delta = 1e-9

    @Test
    fun normalize_wrapsIntoHalfOpenRange() {
        assertEquals(0.0, AngleMath.normalizeDegrees(0.0), delta)
        assertEquals(0.0, AngleMath.normalizeDegrees(360.0), delta)
        assertEquals(10.0, AngleMath.normalizeDegrees(370.0), delta)
        assertEquals(350.0, AngleMath.normalizeDegrees(-10.0), delta)
        assertEquals(350.0, AngleMath.normalizeDegrees(-730.0), delta)
        assertEquals(359.0, AngleMath.normalizeDegrees(719.0), delta)
    }

    @Test
    fun normalize_tinyNegativeNeverProduces360() {
        assertEquals(0.0, AngleMath.normalizeDegrees(-1e-20), delta)
    }

    @Test
    fun normalize_nonFiniteInputYieldsNaN() {
        assertTrue(AngleMath.normalizeDegrees(Double.NaN).isNaN())
        assertTrue(AngleMath.normalizeDegrees(Double.POSITIVE_INFINITY).isNaN())
        assertTrue(AngleMath.normalizeDegrees(Float.NEGATIVE_INFINITY).isNaN())
    }

    @Test
    fun normalize_floatOverloadNeverRoundsUpTo360() {
        // 359.99999 is representable as a double but rounds to 360.0f as a float.
        assertTrue(AngleMath.normalizeDegrees(-0.000001f) < 360f)
        assertEquals(0f, AngleMath.normalizeDegrees(-0.000001f), 0.00001f)
        assertEquals(0f, AngleMath.normalizeDegrees(360f), 0f)
    }

    @Test
    fun signedDelta_takesTheShortestWay() {
        assertEquals(2.0, AngleMath.signedDelta(359.0, 1.0), delta)
        assertEquals(-2.0, AngleMath.signedDelta(1.0, 359.0), delta)
        assertEquals(90.0, AngleMath.signedDelta(0.0, 90.0), delta)
        assertEquals(-90.0, AngleMath.signedDelta(90.0, 0.0), delta)
        // Exactly opposite directions resolve to +180, never -180.
        assertEquals(180.0, AngleMath.signedDelta(0.0, 180.0), delta)
        assertEquals(180.0, AngleMath.signedDelta(180.0, 0.0), delta)
    }

    @Test
    fun angularDifference_isSymmetricAndAtMost180() {
        assertEquals(2.0, AngleMath.angularDifference(359.0, 1.0), delta)
        assertEquals(2.0, AngleMath.angularDifference(1.0, 359.0), delta)
        assertEquals(180.0, AngleMath.angularDifference(0.0, 180.0), delta)
        assertEquals(0.0, AngleMath.angularDifference(45.0, 405.0), delta)
    }

    @Test
    fun circularMean_handlesTheWrapAround() {
        // A plain average of 350 and 10 would be 180.
        assertEquals(0.0, AngleMath.circularMean(listOf(350.0, 10.0)), 1e-6)
        assertEquals(355.0, AngleMath.circularMean(listOf(350.0, 0.0)), 1e-6)
        assertEquals(90.0, AngleMath.circularMean(listOf(80.0, 90.0, 100.0)), 1e-6)
    }

    @Test
    fun circularMean_ofNothingIsNaN() {
        assertTrue(AngleMath.circularMean(emptyList()).isNaN())
    }

    @Test
    fun roundToCompassDegrees_neverShows360() {
        assertEquals(0, AngleMath.roundToCompassDegrees(359.6))
        assertEquals(0, AngleMath.roundToCompassDegrees(360.0))
        assertEquals(0, AngleMath.roundToCompassDegrees(0.4))
        assertEquals(359, AngleMath.roundToCompassDegrees(359.4))
        assertEquals(136, AngleMath.roundToCompassDegrees(136.14))
        assertEquals(350, AngleMath.roundToCompassDegrees(-10.2))
    }
}
