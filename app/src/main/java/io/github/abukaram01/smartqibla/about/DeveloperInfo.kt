// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.about

/**
 * Who made the app and where its source lives. The single place to edit when
 * any of these details change; the About screen reads everything from here.
 *
 * None of these values are translated, so they are plain constants rather
 * than string resources.
 */
object DeveloperInfo {

    const val NAME = "AbuKaram01"
    const val EMAIL = "abukaram01@proton.me"

    const val PROFILE_URL = "https://github.com/$NAME"

    const val REPOSITORY_URL = "$PROFILE_URL/SmartQibla"
    const val ISSUES_URL = "$REPOSITORY_URL/issues"

    const val LICENSE_NAME = "MIT"
    const val LICENSE_URL = "https://opensource.org/license/mit"
}
