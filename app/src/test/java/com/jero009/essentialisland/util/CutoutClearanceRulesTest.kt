/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

import com.jero009.essentialisland.model.CutoutArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Camera-cutout clearance: the collapsed pill's inline content and the expanded card's content must
 * never intersect the detected hole. Pure dp math — no Robolectric.
 */
class CutoutClearanceRulesTest {

    // --- The expanded card's content region starts below the hole ---

    @Test
    fun expandedTopMovesBelowTheHoleBottom() {
        // Window at the pill's Y offset (12 dp); hole spans 12..46 on screen → 0..34 in the window.
        // The base status-bar offset (24) would put the card's top under the hole.
        val cleared = CutoutClearanceRules.expandedTopBelowCutout(baseTopDp = 24f, holeBottomWindowDp = 34f)
        assertEquals(34f + CutoutClearanceRules.EXPANDED_CLEARANCE_DP, cleared, 0.001f)
    }

    @Test
    fun expandedTopKeepsTheBaseWhenTheHoleIsHigher() {
        // Hole well above the status-bar line: no change.
        assertEquals(24f, CutoutClearanceRules.expandedTopBelowCutout(24f, holeBottomWindowDp = 10f), 0.001f)
        assertEquals(35f, CutoutClearanceRules.expandedTopBelowCutout(35f, holeBottomWindowDp = 20f), 0.001f)
    }

    @Test
    fun expandedClearanceIsNeverNegative() {
        assertTrue(CutoutClearanceRules.EXPANDED_CLEARANCE_DP > 0f)
    }

    // --- The pill's with-content width leaves both side segments usable ---

    @Test
    fun contentPillWidthFloorWidensAroundTheHole() {
        val floor = CutoutClearanceRules.minContentPillWidthDp(holeWidthDp = 26f)!!
        assertEquals(26f + 2f * CutoutClearanceRules.MIN_SIDE_SEGMENT_DP, floor, 0.001f)
        // The wanted width wins when it is already wide enough; the floor only ever widens.
        assertEquals(180f, CutoutClearanceRules.contentPillWidthWithCutout(180f, 26f, maxWidthDp = 180f), 0.001f)
        assertEquals(floor, CutoutClearanceRules.contentPillWidthWithCutout(123f, 26f, maxWidthDp = 180f), 0.001f)
    }

    @Test
    fun contentPillWidthFloorNeverExceedsTheCap() {
        // A huge manual hole is clamped to the settings cap.
        assertEquals(
            180f,
            CutoutClearanceRules.contentPillWidthWithCutout(123f, holeWidthDp = 60f, maxWidthDp = 180f),
            0.001f
        )
    }

    @Test
    fun noHoleMeansNoFloor() {
        assertNull(CutoutClearanceRules.minContentPillWidthDp(null))
        assertNull(CutoutClearanceRules.minContentPillWidthDp(0f))
        assertEquals(123f, CutoutClearanceRules.contentPillWidthWithCutout(123f, null, 180f), 0.001f)
    }

    // --- The hole mapped into the pill's own coordinates ---

    @Test
    fun holeCentredOnThePillMapsToTheMiddle() {
        // Pill 123 wide, centred on the screen centre (xOffset 0); hole too (26 wide, top 12),
        // pill top (yOffset) 12.
        val area = CutoutArea(centreXDp = 0f, topDp = 12f, widthDp = 26f, heightDp = 34f)
        val c = PillCutoutClearance.of(area, pillWidthDp = 123f, pillHeightDp = 34f, pillCentreXDp = 0f, pillTopDp = 12f)!!
        assertEquals((123f - 26f) / 2f, c.holeLeftDp, 0.001f)
        assertEquals((123f + 26f) / 2f, c.holeRightDp, 0.001f)
        assertTrue(c.crossesBand)
    }

    @Test
    fun sideShiftedPillShiftsTheHole() {
        // Pill centre 10 dp left of the hole centre: the hole lands right of the pill's middle.
        val area = CutoutArea(centreXDp = 0f, topDp = 12f, widthDp = 26f, heightDp = 34f)
        val c = PillCutoutClearance.of(area, pillWidthDp = 123f, pillHeightDp = 34f, pillCentreXDp = -10f, pillTopDp = 12f)!!
        assertEquals(10f + (123f - 26f) / 2f, c.holeLeftDp, 0.001f)
    }

