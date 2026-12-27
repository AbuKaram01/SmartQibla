// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.calibration

import io.github.abukaram01.smartqibla.calibration.WalkingCalibrator.Failure
import io.github.abukaram01.smartqibla.calibration.WalkingCalibrator.Phase
import io.github.abukaram01.smartqibla.domain.GeoPoint
import io.github.abukaram01.smartqibla.domain.GpsFix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Walks [WalkingCalibrator] through every branch of its timeline using a fake
 * GPS source and a hand-driven clock, so no Android framework is involved.
 */
class WalkingCalibratorTest {

    private val cairo = GeoPoint(30.0444, 31.2357)
    private val source = FakeSource()
    private val timeouts = FakeTimeouts()
    private val listener = RecordingListener()
    private val calibrator = WalkingCalibrator(
        source = source,
        timeouts = timeouts,
        listener = listener,
        firstFixTimeoutMs = 60_000L,
        headingTimeoutMs = 30_000L
    )

    // ---- Starting -------------------------------------------------------

    @Test
    fun start_showsNoPositionUntilTheFirstLiveFix() {
        calibrator.start()

        assertTrue(calibrator.isRunning)
        assertEquals(listOf(true), listener.runningChanges)
        assertTrue(listener.positions.isEmpty())
        assertEquals(listOf(Phase.LOCATING), listener.phases)
        assertEquals(60_000L, timeouts.pendingDelay)
    }

    @Test
    fun start_failsImmediatelyWhenGpsUpdatesCannotBeStarted() {
        source.canStart = false

        calibrator.start()

        assertFalse(calibrator.isRunning)
        assertEquals(listOf(true, false), listener.runningChanges)
        assertEquals(listOf(Failure.GPS_UNAVAILABLE), listener.failures)
        assertNull(timeouts.pendingDelay)
    }

    // ---- Live fixes -----------------------------------------------------

    @Test
    fun theFirstLiveFix_fixesThePositionAndSwitchesToTheWalkingTimeout() {
        calibrator.start()

        source.deliver(GpsFix(cairo, courseDegrees = null))

        assertEquals(listOf(cairo), listener.positions)
        assertEquals(listOf(Phase.LOCATING, Phase.WALKING), listener.phases)
        assertEquals(30_000L, timeouts.pendingDelay)
    }

    @Test
    fun everyFreshFix_updatesThePosition() {
        val later = GeoPoint(30.0450, 31.2360)
        calibrator.start()

        source.deliver(GpsFix(cairo, courseDegrees = null))
        source.deliver(GpsFix(later, courseDegrees = null))

        assertEquals(listOf(cairo, later), listener.positions)
        assertEquals("the walking phase is announced once", listOf(Phase.LOCATING, Phase.WALKING), listener.phases)
    }

    @Test
    fun aStaleFix_isIgnoredCompletely() {
        calibrator.start()

        source.deliver(GpsFix(cairo, 90f, ageMs = 60_000L))

        assertTrue(listener.positions.isEmpty())
        assertEquals(listOf(Phase.LOCATING), listener.phases)
        assertEquals(60_000L, timeouts.pendingDelay)
        assertTrue(listener.headings.isEmpty())
    }

    @Test
    fun aFixJustInsideTheAgeLimit_isAccepted() {
        calibrator.start()

        source.deliver(GpsFix(cairo, courseDegrees = null, ageMs = WalkingCalibrator.MAX_FIX_AGE_MS))

        assertEquals(listOf(cairo), listener.positions)
    }

    @Test
    fun threeAgreeingCourses_finishTheCalibration() {
        calibrator.start()

        source.deliver(GpsFix(cairo, 90f))
        source.deliver(GpsFix(cairo, 92f))
        assertTrue(calibrator.isRunning)
        source.deliver(GpsFix(cairo, 91f))

        assertFalse(calibrator.isRunning)
        assertEquals(1, listener.headings.size)
        assertEquals(91.0, listener.headings.single(), 1e-6)
        assertEquals(listOf(true, false), listener.runningChanges)
        assertTrue("GPS must be switched off once the heading is known", source.stopCount > 0 && !source.active)
        assertNull(timeouts.pendingDelay)
    }

    @Test
    fun oneReading_doesNotCutTheGpsShort() {
        calibrator.start()

        source.deliver(GpsFix(cairo, 90f))

        assertTrue(calibrator.isRunning)
        assertTrue("GPS must stay on until the direction is known", source.active)
        assertEquals("a full walking window, not a few seconds", 30_000L, timeouts.pendingDelay)
        assertTrue(listener.headings.isEmpty())
    }

    @Test
    fun readingsThatNeverSettle_stillCalibrateWithTheBestEstimate() {
        calibrator.start()
        source.deliver(GpsFix(cairo, 90f))
        source.deliver(GpsFix(cairo, 200f))

        timeouts.fire()

        assertFalse(calibrator.isRunning)
        assertTrue(listener.failures.isEmpty())
        assertEquals(1, listener.headings.size)
    }

