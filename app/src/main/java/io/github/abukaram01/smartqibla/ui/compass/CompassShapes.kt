// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.compass

import android.graphics.Path
import kotlin.math.cos
import kotlin.math.sin

/** Adds a regular polygon whose first vertex lies at [rotationDeg] clockwise from the top. */
internal fun Path.addRegularPolygon(
    x: Float, y: Float, polygonRadius: Float, sides: Int, rotationDeg: Float
) {
    for (i in 0 until sides) {
        val radians = Math.toRadians(rotationDeg + i * 360.0 / sides)
        val px = x + polygonRadius * sin(radians).toFloat()
        val py = y - polygonRadius * cos(radians).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}

/** Adds a star with [points] tips, the first one pointing straight up. */
internal fun Path.addStar(
    x: Float, y: Float, outerRadius: Float, innerRadius: Float, points: Int
) {
    for (i in 0 until points * 2) {
        val starRadius = if (i % 2 == 0) outerRadius else innerRadius
        val radians = Math.toRadians(i * 180.0 / points)
        val px = x + starRadius * sin(radians).toFloat()
        val py = y - starRadius * cos(radians).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}