    @Test
    fun holeAboveOrBelowTheBandNeedsNoClamp() {
        val area = CutoutArea(centreXDp = 0f, topDp = 0f, widthDp = 26f, heightDp = 8f)
        // Hole bottom (8) above the pill top (12): no vertical overlap.
        val c = PillCutoutClearance.of(area, pillWidthDp = 123f, pillHeightDp = 34f, pillCentreXDp = 0f, pillTopDp = 12f)!!
        assertFalse(c.crossesBand)
    }

    @Test
    fun noCutoutGivesNoClearance() {
        assertNull(PillCutoutClearance.of(null, 123f, 34f, 0f, 12f))
        // Degenerate sizes too.
        val area = CutoutArea(centreXDp = 0f, topDp = 12f, widthDp = 26f, heightDp = 34f)
        assertNull(PillCutoutClearance.of(area, pillWidthDp = 0f, pillHeightDp = 34f, pillCentreXDp = 0f, pillTopDp = 12f))
    }

    // --- Slot placement: content never crosses the hole ---

    private val clearance = PillCutoutClearance.of(
        area = CutoutArea(centreXDp = 0f, topDp = 12f, widthDp = 26f, heightDp = 34f),
        pillWidthDp = 138f,
        pillHeightDp = 34f,
        pillCentreXDp = 0f,
        pillTopDp = 12f
    )!!

    @Test
    fun fittingContentStaysAtItsPillEdge() {
        // A 30 dp value in a 138 dp pill: right segment = (138-26)/2 = 56, usable 56-12 = 44 ≥ 30.
        val x = clearance.rightContentLeftX(contentWidthDp = 30f)
        assertEquals(138f - PillCutoutClearance.SLOT_END_PADDING_DP - 30f, x, 0.001f)
        // And the placed rect misses the hole.
        assertFalse(clearance.intersectsHole(x, 30f))
    }

    @Test
    fun tooWideContentMovesToTheOppositeSideOfTheHole() {
        // 50 dp does not fit the right segment (44 usable): the content's right edge moves to just
        // left of the hole instead of crossing it.
        val x = clearance.rightContentLeftX(contentWidthDp = 50f)
        assertEquals(clearance.holeLeftDp - CutoutClearanceRules.CONTENT_GAP_DP - 50f, x, 0.001f)
        assertFalse(clearance.intersectsHole(x, 50f))
        // Same on the left side, mirrored.
        val lx = clearance.leftContentX(contentWidthDp = 50f)
        assertEquals(clearance.holeRightDp + CutoutClearanceRules.CONTENT_GAP_DP, lx, 0.001f)
        assertFalse(clearance.intersectsHole(lx, 50f))
    }

    @Test
    fun slotNodeWidthIsClampedToTheSafeSegment() {
        assertEquals(30f, clearance.rightSlotWidthDp(30f), 0.001f)
        assertEquals(
            clearance.holeLeftDp - CutoutClearanceRules.CONTENT_GAP_DP - PillCutoutClearance.SLOT_START_PADDING_DP,
            clearance.leftSlotWidthDp(120f),
            0.001f
        )
        assertEquals(
            138f - PillCutoutClearance.SLOT_END_PADDING_DP - clearance.holeRightDp - CutoutClearanceRules.CONTENT_GAP_DP,
            clearance.rightSlotWidthDp(120f),
            0.001f
        )
    }

    @Test
    fun placedRectsOfBothSlotsNeverTouchTheHole() {
        // Sweep realistic slot widths (battery %, BT glyph+text row, timer text) on both sides.
        listOf(10f, 20f, 24f, 30f, 41f, 45f, 60f).forEach { width ->
            val rx = clearance.rightContentLeftX(width)
            val lx = clearance.leftContentX(width)
            assertFalse("right $width dp crosses the hole", clearance.intersectsHole(rx, width))
            assertFalse("left $width dp crosses the hole", clearance.intersectsHole(lx, width))
        }
    }
}
