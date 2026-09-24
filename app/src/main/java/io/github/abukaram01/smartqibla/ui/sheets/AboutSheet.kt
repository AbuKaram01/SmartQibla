// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.sheets

import android.app.Activity
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import io.github.abukaram01.smartqibla.R
import io.github.abukaram01.smartqibla.about.DeveloperInfo
import io.github.abukaram01.smartqibla.about.appVersionName
import io.github.abukaram01.smartqibla.ui.composeEmailIntent
import io.github.abukaram01.smartqibla.ui.copyToClipboard
import io.github.abukaram01.smartqibla.ui.dialogs.DialogHost
import io.github.abukaram01.smartqibla.ui.tryStartActivity
import io.github.abukaram01.smartqibla.ui.viewUrlIntent
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * The About screen: the app and its version, who made it, and where to find
 * the source code, report a problem and read the license.
 *
 * Links open in the user's own browser or mail app, so the app itself still
 * needs no internet permission. If the device has no app that can open a
 * link, its text is copied to the clipboard instead.
 */
class AboutSheet(
    private val activity: Activity,
    private val dialogHost: DialogHost
) {

    /** One line of the About screen. A null [onClick] makes the row plain, non-interactive text. */
    private class Entry(
        @param:StringRes val labelRes: Int,
        val value: String,
        val onClick: (() -> Unit)? = null
    )

    fun show() {
        if (dialogHost.isShowing) return
        val sheet = BottomSheetDialog(activity)
        val view = activity.layoutInflater.inflate(R.layout.bottom_sheet_about, null)

        view.findViewById<TextView>(R.id.tvAboutVersion).text =
            activity.getString(R.string.about_version_format, activity.appVersionName())

        val container = view.findViewById<LinearLayout>(R.id.aboutRowsContainer)
        for (entry in entries()) {
            container.addView(createRow(container, entry))
        }

        sheet.setContentView(view)
        // The content can be taller than the default peek height on short screens.
        sheet.behavior.skipCollapsed = true
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialogHost.show(sheet)
    }

    private fun entries(): List<Entry> = listOf(
        Entry(R.string.about_developer_label, DeveloperInfo.NAME) {
            open(viewUrlIntent(DeveloperInfo.PROFILE_URL), fallbackText = DeveloperInfo.PROFILE_URL)
        },
        Entry(R.string.about_email_label, DeveloperInfo.EMAIL) {
            open(
                composeEmailIntent(DeveloperInfo.EMAIL, activity.getString(R.string.app_name)),
                fallbackText = DeveloperInfo.EMAIL
            )
        },
        Entry(R.string.about_source_code_label, DeveloperInfo.REPOSITORY_URL.withoutScheme()) {
            open(viewUrlIntent(DeveloperInfo.REPOSITORY_URL), fallbackText = DeveloperInfo.REPOSITORY_URL)
        },
        Entry(R.string.about_report_issue_label, DeveloperInfo.ISSUES_URL.withoutScheme()) {
            open(viewUrlIntent(DeveloperInfo.ISSUES_URL), fallbackText = DeveloperInfo.ISSUES_URL)
        },
        Entry(R.string.about_license_label, DeveloperInfo.LICENSE_NAME) {
            open(viewUrlIntent(DeveloperInfo.LICENSE_URL), fallbackText = DeveloperInfo.LICENSE_URL)
        }
    )

    private fun createRow(container: ViewGroup, entry: Entry): View {
        val row = activity.layoutInflater.inflate(R.layout.item_about_row, container, false)
        row.findViewById<TextView>(R.id.tvAboutLabel).setText(entry.labelRes)
        row.findViewById<TextView>(R.id.tvAboutValue).text = entry.value

        val onClick = entry.onClick
        if (onClick != null) {
            row.setOnClickListener { onClick() }
        } else {
            // Plain information: no ripple, no "open" arrow, not announced as a button.
            row.background = null
            row.isClickable = false
            row.findViewById<View>(R.id.ivAboutOpen).visibility = View.GONE
        }
        return row
    }

    /** Opens [intent]; when nothing on the device can handle it, copies [fallbackText] instead. */
    private fun open(intent: Intent, fallbackText: String) {
        if (!activity.tryStartActivity(intent)) {
            activity.copyToClipboard(
                label = activity.getString(R.string.app_name),
                text = fallbackText,
                confirmation = R.string.about_copied
            )
        }
    }

    private fun String.withoutScheme(): String = removePrefix("https://")
}
