// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Catches a typo in the details the About screen shows - a wrong address would silently open nowhere. */
class DeveloperInfoTest {

    @Test
    fun developerDetailsArePresent() {
        assertEquals("AbuKaram01", DeveloperInfo.NAME)
        assertTrue(DeveloperInfo.EMAIL.matches(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")))
        assertEquals("abukaram01@proton.me", DeveloperInfo.EMAIL)
    }

    @Test
    fun linksAreSecureAndPointAtTheProject() {
        val links = listOf(
            DeveloperInfo.PROFILE_URL,
            DeveloperInfo.REPOSITORY_URL,
            DeveloperInfo.ISSUES_URL,
            DeveloperInfo.LICENSE_URL
        )
        for (link in links) {
            assertTrue("$link must use https", link.startsWith("https://"))
            assertFalse("$link must not contain spaces", link.contains(' '))
        }
        assertEquals("https://github.com/AbuKaram01", DeveloperInfo.PROFILE_URL)
        assertEquals("https://github.com/AbuKaram01/SmartQibla", DeveloperInfo.REPOSITORY_URL)
        assertEquals("${DeveloperInfo.REPOSITORY_URL}/issues", DeveloperInfo.ISSUES_URL)
    }

    @Test
    fun licenseIsMit() {
        assertEquals("MIT", DeveloperInfo.LICENSE_NAME)
    }
}
