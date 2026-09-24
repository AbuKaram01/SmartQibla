// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.compass

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import io.github.abukaram01.smartqibla.domain.AngleMath
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The Qibla compass as an Android view: it keeps the needle position,
 * animates it, measures itself, and hands the drawing to [CompassRenderer].
 *
 * The dial itself never rotates - only the needle does - because the app has
 * no compass sensor. The view supports two reference frames, selected by the
 * `relativeToUser` flag of [setBearing]:
 *
 * * **Absolute** (`false`): the top of the dial is true north and the four
 *   cardinal letters are shown. Used before calibration, when the Qibla
 *   bearing is known but the user's facing direction is not.
 * * **Relative** (`true`): the top of the dial is the direction the user was
 *   walking during calibration, labelled with the localized "You" caption.
 *   The needle then says how far to turn from that direction. When it points
 *   straight up, the user is facing the Qibla and the dial glows.
 *
 * Until the first [setBearing] call no needle is drawn at all, so an
 * unknown direction is never displayed as a misleading "north".
 */
class CompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private companion object {
        /** Largest edge length the view grows to when its parent allows it. */
        const val MAX_SIZE_DP = 280f

        const val ANIMATION_DURATION_MS = 450L

        /** Needle position shown in the Android Studio layout preview. */
        const val PREVIEW_BEARING = 136f
    }

    private val renderer = CompassRenderer(context)

    private var hasBearing = false
    private var relativeToUser = false
    private var targetBearing = 0f
    private var displayedBearing = 0f
    private var animator: ValueAnimator? = null

    init {
        if (isInEditMode) {
            // Give the layout preview something to show.
            hasBearing = true
            targetBearing = PREVIEW_BEARING
            displayedBearing = PREVIEW_BEARING
        }
    }

    /**
     * Points the needle at the Qibla.
     *
     * @param bearingDegrees the Qibla direction in degrees clockwise from the
     * top of the dial. Any finite value is accepted and wrapped into
     * `[0, 360)`; NaN and infinity are ignored.
     * @param relativeToUser `false` when the top of the dial is true north
     * (cardinal letters shown), `true` when it is the user's own heading.
     */
    fun setBearing(bearingDegrees: Float, relativeToUser: Boolean) {
        val target = AngleMath.normalizeDegrees(bearingDegrees)
        if (target.isNaN()) return

        // Animate only when there is a previous needle position to move from,
        // the view is on screen, and the user has not disabled animations.
        val animate = hasBearing && isLaidOut && !isInEditMode && ValueAnimator.areAnimatorsEnabled()

        this.relativeToUser = relativeToUser
        hasBearing = true
        targetBearing = target

        if (animate) {
            animateTo(target)
        } else {
            cancelAnimation()
            displayedBearing = target
            invalidate()
        }
    }

    /** Hides the needle, e.g. while no location is known yet. */
    fun clearBearing() {
        hasBearing = false
        cancelAnimation()
        invalidate()
    }

    // ---------------------------------------------------------------------
    // View lifecycle
    // ---------------------------------------------------------------------

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        renderer.labels = CompassLabels.load(context)
        if (renderer.hasRoomToDraw) relayout()
    }

    override fun onDetachedFromWindow() {
        // Leave no animator running against a detached view, and make sure the
        // needle is drawn at its final position if the view is re-attached.
        cancelAnimation()
        displayedBearing = targetBearing
        super.onDetachedFromWindow()
    }

    /**
     * Keeps the view square: it fills the width offered by its parent up to
     * [MAX_SIZE_DP], and never exceeds a finite height limit.
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxPx = (MAX_SIZE_DP * resources.displayMetrics.density).roundToInt()
        val size = min(
            resolveDimension(widthMeasureSpec, maxPx),
            resolveDimension(heightMeasureSpec, maxPx)
        )
        setMeasuredDimension(size, size)
    }

    private fun resolveDimension(spec: Int, maxPx: Int): Int {
        val specSize = MeasureSpec.getSize(spec)
        return when (MeasureSpec.getMode(spec)) {
            MeasureSpec.EXACTLY -> specSize
            MeasureSpec.AT_MOST -> min(specSize, maxPx)
            else -> maxPx
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        relayout()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        renderer.draw(canvas, displayedBearing, hasBearing, relativeToUser)
    }

    private fun relayout() {
        renderer.layout(width, height, paddingLeft, paddingTop, paddingRight, paddingBottom)
    }

    // ---------------------------------------------------------------------
    // Animation
    // ---------------------------------------------------------------------

    /** Swings the needle to [target] along the shortest arc (359° -> 1° turns 2°, not 358°). */
    private fun animateTo(target: Float) {
        cancelAnimation()
        val startBearing = displayedBearing
        val delta = AngleMath.signedDelta(startBearing, target)
        if (abs(delta) < 0.01f) {
            displayedBearing = target
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ANIMATION_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                displayedBearing = if (animation.animatedFraction >= 1f) {
                    target // land exactly on the target, free of float drift
                } else {
                    AngleMath.normalizeDegrees(startBearing + delta * (animation.animatedValue as Float))
                }
                invalidate()
            }
            start()
        }
    }

    private fun cancelAnimation() {
        animator?.cancel()
        animator = null
    }
}
