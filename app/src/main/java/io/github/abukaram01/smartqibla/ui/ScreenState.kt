// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui

import android.os.Bundle
import io.github.abukaram01.smartqibla.domain.GeoPoint

/**
 * Everything the main screen displays, as raw values.
 *
 * The screen is always rendered *from* this state, and this state - never
 * pre-formatted text - is what survives configuration changes. That matters
 * for the in-app language switch, which recreates the activity: restoring
 * saved *strings* would leave the old language on screen.
 */
internal class ScreenState {

    /** Position from the latest live GPS fix of the current or last calibration, or null. */
    var position: GeoPoint? = null

    /** Direction of the last successful walk, used to show how far a repeat reading differs. */
    var lastWalkHeading: Float? = null

    /** Where the compass needle points, or null while no needle should be drawn. */
    var compassBearing: Float? = null

    /** True when [compassBearing] is measured from the user's walking direction, false when from true north. */
    var compassRelative: Boolean = false

    var status: CalibrationStatus = CalibrationStatus.DEFAULT
        private set

    /** The number the current [status] message refers to, if it takes one. */
    var statusArgument: Int? = null
        private set

    fun updateStatus(status: CalibrationStatus, argument: Int? = null) {
        this.status = status
        this.statusArgument = argument
    }

    fun saveTo(outState: Bundle) {
        position?.let {
            outState.putDouble(KEY_LATITUDE, it.latitude)
            outState.putDouble(KEY_LONGITUDE, it.longitude)
        }
        lastWalkHeading?.let { outState.putFloat(KEY_WALK_HEADING, it) }
        compassBearing?.let { outState.putFloat(KEY_COMPASS_BEARING, it) }
        outState.putBoolean(KEY_COMPASS_RELATIVE, compassRelative)
        outState.putString(KEY_STATUS, status.name)
        statusArgument?.let { outState.putInt(KEY_STATUS_ARGUMENT, it) }
    }

    fun restoreFrom(saved: Bundle) {
        if (saved.containsKey(KEY_LATITUDE) && saved.containsKey(KEY_LONGITUDE)) {
            position = GeoPoint.orNull(saved.getDouble(KEY_LATITUDE), saved.getDouble(KEY_LONGITUDE))
        }
        if (saved.containsKey(KEY_WALK_HEADING)) lastWalkHeading = saved.getFloat(KEY_WALK_HEADING)
        if (saved.containsKey(KEY_COMPASS_BEARING)) compassBearing = saved.getFloat(KEY_COMPASS_BEARING)
        compassRelative = saved.getBoolean(KEY_COMPASS_RELATIVE, false)
        restoreStatus(saved)
    }

    private fun restoreStatus(saved: Bundle) {
        val savedStatus = saved.getString(KEY_STATUS)
            ?.let { name -> CalibrationStatus.entries.firstOrNull { it.name == name } }
        val savedArgument = if (saved.containsKey(KEY_STATUS_ARGUMENT)) {
            saved.getInt(KEY_STATUS_ARGUMENT)
        } else {
            null
        }
        // A message that needs a number but has none would render a raw
        // "%1$d"; keep the default message instead.
        if (savedStatus != null && (!savedStatus.takesArgument || savedArgument != null)) {
            updateStatus(savedStatus, savedArgument)
        }
    }

    private companion object {
        const val KEY_LATITUDE = "key_latitude"
        const val KEY_LONGITUDE = "key_longitude"
        const val KEY_WALK_HEADING = "key_walk_heading"
        const val KEY_COMPASS_BEARING = "key_compass_bearing"
        const val KEY_COMPASS_RELATIVE = "key_compass_relative"
        const val KEY_STATUS = "key_status"
        const val KEY_STATUS_ARGUMENT = "key_status_argument"
    }
}
