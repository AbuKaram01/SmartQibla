// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.calibration

import io.github.abukaram01.smartqibla.domain.GeoPoint
import io.github.abukaram01.smartqibla.domain.GpsFix
import io.github.abukaram01.smartqibla.domain.HeadingEstimator

/**
 * Finds the user's direction of travel while they walk, and reports it.
 *
 * This is the state machine behind the "Walking Calibration" button. It owns
 * everything about the calibration *process* - when to wait for a first fix,
 * when to give the user time to walk, when to settle for the best available
 * estimate and when to give up - and nothing about how the result is shown.
 * The screen only reacts to the callbacks of [Listener].
 *
 * ## Timeline
 *
 * 1. [start] shows a cached position at once if there is a fresh one, begins
 *    GPS updates, and waits up to [firstFixTimeoutMs] for the first live fix.
 * 2. The first live fix means the position is known; the remaining wait
 *    ([headingTimeoutMs]) is only about walking.
 * 3. The first usable course gives the readings [settleMs] to agree. As soon
 *    as they do, [Listener.onCalibrated] reports the heading.
 * 4. If they never agree, the timeout still reports the best estimate rather
 *    than discarding the user's walk. Only when no course ever arrived does
 *    the calibration fail.
 *
 * Quality control of the readings is [HeadingEstimator]'s job and must never
 * block a calibration, so this class accepts any fix that carries a course.
 *
 * Everything runs on one thread (the main thread on Android); the class is
 * not thread-safe.
 */
class WalkingCalibrator(
    private val source: GpsFixSource,
    private val timeouts: TimeoutScheduler,
    private val listener: Listener,
    private val firstFixTimeoutMs: Long = FIRST_FIX_TIMEOUT_MS,
    private val headingTimeoutMs: Long = HEADING_TIMEOUT_MS,
    private val settleMs: Long = SETTLE_MS,
    private val newEstimator: () -> HeadingEstimator = { HeadingEstimator() }
) {

    /** What the user should be doing right now. */
    enum class Phase {
        /** Waiting for the first position; the user cannot do anything yet. */
        LOCATING,

        /** The position is known; the user should walk in a straight line. */
        WALKING
    }

    /** Why a calibration ended without a heading. */
    enum class Failure {
        /** GPS updates could not be started at all. */
        GPS_UNAVAILABLE,

        /** No live fix ever arrived - a weak signal (indoors, cold start), not the user's fault. */
        NO_POSITION,

        /** Fixes arrived but none carried a usable course: the user did not walk, or GPS is too noisy. */
        NO_HEADING
    }

    /** Receives everything that happens during a calibration, on the thread that drives it. */
    interface Listener {

        /** [isRunning] changed. Called whenever a calibration starts or ends, for any reason. */
        fun onRunningChanged(running: Boolean)

        /** The user's position is now known (from the cache or from a live fix). */
        fun onPositionFound(position: GeoPoint)

        /** The calibration moved on to [phase]. */
        fun onPhaseChanged(phase: Phase)

        /** Calibration succeeded: [heading] is the direction of travel, degrees clockwise from true north. */
        fun onCalibrated(heading: Double)

        /** Calibration ended without a heading. */
        fun onFailed(failure: Failure)

        /** The user switched GPS off while a calibration was running. */
        fun onGpsDisabled()
    }

    companion object {
        /** How long to wait for the very first GPS fix (a cold start can be slow). */
        const val FIRST_FIX_TIMEOUT_MS = 60_000L

        /** How long the user gets to walk once a fix is available. */
        const val HEADING_TIMEOUT_MS = 30_000L

        /**
         * After the first usable GPS course arrives, how long to keep
         * collecting readings in the hope that they settle. When this runs
         * out, the best available estimate is used instead of giving up.
         */
        const val SETTLE_MS = 4_000L
    }

    /** True from [start] until the calibration succeeds, fails or is stopped. */
    var isRunning = false
        private set

    private var liveFixReceived = false
    private var estimator = newEstimator()

    /** Begins a calibration. Must only be called once GPS is known to be available and permitted. */
    fun start() {
        source.stop()
        timeouts.cancel()
        liveFixReceived = false
        estimator = newEstimator()
        setRunning(true)

        // A recent cached fix lets the screen show the Qibla bearing at once
        // and lets the user start walking while the GPS warms up.
        val cachedPosition = source.bestRecentFix()?.position
        if (cachedPosition != null) {
            listener.onPositionFound(cachedPosition)
            listener.onPhaseChanged(Phase.WALKING)
        } else {
            listener.onPhaseChanged(Phase.LOCATING)
        }

        val started = source.startUpdates(onFix = ::onFix, onGpsDisabled = ::onGpsDisabled)
        if (!started) {
            setRunning(false)
            listener.onFailed(Failure.GPS_UNAVAILABLE)
            return
        }
        timeouts.schedule(firstFixTimeoutMs, ::onTimeout)
    }

    /** Abandons a running calibration without reporting anything. Safe to call at any time. */
    fun stop() = shutDown()

    private fun onFix(fix: GpsFix) {
        if (!isRunning) return

        if (!liveFixReceived) {
            liveFixReceived = true
            listener.onPositionFound(fix.position)
            listener.onPhaseChanged(Phase.WALKING)
            // The position is known, so the remaining wait is only about walking.
            timeouts.schedule(headingTimeoutMs, ::onTimeout)
        }

        val course = fix.courseDegrees ?: return
        val isFirstReading = estimator.sampleCount == 0
        val heading = estimator.addSample(course.toDouble())
        when {
            heading != null -> finish(heading)
            // A course is available. Give the readings a few seconds to settle;
            // if they do not, the timeout accepts the best estimate rather than failing.
            isFirstReading -> timeouts.schedule(settleMs, ::onTimeout)
        }
    }

    private fun onTimeout() {
        if (!isRunning) return
        // Readings were collected but never agreed well enough to be called
        // stable: use the best estimate rather than discarding the user's walk.
        val bestEstimate = estimator.bestEstimate()
        if (bestEstimate != null) {
            finish(bestEstimate)
            return
        }
        shutDown()
        // If no live fix ever arrived the problem is the GPS signal, not the walking.
        listener.onFailed(if (liveFixReceived) Failure.NO_HEADING else Failure.NO_POSITION)
    }

    private fun onGpsDisabled() {
        if (!isRunning) return
        shutDown()
        listener.onGpsDisabled()
    }

    private fun finish(heading: Double) {
        shutDown()
        listener.onCalibrated(heading)
    }

    private fun shutDown() {
        source.stop()
        timeouts.cancel()
        setRunning(false)
    }

    private fun setRunning(running: Boolean) {
        if (isRunning == running) return
        isRunning = running
        listener.onRunningChanged(running)
    }
}
