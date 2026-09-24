// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes

/**
 * Starts [intent], tolerating devices that have no app able to handle it.
 *
 * @return true if an activity was started, false if nothing could handle the intent.
 */
internal fun Context.tryStartActivity(intent: Intent): Boolean =
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

/** Builds an intent that opens [url] in the user's browser. */
internal fun viewUrlIntent(url: String): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))

/** Builds an intent that opens the user's mail app with a new message to [address]. */
internal fun composeEmailIntent(address: String, subject: String): Intent =
    Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", address, null))
        .putExtra(Intent.EXTRA_SUBJECT, subject)

/**
 * Puts [text] on the clipboard and says so. Android 13 and newer confirm a
 * copy by themselves, so the toast is only shown on older versions.
 */
internal fun Context.copyToClipboard(label: String, text: String, @StringRes confirmation: Int) {
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(this, confirmation, Toast.LENGTH_SHORT).show()
    }
}
