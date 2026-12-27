// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.domain

/**
 * One GPS reading, reduced to what the app needs.
 *
 * @property position where the device was when the fix was produced.
 * @property courseDegrees the direction of travel (course over ground) in
 * degrees clockwise from true north, or null when this fix carries no usable
 * course - for example because the device is standing still.
 * @property ageMs how long ago the fix was produced, in milliseconds. 0 when
 * the platform gives no timestamp: such a fix is trusted, not dropped.
 */
data class GpsFix(val position: GeoPoint, val courseDegrees: Float?, val ageMs: Long = 0L)