    @Test
    fun fixesWithoutACourse_neverCountAsReadings() {
        calibrator.start()

        repeat(5) { source.deliver(GpsFix(cairo, courseDegrees = null)) }

        assertTrue(calibrator.isRunning)
        assertTrue(listener.headings.isEmpty())
    }

    // ---- Failing --------------------------------------------------------

    @Test
    fun timeoutWithALiveFixButNoCourse_blamesTheWalking() {
        calibrator.start()
        source.deliver(GpsFix(cairo, courseDegrees = null))

        timeouts.fire()

        assertFalse(calibrator.isRunning)
        assertEquals(listOf(Failure.NO_HEADING), listener.failures)
        assertTrue(listener.headings.isEmpty())
    }

    @Test
    fun timeoutWithoutAnyLiveFix_blamesTheGpsSignal() {
        calibrator.start()

        timeouts.fire()

        assertFalse(calibrator.isRunning)
        assertEquals(listOf(Failure.NO_POSITION), listener.failures)
    }

    @Test
    fun staleFixesOnly_endWithoutAPosition() {
        calibrator.start()
        source.deliver(GpsFix(cairo, 90f, ageMs = 60_000L))

        timeouts.fire()

        assertEquals(listOf(Failure.NO_POSITION), listener.failures)
        assertTrue(listener.positions.isEmpty())
    }

    // ---- Stopping -------------------------------------------------------

    @Test
    fun gpsSwitchedOffDuringCalibration_isReportedAndStopsEverything() {
        calibrator.start()

        source.disableGps()

        assertFalse(calibrator.isRunning)
        assertEquals(1, listener.gpsDisabledCount)
        assertNull(timeouts.pendingDelay)
        assertEquals(listOf(true, false), listener.runningChanges)
    }

    @Test
    fun stop_cancelsQuietlyAndIgnoresLateFixes() {
        calibrator.start()

        calibrator.stop()
        source.deliver(GpsFix(cairo, 90f))
        source.deliver(GpsFix(cairo, 91f))
        source.deliver(GpsFix(cairo, 92f))

        assertFalse(calibrator.isRunning)
        assertEquals(listOf(true, false), listener.runningChanges)
        assertTrue(listener.headings.isEmpty())
        assertTrue(listener.failures.isEmpty())
        assertNull(timeouts.pendingDelay)
    }

    @Test
    fun stop_whenIdleDoesNothingVisible() {
        calibrator.stop()
        calibrator.stop()

        assertTrue(listener.runningChanges.isEmpty())
    }

    @Test
    fun aSecondCalibration_startsFromScratch() {
        calibrator.start()
        source.deliver(GpsFix(cairo, 10f))
        calibrator.stop()

        calibrator.start()
        // Only one reading so far: the stale one from the first run must not count.
        source.deliver(GpsFix(cairo, 200f))
        source.deliver(GpsFix(cairo, 201f))

        assertTrue(calibrator.isRunning)
        assertTrue(listener.headings.isEmpty())
    }

    // ---- Test doubles ---------------------------------------------------

    private class FakeSource : GpsFixSource {
        var canStart = true
        var active = false
        var stopCount = 0
        private var onFix: ((GpsFix) -> Unit)? = null
        private var onGpsDisabled: (() -> Unit)? = null

        override fun startUpdates(onFix: (GpsFix) -> Unit, onGpsDisabled: () -> Unit): Boolean {
            if (!canStart) return false
            this.onFix = onFix
            this.onGpsDisabled = onGpsDisabled
            active = true
            return true
        }

        override fun stop() {
            stopCount++
            active = false
        }

        /** Delivers [fix] the way the platform would - including late, after a stop. */
        fun deliver(fix: GpsFix) {
            onFix?.invoke(fix)
        }

        fun disableGps() {
            onGpsDisabled?.invoke()
        }
    }

    private class FakeTimeouts : TimeoutScheduler {
        var pendingDelay: Long? = null
            private set
        private var pendingAction: (() -> Unit)? = null

        override fun schedule(delayMs: Long, action: () -> Unit) {
            pendingDelay = delayMs
            pendingAction = action
        }

        override fun cancel() {
            pendingDelay = null
            pendingAction = null
        }

        /** Lets the pending timeout elapse. */
        fun fire() {
            val action = pendingAction ?: error("no timeout is pending")
            pendingDelay = null
            pendingAction = null
            action()
        }
    }

    private class RecordingListener : WalkingCalibrator.Listener {
        val runningChanges = mutableListOf<Boolean>()
        val positions = mutableListOf<GeoPoint>()
        val phases = mutableListOf<Phase>()
        val headings = mutableListOf<Double>()
        val failures = mutableListOf<Failure>()
        var gpsDisabledCount = 0

        override fun onRunningChanged(running: Boolean) { runningChanges += running }
        override fun onPositionFound(position: GeoPoint) { positions += position }
        override fun onPhaseChanged(phase: Phase) { phases += phase }
        override fun onCalibrated(heading: Double) { headings += heading }
        override fun onFailed(failure: Failure) { failures += failure }
        override fun onGpsDisabled() { gpsDisabledCount++ }
    }
}
