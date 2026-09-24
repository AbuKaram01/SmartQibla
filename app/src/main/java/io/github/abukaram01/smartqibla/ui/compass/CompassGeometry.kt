// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.compass

import android.graphics.Path
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The layout of the dial for one view size: where its center is, how large it
 * is, and every tick array and path that depends on those. Everything is
 * built once by [rebuild] when the size changes, so drawing allocates nothing.
 *
 * The needle and top marker are built pointing straight up; the renderer
 * rotates the canvas around the hub to aim the needle.
 */
internal class CompassGeometry {

    var centerX = 0f
        private set
    var centerY = 0f
        private set

    /** Dial radius in pixels; zero while there is no room to draw. */
    var radius = 0f
        private set

    /** Line segments (`x1, y1, x2, y2` per tick) for each visual weight of tick mark. */
    var cardinalTicks = FloatArray(0)
        private set
    var majorTicks = FloatArray(0)
        private set
    var midTicks = FloatArray(0)
        private set
    var minorTicks = FloatArray(0)
        private set

    val khatamSquareA = Path()
    val khatamSquareB = Path()
    val star16 = Path()
    val miniStars = Path()
    val hubStar = Path()
    val needleLight = Path()
    val needleDark = Path()
    val needleOutline = Path()
    val topMarker = Path()

    /**
     * Recomputes the geometry for a view of the given size and padding.
     *
     * @return false, leaving the shapes untouched, when the view has no room to draw.
     */
    fun rebuild(width: Int, height: Int, paddingLeft: Int, paddingTop: Int, paddingRight: Int, paddingBottom: Int): Boolean {
        val availableWidth = width - paddingLeft - paddingRight
        val availableHeight = height - paddingTop - paddingBottom
        val half = min(availableWidth, availableHeight) / 2f
        centerX = paddingLeft + availableWidth / 2f
        centerY = paddingTop + availableHeight / 2f
        radius = if (half > 0f) half * CONTENT_FILL else 0f
        if (radius <= 0f) return false

        buildTicks()
        buildRosette()
        buildNeedle()
        buildTopMarker()
        return true
    }

    /** X coordinate of the point [distance] pixels from the center, [degrees] clockwise from the top. */
    fun polarX(distance: Float, degrees: Float): Float =
        centerX + distance * sin(Math.toRadians(degrees.toDouble())).toFloat()

    /** Y coordinate of the point [distance] pixels from the center, [degrees] clockwise from the top. */
    fun polarY(distance: Float, degrees: Float): Float =
        centerY - distance * cos(Math.toRadians(degrees.toDouble())).toFloat()

    /** Tick marks: every 5 degrees, in four visual weights. */
    private fun buildTicks() {
        cardinalTicks = buildTicks(TICK_CARDINAL_LENGTH) { it % 90 == 0 }
        majorTicks = buildTicks(TICK_MAJOR_LENGTH) { it % 30 == 0 && it % 90 != 0 }
        midTicks = buildTicks(TICK_MID_LENGTH) { it % 10 == 0 && it % 30 != 0 }
        minorTicks = buildTicks(TICK_MINOR_LENGTH) { it % 10 != 0 }
    }

    /** Builds one `x1, y1, x2, y2` line segment per 5-degree step accepted by [include]. */
    private fun buildTicks(lengthFraction: Float, include: (Int) -> Boolean): FloatArray {
        val points = ArrayList<Float>()
        val outer = radius * FACE_RADIUS
        val inner = radius * (FACE_RADIUS - lengthFraction)
        for (degrees in 0 until 360 step 5) {
            if (!include(degrees)) continue
            val angle = degrees.toFloat()
            points.add(polarX(outer, angle))
            points.add(polarY(outer, angle))
            points.add(polarX(inner, angle))
            points.add(polarY(inner, angle))
        }
        return points.toFloatArray()
    }

    /** Two overlapping squares form the eight-pointed khatam star, with a 16-pointed star inside. */
    private fun buildRosette() {
        khatamSquareA.rewind()
        khatamSquareA.addRegularPolygon(centerX, centerY, radius * KHATAM_RADIUS, 4, 45f)
        khatamSquareB.rewind()
        khatamSquareB.addRegularPolygon(centerX, centerY, radius * KHATAM_RADIUS, 4, 90f)
        star16.rewind()
        star16.addStar(centerX, centerY, radius * STAR16_OUTER, radius * STAR16_INNER, 16)

        // Small khatam ornaments between the cardinal letters.
        miniStars.rewind()
        for (angle in intArrayOf(45, 135, 225, 315)) {
            val x = polarX(radius * LABEL_RING_RADIUS, angle.toFloat())
            val y = polarY(radius * LABEL_RING_RADIUS, angle.toFloat())
            miniStars.addRegularPolygon(x, y, radius * MINI_STAR_RADIUS, 4, 45f)
            miniStars.addRegularPolygon(x, y, radius * MINI_STAR_RADIUS, 4, 0f)
        }
    }

    /** The needle (two shaded halves and their outline) and the star on the hub. */
    private fun buildNeedle() {
        val tipY = centerY - radius * NEEDLE_TIP
        val tailY = centerY + radius * NEEDLE_TAIL
        val shoulder = radius * NEEDLE_SHOULDER
        needleLight.rewind()
        needleLight.moveTo(centerX, tipY)
        needleLight.lineTo(centerX - shoulder, centerY)
        needleLight.lineTo(centerX, tailY)
        needleLight.close()
        needleDark.rewind()
        needleDark.moveTo(centerX, tipY)
        needleDark.lineTo(centerX + shoulder, centerY)
        needleDark.lineTo(centerX, tailY)
        needleDark.close()
        needleOutline.rewind()
        needleOutline.moveTo(centerX, tipY)
        needleOutline.lineTo(centerX - shoulder, centerY)
        needleOutline.lineTo(centerX, tailY)
        needleOutline.lineTo(centerX + shoulder, centerY)
        needleOutline.close()

        hubStar.rewind()
        hubStar.addStar(centerX, centerY, radius * HUB_STAR_OUTER, radius * HUB_STAR_INNER, 8)
    }

    /** Fixed pointer above the bezel marking "up" (north, or the user's heading). */
    private fun buildTopMarker() {
        val markerHeight = radius * MARKER_HEIGHT
        val markerHalfWidth = radius * MARKER_HALF_WIDTH
        topMarker.rewind()
        topMarker.moveTo(centerX, centerY - radius)
        topMarker.lineTo(centerX - markerHalfWidth, centerY - radius - markerHeight)
        topMarker.lineTo(centerX + markerHalfWidth, centerY - radius - markerHeight)
        topMarker.close()
    }
}
