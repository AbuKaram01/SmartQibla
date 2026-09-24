// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * With edge-to-edge enabled, the window extends under the system bars, so
 * this view adds the bar and display-cutout sizes on top of its own padding.
 * Without it the buttons at the screen edges can end up under the status bar
 * or the navigation bar.
 */
internal fun View.extendPaddingBySystemBars() {
    val basePaddingLeft = paddingLeft
    val basePaddingTop = paddingTop
    val basePaddingRight = paddingRight
    val basePaddingBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, windowInsets ->
        val insets = windowInsets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        view.updatePadding(
            left = basePaddingLeft + insets.left,
            top = basePaddingTop + insets.top,
            right = basePaddingRight + insets.right,
            bottom = basePaddingBottom + insets.bottom
        )
        WindowInsetsCompat.CONSUMED
    }
}
