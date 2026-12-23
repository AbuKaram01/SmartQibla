// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.sheets

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import io.github.abukaram01.smartqibla.R
import io.github.abukaram01.smartqibla.language.AppLanguage
import io.github.abukaram01.smartqibla.language.SupportedLanguages
import io.github.abukaram01.smartqibla.ui.dialogs.DialogHost
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.util.Locale

/** The language picker: every supported language, written in itself, with the current one checked. */
class LanguageSheet(
    private val activity: Activity,
    private val dialogHost: DialogHost
) {

    fun show() {
        if (dialogHost.isShowing) return
        val sheet = BottomSheetDialog(activity)
        val view = activity.layoutInflater.inflate(R.layout.bottom_sheet_language, null)
        val container = view.findViewById<LinearLayout>(R.id.languageListContainer)
        val currentIndex = SupportedLanguages.effectiveIndexForTag(AppLanguage.currentTag(activity))

        SupportedLanguages.names.forEachIndexed { index, name ->
            val code = SupportedLanguages.codes[index]
            container.addView(createRow(container, sheet, name, code, isCurrent = index == currentIndex))
        }

        sheet.setContentView(view)
        // The list is long; open fully expanded so every language is reachable.
        sheet.behavior.skipCollapsed = true
        sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialogHost.show(sheet)
    }

    private fun createRow(
        container: ViewGroup,
        sheet: BottomSheetDialog,
        name: String,
        code: String,
        isCurrent: Boolean
    ): View {
        val row = activity.layoutInflater.inflate(R.layout.item_language_row, container, false)
        // Every row is laid out left-to-right, whatever language the app is currently
        // shown in, so all the names start at the same left edge and the check mark
        // sits at the right edge. Each name still reads in its own direction.
        row.layoutDirection = View.LAYOUT_DIRECTION_LTR
        row.findViewById<TextView>(R.id.tvLanguageName).apply {
            text = name
            // Lets text rendering and screen readers treat each name in its own language.
            textLocale = Locale.forLanguageTag(code)
            textDirection = if (SupportedLanguages.isRtl(code)) {
                View.TEXT_DIRECTION_RTL
            } else {
                View.TEXT_DIRECTION_LTR
            }
        }
        row.findViewById<View>(R.id.ivChecked).visibility = if (isCurrent) View.VISIBLE else View.GONE
        // Exposes the current choice to screen readers, which cannot see the check icon.
        row.isSelected = isCurrent
        row.setOnClickListener {
            sheet.dismiss()
            // Triggers an activity recreation; the screen is re-rendered from raw state.
            AppLanguage.select(code)
        }
        return row
    }
}
