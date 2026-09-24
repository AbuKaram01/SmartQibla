// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.language

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Reads and changes the language the app is displayed in. The picker's data
 * and matching rules live in [SupportedLanguages]; this is its thin Android
 * counterpart.
 */
object AppLanguage {

    /** BCP-47 tag of the language the UI is currently displayed in. */
    fun currentTag(context: Context): String {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        val locale = if (appLocales.isEmpty) null else appLocales.get(0)
        return (locale ?: context.resources.configuration.locales[0]).toLanguageTag()
    }

    /**
     * Switches the app to the language with the given [code].
     *
     * This recreates the running activity, so any screen state must be
     * re-renderable from raw values.
     */
    fun select(code: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
    }
}
