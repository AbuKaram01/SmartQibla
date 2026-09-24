// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies that a calibration heading is found despite realistic GPS noise,
 * and that the estimator can always produce a best guess - a heading must
 * never be refused just because the readings are noisy.
 */
class HeadingEstimatorTest {

    @Test
    fun noHeadingUntilEnoughAgreeingSamples() {
        val estimator = HeadingEstimator(requiredSamples = 3)
        assertNull(estimator.addSample(90.0))
        assertNull(estimator.addSample(92.0))
        assertNotNull(estimator.addSample(91.0))
    }

    @Test
    fun reportsTheCircularMeanOfTheAgreeingSamples() {
        val estimator = HeadingEstimator(requiredSamples = 3)
        estimator.addSample(80.0)
        estimator.addSample(90.0)
        assertEquals(90.0, estimator.addSample(100.0)!!, 1e-6)
    }

    @Test
    fun samplesStraddlingNorthAreAveragedCorrectly() {
        val estimator = HeadingEstimator(requiredSamples = 3)
        estimator.addSample(358.0)
        estimator.addSample(2.0)
        assertEquals(0.0, estimator.addSample(0.0)!!, 1e-6)
    }

    /** Regression: outliers in between used to reset the run, so noisy GPS never settled. */
    @Test
    fun isolatedOutliersDoNotBlockTheHeading() {
        val estimator = HeadingEstimator(requiredSamples = 3)
        assertNull(estimator.addSample(90.0))
        assertNull(estimator.addSample(200.0))  // stray reading
        assertNull(estimator.addSample(92.0))
        assertNull(estimator.addSample(310.0))  // another stray reading
        assertEquals(91.0, estimator.addSample(91.0)!!, 1e-6)
    }

    /** Typical walking-speed noise of +/-40 degrees must still produce a heading. */
    @Test
    fun noisyButUnbiasedWalkStillSettles() {
        val estimator = HeadingEstimator()
        var heading: Double? = null
        for (reading in listOf(85.0, 130.0, 60.0, 110.0, 95.0)) {
            heading = estimator.addSample(reading)
        }
        // The readings scatter around 100 degrees; the estimate must land close to that.
        assertTrue(AngleMath.angularDifference(heading!!, 100.0) <= 10.0)
    }

    @Test
    fun aChangeOfDirectionIsFollowed() {
        val estimator = HeadingEstimator(requiredSamples = 3)
        estimator.addSample(90.0)
        estimator.addSample(92.0)
        assertNull(estimator.addSample(250.0))
        assertNull(estimator.addSample(251.0))
        assertEquals(250.33, estimator.addSample(250.0)!!, 0.1)
    }

    @Test
    fun bestEstimateIsNullWithoutReadings() {
        assertNull(HeadingEstimator().bestEstimate())
    }

    @Test
    fun bestEstimateWorksFromASingleReading() {
        val estimator = HeadingEstimator()
        estimator.addSample(137.0)
        assertEquals(137.0, estimator.bestEstimate()!!, 1e-6)
    }

    @Test
    fun bestEstimateUsesTheLargestGroup() {
        val estimator = HeadingEstimator(requiredSamples = 3)
        estimator.addSample(100.0)
        estimator.addSample(250.0)
        estimator.addSample(102.0)
        assertEquals(101.0, estimator.bestEstimate()!!, 1e-6)
    }

    @Test
    fun bestEstimateFavoursTheNewestReadingOnATie() {
        val estimator = HeadingEstimator(requiredSamples = 3)
        estimator.addSample(10.0)
        estimator.addSample(200.0)
        assertEquals(200.0, estimator.bestEstimate()!!, 1e-6)
    }

    @Test
    fun onlyTheMostRecentReadingsAreKept() {
        val estimator = HeadingEstimator(requiredSamples = 2, windowSize = 4)
        for (reading in listOf(0.0, 90.0, 180.0, 270.0, 45.0, 135.0)) estimator.addSample(reading)
        assertEquals(4, estimator.sampleCount)
    }

    @Test
    fun nonFiniteSamplesAreIgnored() {
        val estimator = HeadingEstimator(requiredSamples = 2)
        assertNull(estimator.addSample(Double.NaN))
        assertNull(estimator.addSample(Double.POSITIVE_INFINITY))
        assertEquals(0, estimator.sampleCount)
        assertNull(estimator.addSample(45.0))
        assertNotNull(estimator.addSample(46.0))
    }

    @Test
    fun resetDiscardsCollectedSamples() {
        val estimator = HeadingEstimator(requiredSamples = 2)
        estimator.addSample(10.0)
        estimator.reset()
        assertNull(estimator.bestEstimate())
        assertNull(estimator.addSample(10.0))
    }

    @Test
    fun singleSampleModeReturnsImmediately() {
        assertEquals(123.0, HeadingEstimator(requiredSamples = 1).addSample(123.0)!!, 1e-6)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidConfiguration() {
        HeadingEstimator(requiredSamples = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAWindowSmallerThanTheRequiredGroup() {
        HeadingEstimator(requiredSamples = 5, windowSize = 3)
    }

    @Test
    fun resultsStayInCanonicalRange() {
        val estimator = HeadingEstimator(requiredSamples = 2)
        estimator.addSample(359.9)
        val heading = estimator.addSample(0.1)!!
        assertTrue(heading >= 0.0 && heading < 360.0)
    }
}
