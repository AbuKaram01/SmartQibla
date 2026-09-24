// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.compass

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import io.github.abukaram01.smartqibla.domain.AngleMath

/**
 * Draws the Qibla compass in a classic Islamic style: a polished gold bezel
 * around an emerald dial, an eight-pointed khatam rosette, a gold needle, and
 * a small Kaaba badge riding on the dial at the Qibla bearing.
 *
 * The renderer knows nothing about animation or Android views: it is told the
 * size of the view with [layout] and then draws whatever needle position it
 * is handed with [draw]. All geometry lives in [CompassGeometry], all colors
 * in [CompassPalette] and all proportions in `CompassMetrics.kt`.
 *
 * Every shader, path and tick array is built when the size changes, and the
 * paints are reused, so [draw] itself allocates nothing.
 */
internal class CompassRenderer(context: Context) {

    /** The captions drawn on the dial; assign new ones and call [layout] again after a language change. */
    var labels: CompassLabels = CompassLabels.load(context)

    private val palette = CompassPalette(context)
    private val geometry = CompassGeometry()

    // ---- Paints ----
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bezelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val youPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var labelBaselineShift = 0f
    private var youBaselineShift = 0f
    private val tmpRect = RectF()

    /** Whether the last [layout] left room to draw anything. */
    val hasRoomToDraw: Boolean get() = geometry.radius > 0f

    /** Rebuilds everything that depends on the view's size, padding or captions. */
    fun layout(width: Int, height: Int, paddingLeft: Int, paddingTop: Int, paddingRight: Int, paddingBottom: Int) {
        if (!geometry.rebuild(width, height, paddingLeft, paddingTop, paddingRight, paddingBottom)) return
        configureShaders()
        configureText()
    }

    /**
     * Draws the whole compass.
     *
     * @param needleBearing where the needle points, in degrees clockwise from the top of the dial.
     * @param hasBearing false while no direction is known; then no needle or badge is drawn,
     * so an unknown direction is never shown as a misleading "north".
     * @param relativeToUser true when the top of the dial is the user's heading, false when it is true north.
     */
    fun draw(canvas: Canvas, needleBearing: Float, hasBearing: Boolean, relativeToUser: Boolean) {
        val r = geometry.radius
        if (r <= 0f) return
        val aligned = relativeToUser && hasBearing &&
                AngleMath.angularDifference(needleBearing.toDouble(), 0.0) <= ALIGNMENT_TOLERANCE_DEG

        drawBezelAndFace(canvas, r)
        drawTicks(canvas, r)
        drawOrnaments(canvas, r)
        drawLabels(canvas, r, relativeToUser)
        if (hasBearing) {
            drawNeedle(canvas, r, needleBearing)
            drawKaabaBadge(canvas, r, needleBearing, aligned)
        }
        drawHub(canvas, r)
        drawTopMarker(canvas, r, aligned)
    }

    // ---------------------------------------------------------------------
    // Setup (runs on size change, never per frame)
    // ---------------------------------------------------------------------

