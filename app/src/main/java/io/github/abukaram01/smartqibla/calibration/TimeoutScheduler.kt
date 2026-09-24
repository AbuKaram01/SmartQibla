// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.calibration

/**
 * A single, replaceable timeout. [WalkingCalibrator] only ever waits for one
 * thing at a time, so scheduling a new timeout silently replaces the old one.
 */
interface TimeoutScheduler {

    /** Runs [action] once after [delayMs], replacing any timeout still pending. */
    fun schedule(delayMs: Long, action: () -> Unit)

    /** Cancels the pending timeout, if any. Safe to call repeatedly. */
    fun cancel()
}
