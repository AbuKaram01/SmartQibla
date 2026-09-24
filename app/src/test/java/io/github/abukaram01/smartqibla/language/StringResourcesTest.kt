// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.language

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Keeps all translations in step with the default (English) strings: a missing
 * translation would show English in that language, and a changed placeholder
 * would crash `getString` at runtime.
 */
class StringResourcesTest {

    private val resDir = File("src/main/res")

    private class StringEntry(val name: String, val text: String, val needsTranslation: Boolean)

    private fun readStrings(file: File): Map<String, StringEntry> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as Element }.associate { element ->
            val name = element.getAttribute("name")
            val untranslated = element.getAttribute("translatable") == "false" ||
                    element.getAttribute("tools:ignore").contains("MissingTranslation")
            name to StringEntry(name, element.textContent, needsTranslation = !untranslated)
        }
    }

    private fun placeholders(text: String): List<String> =
        Regex("%\\d+\\$[a-zA-Z]").findAll(text).map { it.value }.sorted().toList()

    private fun localeFolders(): List<File> =
        SupportedLanguages.codes.filter { it != "en" }.map {
            // Android's resource qualifier for Indonesian is the legacy "in".
            File(resDir, "values-" + if (it == "id") "in" else it)
        }

    @Test
    fun everyLanguageTranslatesEveryString() {
        assumeTrue("resources not found from the working directory", resDir.isDirectory)
        val defaults = readStrings(File(resDir, "values/strings.xml")).values.filter { it.needsTranslation }
        assertTrue(defaults.isNotEmpty())

        for (folder in localeFolders()) {
            val translated = readStrings(File(folder, "strings.xml"))
            val missing = defaults.map { it.name }.filter { it !in translated }
            assertTrue("${folder.name} is missing: $missing", missing.isEmpty())
        }
    }

    @Test
    fun translationsKeepTheFormatPlaceholders() {
        assumeTrue("resources not found from the working directory", resDir.isDirectory)
        val defaults = readStrings(File(resDir, "values/strings.xml"))

        for (folder in localeFolders()) {
            for ((name, entry) in readStrings(File(folder, "strings.xml"))) {
                val original = defaults[name] ?: continue
                assertEquals(
                    "placeholders of $name in ${folder.name}",
                    placeholders(original.text),
                    placeholders(entry.text)
                )
            }
        }
    }

    @Test
    fun noTranslationDefinesAStringTheDefaultLacks() {
        assumeTrue("resources not found from the working directory", resDir.isDirectory)
        val defaults = readStrings(File(resDir, "values/strings.xml")).keys

        for (folder in localeFolders()) {
            val extra = readStrings(File(folder, "strings.xml")).keys - defaults
            assertTrue("${folder.name} has strings unknown to the default set: $extra", extra.isEmpty())
        }
    }
}
