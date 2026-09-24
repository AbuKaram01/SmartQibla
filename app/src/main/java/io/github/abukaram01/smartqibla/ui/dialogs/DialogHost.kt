// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.dialogs

import android.app.Activity
import android.app.Dialog

/**
 * Keeps track of the one dialog or bottom sheet an activity has on screen, so
 * it can be replaced cleanly and never leaks a window when the activity goes
 * away.
 */
class DialogHost(private val activity: Activity) {

    private var active: Dialog? = null

    /** Whether a dialog is currently on screen. */
    val isShowing: Boolean get() = active?.isShowing == true

    /**
     * Shows [dialog] in place of whatever is currently showing, unless the
     * activity is already going away (showing a dialog then would throw a
     * window-leak error).
     */
    fun show(dialog: Dialog) {
        if (activity.isFinishing || activity.isDestroyed) return
        active?.takeIf { it.isShowing }?.dismiss()
        active = dialog
        dialog.setOnDismissListener { if (active === dialog) active = null }
        dialog.show()
    }

    /** Dismisses the current dialog, if any. Call from `onDestroy`. */
    fun dismiss() {
        active?.dismiss()
        active = null
    }
}
