// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.about

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Keeps the license declared in every source file in step with the one the
 * About screen shows ([DeveloperInfo.LICENSE_NAME]) and with the LICENSE file.
 */
class LicenseHeaderTest {

    private val licenseId = "SPDX-License-Identifier: ${DeveloperInfo.LICENSE_NAME}"

    // Built from two pieces so that this file does not match its own search.
    private val oldLicenseText = "GNU General" + " Public License"

    private fun sourceFiles(): List<File> {
        val sources = File("src").walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "xml") }
            .toList()
        return sources + listOf(File("build.gradle.kts")).filter { it.isFile }
    }

    @Test
    fun everySourceFileDeclaresTheProjectLicense() {
        assumeTrue("sources not found from the working directory", File("src").isDirectory)
        val missing = sourceFiles().filter { licenseId !in it.readText() }.map { it.path }
        assertTrue("files without '$licenseId': $missing", missing.isEmpty())
    }

    @Test
    fun noSourceFileStillCarriesAnOlderLicenseText() {
        assumeTrue("sources not found from the working directory", File("src").isDirectory)
        val stale = sourceFiles().filter { oldLicenseText in it.readText() }.map { it.path }
        assertTrue("files with an old license text: $stale", stale.isEmpty())
    }

    @Test
    fun licenseFileIsTheDeclaredLicense() {
        val licenseFile = File("../LICENSE")
        assumeTrue("LICENSE not found from the working directory", licenseFile.isFile)
        assertTrue(licenseFile.readText().startsWith("${DeveloperInfo.LICENSE_NAME} License"))
    }
}
