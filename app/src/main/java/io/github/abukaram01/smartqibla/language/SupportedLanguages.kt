// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.language

import java.util.Locale

/**
 * Data and lookup logic for the app's language picker. Pulled out of
 * MainActivity so the language list and matching logic can be reasoned
 * about (and tested) on their own.
 *
 * [names] and [codes] are parallel arrays: names[i] is always the
 * display name for codes[i]. Codes are lowercase ISO 639-1 language codes.
 */
object SupportedLanguages {

    /**
     * Native display name of every supported language, in picker order: the
     * right-to-left languages come first, then all the others.
     */
    val names = arrayOf(
        "عربي", "فارسی", "اردو", "پښتو",
        "English", "Bahasa Indonesia", "Bahasa Melayu", "Türkçe", "বাংলা", "Hausa",
        "Kiswahili", "Soomaali", "Bosanski", "Shqip", "Azərbaycan", "Қазақша", "Oʻzbekcha",
        "Español", "Français", "Deutsch", "Português", "Русский", "हिन्दी", "中文"
    )

    /** Language code matching each entry of [names]. */
    val codes = arrayOf(
        "ar", "fa", "ur", "ps",
        "en", "id", "ms", "tr", "bn", "ha",
        "sw", "so", "bs", "sq", "az", "kk", "uz",
        "es", "fr", "de", "pt", "ru", "hi", "zh"
    )

    /** Languages written right-to-left. The picker lists them before all the others. */
    private val rtlCodes = setOf("ar", "fa", "ur", "ps")

    /**
     * Code of the language the UI falls back to when the device language is
     * not supported. The default resource set (`res/values`) is English, so
     * that is what the user actually sees in that situation.
     */
    private const val DEFAULT_CODE = "en"

    /** Index of [DEFAULT_CODE] in [codes]; it is not first, so it must be looked up. */
    private val defaultIndex = codes.indexOf(DEFAULT_CODE)

    /** Whether the language with the given [code] is written right-to-left. */
    fun isRtl(code: String): Boolean = code in rtlCodes

    /**
     * Reduces a BCP-47 language tag (or a comma-separated list of tags, as
     * returned by `LocaleListCompat.toLanguageTags()`) to a bare, modern
     * language code.
     *
     * Only the first tag of a list is considered, region and script subtags
     * are dropped ("ar-EG" -> "ar", "zh-Hans-CN" -> "zh"), and the legacy
     * codes that Android and older JVMs still report are mapped to their
     * current equivalents ("in" -> "id", "iw" -> "he", "ji" -> "yi").
     *
     * @return the normalized code, or an empty string when the tag is blank
     * or malformed.
     */
    fun normalizeLanguage(tag: String?): String {
        if (tag.isNullOrBlank()) return ""
        val language = Locale.forLanguageTag(tag.substringBefore(',').trim()).language
        return when (language) {
            "in" -> "id"
            "iw" -> "he"
            "ji" -> "yi"
            else -> language
        }
    }

    /**
     * Index of the supported language matching [tag], or -1 if the language
     * is not supported. Matching is exact on the language code, so a tag such
     * as "haw" (Hawaiian) is never mistaken for "ha" (Hausa).
     */
    fun indexForTag(tag: String?): Int = codes.indexOf(normalizeLanguage(tag))

    /**
     * Index of the language the UI is actually displayed in for [tag]: the
     * matching entry, or the fallback language for unsupported tags.
     */
    fun effectiveIndexForTag(tag: String?): Int =
        indexForTag(tag).let { if (it >= 0) it else defaultIndex }

    /** Native display name of the language the UI is displayed in for [tag]. */
    fun displayNameForTag(tag: String?): String = names[effectiveIndexForTag(tag)]
}
