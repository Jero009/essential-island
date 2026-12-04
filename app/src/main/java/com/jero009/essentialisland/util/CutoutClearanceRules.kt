/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

import com.jero009.essentialisland.model.CutoutArea

/**
 * Camera-cutout clearance rules: the collapsed pill's inline content and the expanded card's
 * content must never intersect the detected camera hole (the hole is a physical punch-through, so
 * anything drawn over it is half-swallowed by the hardware). Pure screen-space dp math so the
 * rules test without Robolectric (test conventions: extractable decision classes).
 */
object CutoutClearanceRules {

    /** Gap content keeps from the hole's edge, on the flanking side (dp). */
    const val CONTENT_GAP_DP = 6f

    /** Extra head-room the expanded card's top edge keeps above the hole's bottom edge (dp). */
    const val EXPANDED_CLEARANCE_DP = 8f

    /**
     * Each side segment of the pill (from its edge to the hole) must be at least this wide when a
     * card is on it, so both content slots fit beside the hole without crowding (dp). The slot
     * clamp below is the hard guarantee; this floor keeps the usual pill from ever needing it.
     */
    const val MIN_SIDE_SEGMENT_DP = 60f

    /**
     * The expanded card's top offset so its content starts below the hole's bottom edge.
     * [holeBottomWindowDp] is the hole's bottom edge in overlay-window coordinates (dp from the
     * window's top); [baseTopDp] the offset the island would use otherwise. Portrait only: the
     * landscape card is centred and never crosses the side-mounted hole.
     */
    fun expandedTopBelowCutout(baseTopDp: Float, holeBottomWindowDp: Float): Float =
        maxOf(baseTopDp, holeBottomWindowDp + EXPANDED_CLEARANCE_DP)

    /**
     * Smallest pill width (dp) that leaves each side of the hole a [MIN_SIDE_SEGMENT_DP] segment.
     * [holeWidthDp] is the real hole (see [CameraCutoutDetector.areaFor], which already strips the
     * pill padding). Null when there is no hole: the pill keeps its tuned width.
     */
    fun minContentPillWidthDp(holeWidthDp: Float?): Float? {
        if (holeWidthDp == null || holeWidthDp <= 0f) return null
        return holeWidthDp + 2f * MIN_SIDE_SEGMENT_DP
    }

    /**
     * The pill's with-content width with the cutout floor applied: never below the width the user
     * tuned (the floor can only widen), never above the settings cap.
     */
    fun contentPillWidthWithCutout(wantedWidthDp: Float, holeWidthDp: Float?, maxWidthDp: Float): Float {
        val floor = minContentPillWidthDp(holeWidthDp) ?: return wantedWidthDp
        return maxOf(wantedWidthDp, floor).coerceAtMost(maxWidthDp)
    }
}

/**
 * The camera hole's rectangle in the collapsed pill's own coordinates (dp, origin at the pill's
 * top-left corner), plus the safe placement of the pill's left and right content slots around it.
 * Pure: every number is derived, every decision testable.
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
    /** The pill's content padding constants (see IslandCollapsedContent's slot paddings). */
    companion object {
        const val SLOT_START_PADDING_DP = 8f
        const val SLOT_END_PADDING_DP = 12f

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
     * Width the LEFT slot node reports: its content, clamped to the segment between the pill's
     * left padding and the hole. The content itself may be wider (see [leftContentX] — it then
     * sits right of the hole); the reported width only positions the node.
     */
    fun leftSlotWidthDp(contentWidthDp: Float): Float {
        val safe = (holeLeftDp - CutoutClearanceRules.CONTENT_GAP_DP - SLOT_START_PADDING_DP).coerceAtLeast(0f)
        return minOf(contentWidthDp, safe)
    }

    /**
     * Width the RIGHT slot node reports, mirrored: the segment between the hole and the pill's
     * right padding.
     */
    fun rightSlotWidthDp(contentWidthDp: Float): Float {
        val safe = (pillWidthDp - SLOT_END_PADDING_DP - holeRightDp - CutoutClearanceRules.CONTENT_GAP_DP).coerceAtLeast(0f)
        return minOf(contentWidthDp, safe)
    }

    /**
     * X (pill-local) of the LEFT slot content's left edge: at the start padding while it fits its
     * segment, otherwise just right of the hole — the content moves to the opposite side of the
     * pill from the cutout rather than crossing it.
     */
    fun leftContentX(contentWidthDp: Float): Float {
        val fits = contentWidthDp <= leftSlotWidthDp(contentWidthDp)
        return if (fits) SLOT_START_PADDING_DP else holeRightDp + CutoutClearanceRules.CONTENT_GAP_DP
    }

    /** X (pill-local) of the RIGHT slot content's LEFT edge, mirrored. */
    fun rightContentLeftX(contentWidthDp: Float): Float {
        val fits = contentWidthDp <= rightSlotWidthDp(contentWidthDp)
        return if (fits) pillWidthDp - SLOT_END_PADDING_DP - contentWidthDp else holeLeftDp - CutoutClearanceRules.CONTENT_GAP_DP - contentWidthDp
    }
}
