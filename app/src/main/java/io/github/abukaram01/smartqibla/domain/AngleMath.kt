// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Small, framework-free helpers for working with compass angles.
 *
 * All angles are expressed in degrees. Compass bearings are measured
 * clockwise from true north, so the canonical range is `[0, 360)`.
 * Keeping this logic in one place (and out of the UI classes) makes every
 * wrap-around edge case - 359° vs 1°, -0.0000001°, 359.6° rounding up to
 * 360° - testable on the JVM without an emulator.
 */
object AngleMath {

    /**
     * Maps any finite angle onto the canonical range `[0, 360)`.
     *
     * Non-finite input (NaN, +/-Infinity) is returned as NaN so callers can
     * detect and discard it instead of silently drawing a bogus direction.
     */
    fun normalizeDegrees(degrees: Double): Double {
        if (!degrees.isFinite()) return Double.NaN
        val remainder = degrees % 360.0
        val positive = if (remainder < 0.0) remainder + 360.0 else remainder
        // For tiny negative inputs, `remainder + 360.0` rounds to exactly 360.0.
        return if (positive >= 360.0) 0.0 else positive
    }

    /**
     * Float overload of [normalizeDegrees].
     *
     * Narrowing a double such as 359.99999999 to [Float] rounds it up to
     * 360.0f, which would break the `[0, 360)` contract, so the result is
     * clamped back to zero in that case.
     */
    fun normalizeDegrees(degrees: Float): Float {
        val normalized = normalizeDegrees(degrees.toDouble()).toFloat()
        return if (normalized >= 360f) 0f else normalized
    }

    /**
     * Shortest signed rotation that turns [from] into [to], in `(-180, 180]`.
     * A positive result means "turn clockwise".
     */
    fun signedDelta(from: Double, to: Double): Double {
        var delta = (to - from) % 360.0
        if (delta > 180.0) {
            delta -= 360.0
        } else if (delta <= -180.0) {
            delta += 360.0
        }
        return delta
    }

    /** Float overload of [signedDelta]. */
    fun signedDelta(from: Float, to: Float): Float =
        signedDelta(from.toDouble(), to.toDouble()).toFloat()

    /** Smallest absolute angle between [a] and [b], in `[0, 180]`. */
    fun angularDifference(a: Double, b: Double): Double = abs(signedDelta(a, b))

    /**
     * Circular (vector) mean of [angles].
     *
     * A plain arithmetic mean is wrong for angles - the mean of 359° and 1°
     * would be 180° instead of 0° - so each angle is converted to a unit
     * vector, the vectors are summed, and the direction of the sum is taken.
     *
     * @return the mean direction in `[0, 360)`, or NaN when [angles] is empty.
     */
    fun circularMean(angles: Iterable<Double>): Double {
        var sumSin = 0.0
        var sumCos = 0.0
        var count = 0
        for (angle in angles) {
            val radians = Math.toRadians(angle)
            sumSin += sin(radians)
            sumCos += cos(radians)
            count++
        }
        if (count == 0) return Double.NaN
        return normalizeDegrees(Math.toDegrees(atan2(sumSin, sumCos)))
    }

    /**
     * Rounds a bearing to whole degrees for display, guaranteeing the result
     * is in `0..359`. Plain rounding would show "360°" for 359.6°.
     *
     * @param degrees a finite angle; NaN or infinity is not supported.
     */
    fun roundToCompassDegrees(degrees: Double): Int =
        normalizeDegrees(degrees).roundToInt() % 360
}