    private fun configureShaders() {
        val r = geometry.radius
        val cx = geometry.centerX
        val cy = geometry.centerY

        bezelPaint.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            intArrayOf(palette.goldLight, palette.gold, palette.goldDark, palette.gold, palette.goldLight),
            floatArrayOf(0f, 0.35f, 0.55f, 0.8f, 1f),
            Shader.TileMode.CLAMP
        )
        facePaint.shader = RadialGradient(
            cx, cy, r * FACE_RADIUS,
            intArrayOf(palette.emeraldLight, palette.emerald, palette.emeraldDeep),
            floatArrayOf(0f, 0.75f, 1f),
            Shader.TileMode.CLAMP
        )
        val hubR = r * HUB_RADIUS
        hubPaint.shader = LinearGradient(
            cx - hubR, cy - hubR, cx + hubR, cy + hubR,
            palette.goldLight, palette.goldDark, Shader.TileMode.CLAMP
        )
    }

    /** Text metrics, used to center letters vertically on their anchor point. */
    private fun configureText() {
        val r = geometry.radius
        textPaint.textSize = r * LABEL_SIZE
        val metrics = textPaint.fontMetrics
        labelBaselineShift = -(metrics.ascent + metrics.descent) / 2f

        // The "You" caption is a full word in most languages, so shrink it to
        // fit the space between the ticks if a translation is long.
        youPaint.set(textPaint)
        youPaint.textSize = r * YOU_LABEL_SIZE
        val youWidth = youPaint.measureText(labels.you)
        val youMaxWidth = r * YOU_LABEL_MAX_WIDTH
        if (youWidth > youMaxWidth && youWidth > 0f) {
            youPaint.textSize = youPaint.textSize * (youMaxWidth / youWidth)
        }
        val youMetrics = youPaint.fontMetrics
        youBaselineShift = -(youMetrics.ascent + youMetrics.descent) / 2f
    }

    // ---------------------------------------------------------------------
    // Drawing, back to front
    // ---------------------------------------------------------------------

    private fun drawBezelAndFace(canvas: Canvas, r: Float) {
        val cx = geometry.centerX
        val cy = geometry.centerY
        bezelPaint.strokeWidth = r * BEZEL_WIDTH
        canvas.drawCircle(cx, cy, r * BEZEL_CENTER, bezelPaint)

        // Thin dark-gold edges give the bezel a machined look.
        strokePaint.color = palette.goldDark
        strokePaint.strokeWidth = r * EDGE_WIDTH
        canvas.drawCircle(cx, cy, r, strokePaint)
        canvas.drawCircle(cx, cy, r * BAND_RADIUS, strokePaint)

        fillPaint.color = palette.emeraldDeep
        canvas.drawCircle(cx, cy, r * BAND_RADIUS, fillPaint)
        canvas.drawCircle(cx, cy, r * FACE_RADIUS, facePaint)
    }

    private fun drawTicks(canvas: Canvas, r: Float) {
        tickPaint.color = palette.ivoryA50
        tickPaint.strokeWidth = r * TICK_MINOR_WIDTH
        canvas.drawLines(geometry.minorTicks, tickPaint)

        tickPaint.color = palette.ivoryA80
        tickPaint.strokeWidth = r * TICK_MID_WIDTH
        canvas.drawLines(geometry.midTicks, tickPaint)

        tickPaint.color = palette.gold
        tickPaint.strokeWidth = r * TICK_MAJOR_WIDTH
        canvas.drawLines(geometry.majorTicks, tickPaint)

        tickPaint.color = palette.goldLight
        tickPaint.strokeWidth = r * TICK_CARDINAL_WIDTH
        canvas.drawLines(geometry.cardinalTicks, tickPaint)
    }

    /** The decorative rings, khatam star and corner ornaments of the dial face. */
    private fun drawOrnaments(canvas: Canvas, r: Float) {
        val cx = geometry.centerX
        val cy = geometry.centerY
        strokePaint.color = palette.goldA65
        strokePaint.strokeWidth = r * OUTER_RING_WIDTH
        canvas.drawCircle(cx, cy, r * OUTER_RING_RADIUS, strokePaint)
        strokePaint.color = palette.goldA30
        strokePaint.strokeWidth = r * THIN_STROKE_WIDTH
        canvas.drawCircle(cx, cy, r * OUTER_RING_2_RADIUS, strokePaint)

        // Eight-pointed khatam: two squares, one rotated 45 degrees.
        drawKhatamSquare(canvas, r, geometry.khatamSquareA)
        drawKhatamSquare(canvas, r, geometry.khatamSquareB)

        strokePaint.color = palette.goldA40
        strokePaint.strokeWidth = r * THIN_STROKE_WIDTH
        canvas.drawCircle(cx, cy, r * INNER_RING_RADIUS, strokePaint)

        fillPaint.color = palette.goldA14
        canvas.drawPath(geometry.star16, fillPaint)
        strokePaint.color = palette.goldA55
        strokePaint.strokeWidth = r * THIN_STROKE_WIDTH
        canvas.drawPath(geometry.star16, strokePaint)

        fillPaint.color = palette.gold
        canvas.drawPath(geometry.miniStars, fillPaint)
    }

    private fun drawKhatamSquare(canvas: Canvas, r: Float, square: Path) {
        fillPaint.color = palette.emeraldLightA18
        canvas.drawPath(square, fillPaint)
        strokePaint.color = palette.goldA60
        strokePaint.strokeWidth = r * KHATAM_STROKE_WIDTH
        canvas.drawPath(square, strokePaint)
    }

    private fun drawLabels(canvas: Canvas, r: Float, relativeToUser: Boolean) {
        val labelRadius = r * LABEL_RING_RADIUS
        if (relativeToUser) {
            // No compass sensor means the dial cannot know where north is
            // once the user's own heading is the reference, so show "You".
            youPaint.color = palette.goldLight
            canvas.drawText(labels.you, geometry.centerX, geometry.polarY(labelRadius, 0f) + youBaselineShift, youPaint)
        } else {
            drawCardinal(canvas, labels.north, labelRadius, 0f, palette.goldLight)
            drawCardinal(canvas, labels.east, labelRadius, 90f, palette.ivory)
            drawCardinal(canvas, labels.south, labelRadius, 180f, palette.ivory)
            drawCardinal(canvas, labels.west, labelRadius, 270f, palette.ivory)
        }
    }

    private fun drawCardinal(canvas: Canvas, label: String, labelRadius: Float, degrees: Float, color: Int) {
        textPaint.color = color
        canvas.drawText(
            label,
            geometry.polarX(labelRadius, degrees),
            geometry.polarY(labelRadius, degrees) + labelBaselineShift,
            textPaint
        )
    }

    private fun drawNeedle(canvas: Canvas, r: Float, bearing: Float) {
        canvas.save()
        canvas.rotate(bearing, geometry.centerX, geometry.centerY)

        fillPaint.color = palette.goldLight
        canvas.drawPath(geometry.needleLight, fillPaint)
        fillPaint.color = palette.goldDark
        canvas.drawPath(geometry.needleDark, fillPaint)

        strokePaint.color = palette.emeraldDeepA60
        strokePaint.strokeWidth = r * THIN_STROKE_WIDTH
        canvas.drawPath(geometry.needleOutline, strokePaint)

        canvas.restore()
    }

    /**
     * Draws the small Kaaba badge on the dial at the Qibla bearing. The badge
     * is deliberately drawn upright instead of rotating with the needle so
     * the icon always stays readable.
     */
    private fun drawKaabaBadge(canvas: Canvas, r: Float, bearing: Float, aligned: Boolean) {
        val bx = geometry.polarX(r * BADGE_RING_RADIUS, bearing)
        val by = geometry.polarY(r * BADGE_RING_RADIUS, bearing)
        val badgeRadius = r * BADGE_RADIUS

        if (aligned) {
            fillPaint.color = palette.goldLightA28
            canvas.drawCircle(bx, by, badgeRadius * BADGE_HALO_SCALE, fillPaint)
        }

        fillPaint.color = palette.emeraldDeep
        canvas.drawCircle(bx, by, badgeRadius, fillPaint)
        strokePaint.color = if (aligned) palette.goldLight else palette.gold
        strokePaint.strokeWidth = r * BADGE_STROKE_WIDTH
        canvas.drawCircle(bx, by, badgeRadius, strokePaint)

        drawKaaba(canvas, bx, by, badgeRadius)
    }

    /** The Kaaba itself: black cube, gold kiswa band, gold door. */
    private fun drawKaaba(canvas: Canvas, bx: Float, by: Float, badgeRadius: Float) {
        val width = badgeRadius * KAABA_WIDTH
        val height = badgeRadius * KAABA_HEIGHT
        val left = bx - width / 2f
        val top = by - height / 2f

        tmpRect.set(left, top, left + width, top + height)
        fillPaint.color = palette.kaabaBlack
        canvas.drawRoundRect(tmpRect, width * KAABA_CORNER, width * KAABA_CORNER, fillPaint)

        tmpRect.set(left, top + height * KAABA_BAND_TOP, left + width, top + height * KAABA_BAND_BOTTOM)
        fillPaint.color = palette.gold
        canvas.drawRect(tmpRect, fillPaint)

        tmpRect.set(
            bx - width * KAABA_DOOR_HALF_WIDTH, by + height * KAABA_DOOR_TOP,
            bx + width * KAABA_DOOR_HALF_WIDTH, by + height * KAABA_DOOR_BOTTOM
        )
        canvas.drawRoundRect(tmpRect, width * KAABA_DOOR_CORNER, width * KAABA_DOOR_CORNER, fillPaint)
    }

    private fun drawHub(canvas: Canvas, r: Float) {
        val cx = geometry.centerX
        val cy = geometry.centerY
        canvas.drawCircle(cx, cy, r * HUB_RADIUS, hubPaint)
        strokePaint.color = palette.goldDark
        strokePaint.strokeWidth = r * HUB_STROKE_WIDTH
        canvas.drawCircle(cx, cy, r * HUB_RADIUS, strokePaint)

        fillPaint.color = palette.emeraldDeep
        canvas.drawPath(geometry.hubStar, fillPaint)
        fillPaint.color = palette.goldLight
        canvas.drawCircle(cx, cy, r * HUB_DOT_RADIUS, fillPaint)
    }

    private fun drawTopMarker(canvas: Canvas, r: Float, aligned: Boolean) {
        if (aligned) {
            // A bright halo around the whole bezel confirms "you are facing the Qibla".
            strokePaint.color = palette.goldLightA90
            strokePaint.strokeWidth = r * ALIGNED_HALO_WIDTH
            canvas.drawCircle(geometry.centerX, geometry.centerY, r * ALIGNED_HALO_RADIUS, strokePaint)
        }
        fillPaint.color = if (aligned) palette.goldLight else palette.gold
        canvas.drawPath(geometry.topMarker, fillPaint)
        strokePaint.color = palette.goldDark
        strokePaint.strokeWidth = r * MARKER_STROKE_WIDTH
        canvas.drawPath(geometry.topMarker, strokePaint)
    }
}
