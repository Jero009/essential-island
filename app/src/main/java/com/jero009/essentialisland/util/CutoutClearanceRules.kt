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

    /**
     * Comfortable horizontal inset content keeps from the pill's rounded edges (dp). The collapsed
     * pill tracks its content (v1.26.2), so the slots' edge insets ARE the pill's visual side
     * padding: 18 dp of clear black on each side, the proportions the wide pre-cutout pill had
     * with its old 8/12 dp edge-hugging paddings.
     */
    const val MIN_SLOT_INSET_DP = 18f

    /**
     * Minimum horizontal gap between the left and right slot content groups (dp), so the icon and
     * the label never sit bunched together when the pill's width comes from the content floor.
     */
    const val MIN_INTER_SLOT_GAP_DP = 16f

    /** Extra head-room the expanded card's top edge keeps above the hole's bottom edge (dp). */
    const val EXPANDED_CLEARANCE_DP = 8f

    /**
     * The with-content pill spans at most this share of the screen width: the middle band. A wider
     * pill reaches into the status bar's corners — the clock and the system's own chips (the
     * screen-record indicator sits right of the clock) — and covers them. When the hole-clearance
     * floor needs more than this, the pill is capped and the LEFT slot's content yields (see
     * [PillCutoutClearance.leftSlotMustYield]); the right slot keeps the card's value, placed by
     * the usual cutout-safe geometry, never under the hole.
     */
    const val MAX_CONTENT_PILL_SCREEN_SHARE = 0.34f

    /**
     * Largest with-content pill width (dp) on a screen [screenWidthDp] wide, or null when the
     * screen width is unknown (tests, first frame) and no cap applies.
     */
    fun maxContentPillWidthDp(screenWidthDp: Float): Float? =
        screenWidthDp.takeIf { it > 0f }?.times(MAX_CONTENT_PILL_SCREEN_SHARE)

    /**
     * The expanded card's top offset so its content starts below the hole's bottom edge.
     * [holeBottomWindowDp] is the hole's bottom edge in overlay-window coordinates (dp from the
     * window's top); [baseTopDp] the offset the island would use otherwise. Portrait only: the
     * landscape card is centred and never crosses the side-mounted hole.
     */
    fun expandedTopBelowCutout(baseTopDp: Float, holeBottomWindowDp: Float): Float =
        maxOf(baseTopDp, holeBottomWindowDp + EXPANDED_CLEARANCE_DP)

    /**
     * Smallest pill width (dp) that keeps the pill's content comfortable AND clear of the hole.
     * Content-aware: the pill widens only as far as the slot content actually needs —
     *
     *     width = max(content + both insets + the inter-slot gap, the cutout-clearance minimum)
     *
     * The clearance terms keep the same comfortable insets ([PillCutoutClearance]'s slot paddings
     * = [MIN_SLOT_INSET_DP]) plus [CONTENT_GAP_DP] to the hole's edge, so clearance never costs
     * the visual padding. [holeCentreOffsetFromPillCentreDp] is the hole's centre offset from the
     * pill's centre (the same offset [PillCutoutClearance.of] maps with): the pill's centre stays
     * fixed while it widens, so each side's usable segment grows with half the width. Null when
     * there is no hole.
     */
    fun minContentPillWidthDp(
        holeWidthDp: Float?,
        leftSlotContentWidthDp: Float = 0f,
        rightSlotContentWidthDp: Float = 0f,
        holeCentreOffsetFromPillCentreDp: Float = 0f
    ): Float? {
        if (holeWidthDp == null || holeWidthDp <= 0f) return null
        val d = holeCentreOffsetFromPillCentreDp
        val left = leftSlotContentWidthDp.coerceAtLeast(0f)
        val right = rightSlotContentWidthDp.coerceAtLeast(0f)
        // Comfort floor (v1.26.3): short content still gets symmetric breathing room and a real
        // gap between the two groups, even when the hole needs less room than that.
        val contentNeed = 2f * MIN_SLOT_INSET_DP + left + right + MIN_INTER_SLOT_GAP_DP
        val leftNeed = 2f * (left + PillCutoutClearance.SLOT_START_PADDING_DP + CONTENT_GAP_DP - d) + holeWidthDp
        val rightNeed = 2f * (right + PillCutoutClearance.SLOT_END_PADDING_DP + CONTENT_GAP_DP + d) + holeWidthDp
        return maxOf(contentNeed, leftNeed, rightNeed)
    }

    /**
     * The pill's with-content width with the cutout floor applied: never below the width the user
     * tuned (the floor can only widen), never above the settings cap.
     */
    fun contentPillWidthWithCutout(
        wantedWidthDp: Float,
        holeWidthDp: Float?,
        maxWidthDp: Float,
        leftSlotContentWidthDp: Float = 0f,
        rightSlotContentWidthDp: Float = 0f,
        holeCentreOffsetFromPillCentreDp: Float = 0f
    ): Float {
        val floor = minContentPillWidthDp(
            holeWidthDp, leftSlotContentWidthDp, rightSlotContentWidthDp, holeCentreOffsetFromPillCentreDp
        ) ?: return wantedWidthDp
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
        /**
         * Content's inset from the pill's left edge: the comfortable symmetric minimum
         * ([CutoutClearanceRules.MIN_SLOT_INSET_DP]) — the collapsed pill tracks its content, so
         * these insets are the pill's visible side padding. The width floor guarantees them.
         */
        const val SLOT_START_PADDING_DP = CutoutClearanceRules.MIN_SLOT_INSET_DP

        /** Content's inset from the pill's right edge, symmetric with [SLOT_START_PADDING_DP]. */
        const val SLOT_END_PADDING_DP = CutoutClearanceRules.MIN_SLOT_INSET_DP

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
     * True when the LEFT slot's content cannot be placed comfortably anywhere in the pill — its
     * own segment beside the hole is too narrow AND the placement across the hole would run past
     * the pill's right padding. That only happens when the pill is width-capped
     * ([CutoutClearanceRules.maxContentPillWidthDp]) on a device whose detected cutout area is
     * wide: both slots compete for the same flanking room, so the LEFT slot's content yields and
     * the right slot keeps the card's value.
     */
    fun leftSlotMustYield(contentWidthDp: Float): Boolean {
        if (!crossesBand || contentWidthDp <= 0f) return false
        val placement = leftSlotPlacement(contentWidthDp)
        val fitsSegment = contentWidthDp <= placement.nodeWidthDp
        val fitsAcrossHole = placement.contentLeftDp + contentWidthDp <= pillWidthDp - SLOT_END_PADDING_DP
        return !fitsSegment && !fitsAcrossHole
    }

    /**
     * Width the LEFT slot node reports: its content, clamped to the segment between the pill's
     * left padding and the hole. The content itself may be wider (see [leftSlotPlacement] — it
     * then sits right of the hole); the reported width only positions the node.
     */
    fun leftSlotWidthDp(contentWidthDp: Float): Float {
        val safe = (holeLeftDp - CutoutClearanceRules.CONTENT_GAP_DP - SLOT_START_PADDING_DP)
            .coerceAtLeast(0f)
            // Never ask for more width than physically exists between the pill's edge and the hole.
            .coerceAtMost(pillWidthDp - SLOT_START_PADDING_DP)
        return minOf(contentWidthDp, safe)
    }

    /**
     * Width the RIGHT slot node reports, mirrored: the segment between the hole and the pill's
     * right padding.
     */
    fun rightSlotWidthDp(contentWidthDp: Float): Float {
        val safe = (pillWidthDp - SLOT_END_PADDING_DP - holeRightDp - CutoutClearanceRules.CONTENT_GAP_DP)
            .coerceAtLeast(0f)
            .coerceAtMost(pillWidthDp - SLOT_END_PADDING_DP)
        return minOf(contentWidthDp, safe)
    }

    /**
     * Where the LEFT slot's node and content sit: the node width reported to the pill's layout and
     * the content's pill-local left edge. Content that fits its segment hugs the pill's start
     * padding; wider content moves right of the hole. The returned rect always stays inside the
     * pill's bounds.
     */
    fun leftSlotPlacement(contentWidthDp: Float): SlotPlacement {
        val nodeWidth = leftSlotWidthDp(contentWidthDp)
        val contentLeft = if (contentWidthDp <= nodeWidth) SLOT_START_PADDING_DP
        else holeRightDp + CutoutClearanceRules.CONTENT_GAP_DP
        return SlotPlacement(nodeWidth, contentLeft.coerceIn(0f, (pillWidthDp - contentWidthDp).coerceAtLeast(0f)))
    }

    /** Where the RIGHT slot's node and content sit, mirrored. */
    fun rightSlotPlacement(contentWidthDp: Float): SlotPlacement {
        val nodeWidth = rightSlotWidthDp(contentWidthDp)
        val contentLeft = if (contentWidthDp <= nodeWidth) pillWidthDp - SLOT_END_PADDING_DP - contentWidthDp
        else holeLeftDp - CutoutClearanceRules.CONTENT_GAP_DP - contentWidthDp
        return SlotPlacement(nodeWidth, contentLeft.coerceIn(0f, (pillWidthDp - contentWidthDp).coerceAtLeast(0f)))
    }
}

/**
 * The placed geometry of one pill content slot: the node width (reported to the pill's layout) and
 * the content's pill-local left edge. The content rect [contentLeftDp, contentLeftDp + width] is
 * guaranteed inside the pill.
 */
data class SlotPlacement(
    val nodeWidthDp: Float,
    val contentLeftDp: Float
)

/**
 * The collapsed pill's two content slots' natural (unwrapped) widths in dp, measured in
 * composition. They feed the content-aware pill width floor ([CutoutClearanceRules]) so the pill
 * widens only as far as its content actually needs to clear the camera hole.
 */
data class PillSlotContentWidths(
    val leftDp: Float,
    val rightDp: Float
)
