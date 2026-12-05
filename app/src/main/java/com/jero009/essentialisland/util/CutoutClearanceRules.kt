/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

import com.jero009.essentialisland.model.CutoutArea

/**
 * Camera-cutout clearance, minimal geometry-first rules (v1.27.0 reset of the v1.26.x chain):
 *
 * 1. The EXPANDED card's content region starts below the hole's bottom edge (portrait only) —
 *    shipped v1.26.0, never regressed.
 * 2. The COLLAPSED pill's slot content is MOVED within the existing (v1.25.0) pill so it never
 *    sits under the hole. The pill's own width is NEVER driven by cutout math: no width floors,
 *    no screen-share caps, no glyph yields, no slot-width reporting — the pill tracks its content
 *    exactly as in v1.25.0, and clearance is achieved purely by shifting content inside it.
 *
 * Pure screen-space dp math so the rules test without Robolectric.
 */
object CutoutClearanceRules {

    /** Extra head-room the expanded card's top edge keeps above the hole's bottom edge (dp). */
    const val EXPANDED_CLEARANCE_DP = 8f

    /** Gap content keeps from the hole's edge when it is moved aside (dp). */
    const val CONTENT_GAP_DP = 6f

    /**
     * The expanded card's top offset so its content starts below the hole's bottom edge.
     * [holeBottomWindowDp] is the hole's bottom edge in overlay-window coordinates (dp from the
     * window's top); [baseTopDp] the offset the island would use otherwise. Portrait only: the
     * landscape card is centred and never crosses the side-mounted hole.
     */
    fun expandedTopBelowCutout(baseTopDp: Float, holeBottomWindowDp: Float): Float =
        maxOf(baseTopDp, holeBottomWindowDp + EXPANDED_CLEARANCE_DP)
}

/**
 * The camera hole's rectangle in the collapsed pill's own coordinates (dp, origin at the pill's
 * top-left corner). Pure mapping only — it carries no width floors and no placement policy.
 *
 * Portrait only by construction ([CameraCutoutDetector.areaFor] returns null in landscape and notch
 * mode), and only handed to the primary pill — the landscape side cutouts compose their content in
 * their own geometry and pass null.
 */
data class PillCutoutClearance(
    /** The pill's current width (dp). */
    val pillWidthDp: Float,
    /** Pill-local left edge of the hole. */
    val holeLeftDp: Float,
    /** Pill-local right edge of the hole. */
    val holeRightDp: Float,
    /** True when the hole vertically overlaps the pill band at all; false = the slots need no clamp. */
    val crossesBand: Boolean
) {
    companion object {
        /**
         * Maps the detected area into the pill's own coordinates. [pillCentreXDp] and [pillTopDp]
         * are the pill's centre X (offset from screen centre, i.e. settings.xOffset) and top (dp
         * from screen top, i.e. settings.yOffset); [area] carries the hole the same way
         * ([CutoutArea.centreXDp] is the hole's centre offset from the screen centre).
         */
        fun of(area: CutoutArea?, pillWidthDp: Float, pillHeightDp: Float, pillCentreXDp: Float, pillTopDp: Float): PillCutoutClearance? {
            if (area == null || pillWidthDp <= 0f || pillHeightDp <= 0f || area.widthDp <= 0f || area.heightDp <= 0f) return null
            val left = (pillWidthDp / 2f + (area.centreXDp - pillCentreXDp) - area.widthDp / 2f)
            val right = left + area.widthDp
            val top = area.topDp - pillTopDp
            val bottom = top + area.heightDp
            val crosses = top < pillHeightDp && bottom > 0f
            return PillCutoutClearance(
                pillWidthDp = pillWidthDp,
                holeLeftDp = left,
                holeRightDp = right,
                crossesBand = crosses && left < pillWidthDp && right > 0f
            )
        }
    }

    /** True when a content rect (pill-local left/width) intersects the hole. */
    fun intersectsHole(contentLeftDp: Float, contentWidthDp: Float): Boolean {
        if (!crossesBand || contentWidthDp <= 0f) return false
        val overlap = minOf(contentLeftDp + contentWidthDp, holeRightDp) - maxOf(contentLeftDp, holeLeftDp)
        return overlap > 0f
    }

    /**
     * The pill-local left edge for one slot's content of width [contentWidthDp] whose unclamped
     * default left edge is [defaultLeftDp]. Geometry-first, minimal movement: if the default
     * position is hole-clear it stays; otherwise the content moves by the SHORTEST shift to a
     * fully hole-free position (just left of the hole or just right of it), clamped inside the
     * pill's [minLeftDp, maxLeftDp] bounds. If no fully clear position fits inside the bounds, the
     * slot keeps its natural v1.25.0 position — the pill is never widened by cutout math and a
     * forced edge jump would only collide with the other slot's content.
     */
    fun clampedContentLeftDp(contentWidthDp: Float, defaultLeftDp: Float, minLeftDp: Float, maxLeftDp: Float): Float {
        if (!crossesBand || contentWidthDp <= 0f) return defaultLeftDp
        val lo = minLeftDp.coerceAtMost(maxLeftDp)
        val hi = maxLeftDp.coerceAtLeast(minLeftDp)
        val clampedDefault = defaultLeftDp.coerceIn(lo, hi)
        if (!intersectsHole(clampedDefault, contentWidthDp)) return clampedDefault
        val leftOfHole = holeLeftDp - CutoutClearanceRules.CONTENT_GAP_DP - contentWidthDp
        val rightOfHole = holeRightDp + CutoutClearanceRules.CONTENT_GAP_DP
        val leftFits = leftOfHole >= lo
        val rightFits = rightOfHole + contentWidthDp <= hi
        return when {
            leftFits && rightFits ->
                // Both sides fit: take the shorter shift from the default position.
                if (kotlin.math.abs(leftOfHole - clampedDefault) <= kotlin.math.abs(rightOfHole - clampedDefault)) leftOfHole else rightOfHole
            leftFits -> leftOfHole
            rightFits -> rightOfHole
            else ->
                // The geometry is impossible without widening the pill (the pill tracks its content
                // and is NEVER widened by cutout math): keep the slot's natural v1.25.0 position.
                // Jumping to an edge would collide with the other slot's content.
                clampedDefault
        }
    }
}
