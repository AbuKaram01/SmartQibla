// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.compass

import android.content.Context
import io.github.abukaram01.smartqibla.R

/** The localized captions drawn on the dial. */
internal class CompassLabels(
    val north: String,
    val east: String,
    val south: String,
    val west: String,
    val you: String
) {
    companion object {
        fun load(context: Context) = CompassLabels(
            north = context.getString(R.string.compass_north),
            east = context.getString(R.string.compass_east),
            south = context.getString(R.string.compass_south),
            west = context.getString(R.string.compass_west),
            you = context.getString(R.string.compass_you_label)
        )
    }
}
