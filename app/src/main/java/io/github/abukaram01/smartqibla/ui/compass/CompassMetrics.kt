// SPDX-FileCopyrightText: 2026 AbuKaram01 <abukaram01@proton.me>
// SPDX-License-Identifier: MIT

package io.github.abukaram01.smartqibla.ui.compass

// All geometry of the compass dial, as fractions of the dial radius unless noted
// otherwise. Keeping every proportion here means the drawing code contains no
// unexplained numbers, and the whole look of the dial can be tuned in one place.

/** Dial radius as a fraction of half the view size; the rest holds the top marker. */
internal const val CONTENT_FILL = 0.93f

/** How close to straight-up (in degrees) the needle must be to count as "aligned". */
internal const val ALIGNMENT_TOLERANCE_DEG = 3f

// ---- Bezel and face ----
internal const val BEZEL_CENTER = 0.965f
internal const val BEZEL_WIDTH = 0.07f
internal const val EDGE_WIDTH = 0.008f
internal const val BAND_RADIUS = 0.93f
internal const val FACE_RADIUS = 0.90f

// ---- Tick marks: length and stroke width per visual weight ----
internal const val TICK_CARDINAL_LENGTH = 0.09f
internal const val TICK_MAJOR_LENGTH = 0.06f
internal const val TICK_MID_LENGTH = 0.035f
internal const val TICK_MINOR_LENGTH = 0.022f
internal const val TICK_CARDINAL_WIDTH = 0.016f
internal const val TICK_MAJOR_WIDTH = 0.012f
internal const val TICK_MID_WIDTH = 0.008f
internal const val TICK_MINOR_WIDTH = 0.006f

// ---- Ornaments on the dial face ----
internal const val OUTER_RING_RADIUS = 0.64f
internal const val OUTER_RING_WIDTH = 0.008f
internal const val OUTER_RING_2_RADIUS = 0.60f
internal const val KHATAM_RADIUS = 0.545f
internal const val KHATAM_STROKE_WIDTH = 0.007f
internal const val INNER_RING_RADIUS = 0.385f
internal const val STAR16_OUTER = 0.34f
internal const val STAR16_INNER = 0.235f

/** Stroke width shared by the thin decorative lines (second ring, inner ring, star outline, needle outline). */
internal const val THIN_STROKE_WIDTH = 0.005f

// ---- Labels ----
internal const val LABEL_RING_RADIUS = 0.745f
internal const val LABEL_SIZE = 0.105f
internal const val YOU_LABEL_SIZE = 0.095f
internal const val YOU_LABEL_MAX_WIDTH = 0.42f
internal const val MINI_STAR_RADIUS = 0.045f

// ---- Needle ----
internal const val NEEDLE_TIP = 0.66f
internal const val NEEDLE_TAIL = 0.24f
internal const val NEEDLE_SHOULDER = 0.062f

// ---- Hub ----
internal const val HUB_RADIUS = 0.075f
internal const val HUB_STROKE_WIDTH = 0.006f
internal const val HUB_STAR_OUTER = 0.048f
internal const val HUB_STAR_INNER = 0.022f
internal const val HUB_DOT_RADIUS = 0.012f

// ---- Fixed pointer above the bezel ----
internal const val MARKER_HEIGHT = 0.075f
internal const val MARKER_HALF_WIDTH = 0.06f
internal const val MARKER_STROKE_WIDTH = 0.006f
internal const val ALIGNED_HALO_RADIUS = 1.012f
internal const val ALIGNED_HALO_WIDTH = 0.012f

// ---- Kaaba badge riding on the dial at the Qibla bearing ----
internal const val BADGE_RING_RADIUS = 0.765f
internal const val BADGE_RADIUS = 0.108f
internal const val BADGE_STROKE_WIDTH = 0.014f

/** The glow behind the badge when aligned, as a multiple of the badge radius. */
internal const val BADGE_HALO_SCALE = 1.28f

// The Kaaba drawn inside the badge. Sizes are fractions of the badge radius (cube)
// or of the cube's own width and height (corner, band and door).
internal const val KAABA_WIDTH = 1.05f
internal const val KAABA_HEIGHT = 1.08f
internal const val KAABA_CORNER = 0.10f
internal const val KAABA_BAND_TOP = 0.22f
internal const val KAABA_BAND_BOTTOM = 0.39f
internal const val KAABA_DOOR_HALF_WIDTH = 0.10f
internal const val KAABA_DOOR_TOP = 0.02f
internal const val KAABA_DOOR_BOTTOM = 0.32f
internal const val KAABA_DOOR_CORNER = 0.04f
