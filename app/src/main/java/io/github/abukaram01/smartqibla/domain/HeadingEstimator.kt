// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.domain

/**
 * Turns a noisy stream of GPS course-over-ground readings into one direction
 * of travel.
 *
 * Walking-speed GPS bearings are noisy: individual readings routinely stray
 * by tens of degrees, and a stray one now and then is normal. The estimator
 * therefore never requires *consecutive* good readings. It keeps the most
 * recent readings and looks for the biggest group of them that agree within
 * [toleranceDegrees]:
 *
 * * [addSample] reports a heading as soon as a group of [requiredSamples]
 *   readings agree - isolated outliers in between are simply outvoted.
 * * [bestEstimate] returns the best guess from whatever has been collected,
 *   even a single reading, so the caller can still finish a calibration when
 *   the readings never settle. This is what guarantees that having a bearing
 *   available is always enough to calibrate, as it was before the estimator
 *   existed.
 *
 * The class is free of Android dependencies so it can be unit tested on the
 * JVM.
 *
 * @property requiredSamples size of the agreeing group that counts as stable.
 * @property toleranceDegrees maximum deviation between readings of one group.
 * @property windowSize how many of the most recent readings are considered.
 */
class HeadingEstimator(
    private val requiredSamples: Int = DEFAULT_REQUIRED_SAMPLES,
    private val toleranceDegrees: Double = DEFAULT_TOLERANCE_DEGREES,
    private val windowSize: Int = DEFAULT_WINDOW_SIZE
) {

    companion object {
        const val DEFAULT_REQUIRED_SAMPLES = 3
        const val DEFAULT_TOLERANCE_DEGREES = 30.0
        const val DEFAULT_WINDOW_SIZE = 8
    }

    private val samples = ArrayDeque<Double>()

    /** Number of readings currently held (at most the window size). */
    val sampleCount: Int get() = samples.size

    init {
        require(requiredSamples >= 1) { "requiredSamples must be at least 1" }
        require(toleranceDegrees >= 0.0) { "toleranceDegrees must not be negative" }
        require(windowSize >= requiredSamples) { "windowSize must be at least requiredSamples" }
    }

    /**
     * Feeds one course reading into the estimator.
     *
     * @param bearingDegrees course over ground in degrees clockwise from true
     * north. Non-finite values are ignored.
     * @return the circular mean heading in `[0, 360)` once [requiredSamples]
     * recent readings agree, or null while more readings are needed.
     */
    fun addSample(bearingDegrees: Double): Double? {
        val bearing = AngleMath.normalizeDegrees(bearingDegrees)
        if (bearing.isNaN()) return null

        samples.addLast(bearing)
        while (samples.size > windowSize) samples.removeFirst()

        val group = largestAgreeingGroup()
        return if (group.size >= requiredSamples) AngleMath.circularMean(group) else null
    }

    /**
     * The best heading available from the readings collected so far: the
     * circular mean of the largest group of agreeing readings (the most recent
     * group wins a tie), or null if no reading has arrived yet.
     */
    fun bestEstimate(): Double? {
        if (samples.isEmpty()) return null
        return AngleMath.circularMean(largestAgreeingGroup())
    }

    /** Discards every collected reading. */
    fun reset() = samples.clear()

    /**
     * Groups the held readings around each reading in turn - a reading joins
     * the group if it lies within [toleranceDegrees] of it - and returns the
     * biggest group. Walking from the newest reading to the oldest, and only
     * replacing on a strictly bigger group, makes ties favour recent data.
     */
    private fun largestAgreeingGroup(): List<Double> {
        var best: List<Double> = emptyList()
        for (i in samples.indices.reversed()) {
            val center = samples[i]
            val group = samples.filter { AngleMath.angularDifference(it, center) <= toleranceDegrees }
            if (group.size > best.size) best = group
        }
        return best
    }
}
