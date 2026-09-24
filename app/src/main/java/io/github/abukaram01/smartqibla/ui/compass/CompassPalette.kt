// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.compass

import android.content.Context
import io.github.abukaram01.smartqibla.R
import kotlin.math.roundToInt

/**
 * Every color of the compass dial: the base palette from `colors.xml` plus the
 * translucent variants the drawing needs. The variants are blended once here
 * so that drawing does no color math.
 */
internal class CompassPalette(context: Context) {

    val gold = context.getColor(R.color.compass_gold)
    val goldLight = context.getColor(R.color.compass_gold_light)
    val goldDark = context.getColor(R.color.compass_gold_dark)
    val emeraldLight = context.getColor(R.color.compass_emerald_light)
    val emerald = context.getColor(R.color.compass_emerald)
    val emeraldDeep = context.getColor(R.color.compass_emerald_deep)
    val ivory = context.getColor(R.color.compass_ivory)
    val kaabaBlack = context.getColor(R.color.compass_kaaba)

    val goldA65 = withAlpha(gold, 0.65f)
    val goldA60 = withAlpha(gold, 0.60f)
    val goldA55 = withAlpha(gold, 0.55f)
    val goldA40 = withAlpha(gold, 0.40f)
    val goldA30 = withAlpha(gold, 0.30f)
    val goldA14 = withAlpha(gold, 0.14f)
    val goldLightA28 = withAlpha(goldLight, 0.28f)
    val goldLightA90 = withAlpha(goldLight, 0.90f)
    val emeraldLightA18 = withAlpha(emeraldLight, 0.18f)
    val emeraldDeepA60 = withAlpha(emeraldDeep, 0.60f)
    val ivoryA80 = withAlpha(ivory, 0.80f)
    val ivoryA50 = withAlpha(ivory, 0.50f)

    /** Returns [color] with its alpha channel replaced by [fraction] (0 = clear, 1 = opaque). */
    private fun withAlpha(color: Int, fraction: Float): Int =
        (color and 0x00FFFFFF) or ((fraction * 255f).roundToInt() shl 24)
}
