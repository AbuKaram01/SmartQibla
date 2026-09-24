// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.sheets

import android.app.Activity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.abukaram01.smartqibla.R
import io.github.abukaram01.smartqibla.about.appVersionName
import io.github.abukaram01.smartqibla.language.AppLanguage
import io.github.abukaram01.smartqibla.language.SupportedLanguages
import io.github.abukaram01.smartqibla.ui.dialogs.DialogHost
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * The settings menu opened by the three-dots button: one row per setting,
 * each showing its current value and leading to its own sheet.
 */
class SettingsSheet(
    private val activity: Activity,
    private val dialogHost: DialogHost,
    private val onLanguageSelected: () -> Unit,
    private val onAboutSelected: () -> Unit
) {

    fun show() {
        if (dialogHost.isShowing) return
        val sheet = BottomSheetDialog(activity)
        val content = activity.layoutInflater.inflate(R.layout.bottom_sheet_settings, null) as ViewGroup

        addRow(
            content, sheet,
            iconRes = R.drawable.ic_language,
            titleRes = R.string.settings_menu_language,
            subtitle = SupportedLanguages.displayNameForTag(AppLanguage.currentTag(activity)),
            onClick = onLanguageSelected
        )
        addRow(
            content, sheet,
            iconRes = R.drawable.ic_info,
            titleRes = R.string.about_title,
            subtitle = activity.getString(R.string.about_version_format, activity.appVersionName()),
            onClick = onAboutSelected
        )

        sheet.setContentView(content)
        dialogHost.show(sheet)
    }

    private fun addRow(
        parent: ViewGroup,
        sheet: BottomSheetDialog,
        @DrawableRes iconRes: Int,
        @StringRes titleRes: Int,
        subtitle: String,
        onClick: () -> Unit
    ) {
        val row = activity.layoutInflater.inflate(R.layout.item_settings_row, parent, false)
        row.findViewById<ImageView>(R.id.ivSettingsRowIcon).setImageResource(iconRes)
        row.findViewById<TextView>(R.id.tvSettingsRowTitle).setText(titleRes)
        row.findViewById<TextView>(R.id.tvSettingsRowSubtitle).text = subtitle
        row.setOnClickListener {
            sheet.dismiss()
            onClick()
        }
        parent.addView(row)
    }
}
