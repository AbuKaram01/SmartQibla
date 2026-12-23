// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.language

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Guards the language list against drifting out of sync with the app's resources. */
class SupportedLanguagesTest {

    @Test
    fun namesAndCodesAreParallelAndUnique() {
        assertEquals(SupportedLanguages.names.size, SupportedLanguages.codes.size)
        assertEquals(SupportedLanguages.codes.size, SupportedLanguages.codes.toSet().size)
    }

    @Test
    fun tagsAreReducedToTheLanguageCode() {
        assertEquals("ar", SupportedLanguages.normalizeLanguage("ar-EG"))
        assertEquals("zh", SupportedLanguages.normalizeLanguage("zh-Hans-CN"))
        assertEquals("es", SupportedLanguages.normalizeLanguage("es-419"))
        assertEquals("ar", SupportedLanguages.normalizeLanguage("ar,en"))
        assertEquals("", SupportedLanguages.normalizeLanguage(""))
        assertEquals("", SupportedLanguages.normalizeLanguage(null))
    }

    @Test
    fun legacyIndonesianCodeIsRecognized() {
        // Android still reports Indonesian as "in".
        assertEquals("id", SupportedLanguages.normalizeLanguage("in"))
        assertEquals("id", SupportedLanguages.normalizeLanguage("id-ID"))
        assertEquals(SupportedLanguages.codes.indexOf("id"), SupportedLanguages.indexForTag("in"))
    }

    @Test
    fun matchingIsExactNotPrefixBased() {
        // "haw" (Hawaiian) must not be mistaken for "ha" (Hausa).
        assertEquals(-1, SupportedLanguages.indexForTag("haw"))
        assertEquals(-1, SupportedLanguages.indexForTag("ja"))
    }

    @Test
    fun unsupportedLanguagesFallBackToEnglish() {
        // The default resource set (res/values) is English.
        assertEquals("English", SupportedLanguages.displayNameForTag("ja"))
        assertEquals("English", SupportedLanguages.displayNameForTag(null))
        assertEquals("عربي", SupportedLanguages.displayNameForTag("ar-SA"))
    }

    @Test
    fun rtlLanguagesAreFlagged() {
        assertTrue(SupportedLanguages.isRtl("ar"))
        assertTrue(SupportedLanguages.isRtl("fa"))
        assertTrue(!SupportedLanguages.isRtl("en"))
    }

    @Test
    fun rightToLeftLanguagesComeFirstInThePicker() {
        val flags = SupportedLanguages.codes.map { SupportedLanguages.isRtl(it) }
        val rtlCount = flags.count { it }
        assertTrue("there must be right-to-left languages", rtlCount > 0)
        assertEquals(
            "right-to-left languages must fill the top of the list, with none after them",
            List(rtlCount) { true } + List(flags.size - rtlCount) { false },
            flags
        )
    }

    @Test
    fun namesStayAlignedWithTheirCodes() {
        val byCode = SupportedLanguages.codes.zip(SupportedLanguages.names).toMap()
        assertEquals("عربي", byCode["ar"])
        assertEquals("فارسی", byCode["fa"])
        assertEquals("اردو", byCode["ur"])
        assertEquals("پښتو", byCode["ps"])
        assertEquals("English", byCode["en"])
        assertEquals("中文", byCode["zh"])
    }

    @Test
    fun everyLanguageHasAStringResourceFolder() {
        val resDir = File("src/main/res")
        assumeTrue("resources not found from the working directory", resDir.isDirectory)
        for (code in SupportedLanguages.codes) {
            if (code == "en") continue // English lives in the default res/values folder.
            // Android's resource qualifier for Indonesian is the legacy "in".
            val qualifier = if (code == "id") "in" else code
            assertTrue(
                "missing res/values-$qualifier/strings.xml",
                File(resDir, "values-$qualifier/strings.xml").isFile
            )
        }
    }
}
