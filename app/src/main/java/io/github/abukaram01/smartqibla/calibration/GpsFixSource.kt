// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.calibration

import io.github.abukaram01.smartqibla.domain.GpsFix

/**
 * Where [WalkingCalibrator] gets its GPS readings from.
 *
 * The calibration logic depends on this small interface rather than on the
 * Android location APIs, so it can be tested on the JVM with a fake source.
 * Live fixes are the only thing it offers: a cached or last-known location
 * is never available, so it can never be mistaken for the current one.
 */
interface GpsFixSource {

    /**
     * Starts continuous GPS updates, replacing any request that is running.
     *
     * @param onFix called for every valid fix delivered while the request is active.
     * @param onGpsDisabled called if the user switches GPS off while the request
     * is running; no further fixes will arrive.
     * @return false if the request itself could not be made (no GPS on this
     * device, or the location permission was revoked).
     */
    fun startUpdates(onFix: (GpsFix) -> Unit, onGpsDisabled: () -> Unit): Boolean

    /** Stops whatever request is currently active. Safe to call repeatedly. */
    fun stop()
}
