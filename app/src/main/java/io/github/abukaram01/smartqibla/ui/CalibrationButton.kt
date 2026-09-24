// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui

import android.content.res.ColorStateList
import androidx.core.content.ContextCompat
import io.github.abukaram01.smartqibla.R
import com.google.android.material.button.MaterialButton

/**
 * The one button with two roles: it starts a calibration and, while one is
 * running, stops it.
 *
 * [render] is the only place that knows how each role looks, so no code path
 * can forget to restore the button's normal appearance.
 */
internal class CalibrationButton(private val button: MaterialButton) {

    /** The button's own colors, captured so "Stop" mode can be undone exactly. */
    private val normalTint: ColorStateList? = button.backgroundTintList
    private val normalTextColors: ColorStateList? = button.textColors

    /**
     * Red "Stop" button (stop-square icon, no gold edge) while a calibration
     * runs; the emerald button with the gold edge and khatam star otherwise.
     */
    fun render(calibrating: Boolean) {
        if (calibrating) {
            button.setText(R.string.btn_stop_calibration)
            button.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(button.context, R.color.button_stop))
            button.setTextColor(ContextCompat.getColor(button.context, R.color.white))
            button.setIconResource(R.drawable.ic_stop)
            button.setIconTintResource(R.color.white)
            // Same red as the fill, so the gold edge disappears instead of outlining the red.
            button.setStrokeColorResource(R.color.button_stop)
        } else {
            button.setText(R.string.btn_walk_calibration)
            button.backgroundTintList = normalTint
            button.setTextColor(normalTextColors)
            button.setIconResource(R.drawable.ic_khatam)
            button.setIconTintResource(R.color.compass_gold_light)
            button.setStrokeColorResource(R.color.compass_gold)
        }
    }

    fun setEnabled(enabled: Boolean) {
        button.isEnabled = enabled
    }

    fun setOnClickListener(onClick: () -> Unit) {
        button.setOnClickListener { onClick() }
    }
}
