// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import io.github.abukaram01.smartqibla.R

/** Visual style of the status line under the bearing. */
internal enum class StatusTone(@param:ColorRes val colorRes: Int) {
    NEUTRAL(R.color.text_secondary),
    SUCCESS(R.color.accent_green),
    ERROR(R.color.status_error)
}

/**
 * Every message the status line can show. Modelling them as an enum (rather
 * than storing the displayed string) lets the status be re-rendered in a new
 * language after the activity is recreated.
 *
 * @property takesArgument whether the string contains a `%1$d` placeholder.
 */
internal enum class CalibrationStatus(
    @param:StringRes val textRes: Int,
    val tone: StatusTone,
    val takesArgument: Boolean = false
) {
    DEFAULT(R.string.calibration_status_default, StatusTone.NEUTRAL),
    LOCATING(R.string.locating_in_progress, StatusTone.NEUTRAL),
    WALK_INSTRUCTIONS(R.string.walk_instructions, StatusTone.NEUTRAL),
    WALK_SUCCESS_FIRST(R.string.walk_success_first, StatusTone.SUCCESS),
    WALK_SUCCESS_WITH_DIFF(R.string.walk_success_with_diff, StatusTone.SUCCESS, takesArgument = true),
    WALK_FAILED(R.string.walk_failed, StatusTone.ERROR),
    LOCATION_UNAVAILABLE(R.string.location_unavailable, StatusTone.ERROR),
    GPS_UNAVAILABLE(R.string.gps_service_unavailable, StatusTone.ERROR)
}
