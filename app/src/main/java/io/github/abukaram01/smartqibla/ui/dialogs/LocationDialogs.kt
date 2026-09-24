// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.dialogs

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import io.github.abukaram01.smartqibla.R
import io.github.abukaram01.smartqibla.ui.tryStartActivity

/** The two "location is not available - here is how to fix it" prompts. */
class LocationDialogs(private val activity: Activity, private val dialogHost: DialogHost) {

    /** The user refused the location permission: offer to open the app's settings page. */
    fun showPermissionDenied() {
        showSettingsPrompt(
            titleRes = R.string.permission_denied_title,
            messageRes = R.string.permission_denied_message,
            settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", activity.packageName, null)
            }
        )
    }

    /** GPS is switched off: offer to open the system's location settings. */
    fun showGpsDisabled() {
        showSettingsPrompt(
            titleRes = R.string.gps_disabled_title,
            messageRes = R.string.gps_disabled_message,
            settingsIntent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        )
    }

    private fun showSettingsPrompt(
        @StringRes titleRes: Int,
        @StringRes messageRes: Int,
        settingsIntent: Intent
    ) {
        val dialog = AlertDialog.Builder(activity)
            .setTitle(titleRes)
            .setMessage(messageRes)
            // Nothing sensible to do if the device has no such screen;
            // the user can open the settings manually.
            .setPositiveButton(R.string.open_settings) { _, _ -> activity.tryStartActivity(settingsIntent) }
            .setNegativeButton(R.string.cancel, null)
            .create()
        dialogHost.show(dialog)
    }
}
