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

    // --- The pill's with-content width widens only as far as the content needs ---

    @Test
    fun contentAwareFloorIsExactlyTheWidthTheSlotsNeed() {
        // No slot content yet: just the wider of the two padded sides plus the hole (hole centred).
        val emptyFloor = CutoutClearanceRules.minContentPillWidthDp(holeWidthDp = 26f)!!
        val gap = CutoutClearanceRules.CONTENT_GAP_DP
        assertEquals(
            maxOf(
                2f * (PillCutoutClearance.SLOT_START_PADDING_DP + gap),
                2f * (PillCutoutClearance.SLOT_END_PADDING_DP + gap)
            ) + 26f,
            emptyFloor,
            0.001f
        )
        // Content widens the floor only by the content it must clear (v1.26.2: no fixed per-side segment).
        val floor = CutoutClearanceRules.minContentPillWidthDp(holeWidthDp = 26f, leftSlotContentWidthDp = 16f, rightSlotContentWidthDp = 24f)!!
        assertTrue("floor $floor must grow with content", floor > emptyFloor)
        // A small card no longer drags the old fixed hole + 2x60dp floor (and its empty black space) behind it.
        assertTrue("floor $floor must stay well under the old fixed floor", floor < 26f + 2f * 60f)
    }

    @Test
    fun contentPillWidthFloorWidensOnlyAsFarAsContentNeeds() {
        val floor = CutoutClearanceRules.minContentPillWidthDp(26f, 16f, 24f)!!
        // The wanted width wins when it is already wide enough; the floor only ever widens.
        assertEquals(180f, CutoutClearanceRules.contentPillWidthWithCutout(180f, 26f, maxWidthDp = 180f, leftSlotContentWidthDp = 16f, rightSlotContentWidthDp = 24f), 0.001f)
        assertEquals(floor, CutoutClearanceRules.contentPillWidthWithCutout(90f, 26f, maxWidthDp = 180f, leftSlotContentWidthDp = 16f, rightSlotContentWidthDp = 24f), 0.001f)
        // Pill width tracks content: widening the binding slot widens the floor by 2x the delta
        // (the pill's centre stays put, so each side's segment grows with half the width).
        val wider = CutoutClearanceRules.minContentPillWidthDp(26f, 16f, 44f)!!
        assertEquals(floor + 2f * (44f - 24f), wider, 0.001f)
    }

    @Test
    fun floorFollowsAnOffCentreHole() {
        // Hole 10 dp right of the pill's centre: the right side needs the room, the left side needs less.
        val centred = CutoutClearanceRules.minContentPillWidthDp(26f, 16f, 24f, 0f)!!
        val shifted = CutoutClearanceRules.minContentPillWidthDp(26f, 16f, 24f, 10f)!!
        assertEquals(centred + 2f * 10f, shifted, 0.001f)
        // And at that width both slots really fit their segments beside the hole.
        val pillW = shifted
        val holeLeft = pillW / 2f + 10f - 13f
        val c = PillCutoutClearance(pillWidthDp = pillW, holeLeftDp = holeLeft, holeRightDp = holeLeft + 26f, crossesBand = true)
        val lp = c.leftSlotPlacement(16f)
        val rp = c.rightSlotPlacement(24f)
        assertFalse(c.intersectsHole(lp.contentLeftDp, 16f))
        assertFalse(c.intersectsHole(rp.contentLeftDp, 24f))
    }

    @Test
    fun contentPillWidthFloorNeverExceedsTheCap() {
        // Content-heavy slots plus a huge manual hole push the floor past the settings cap.
        assertEquals(
            180f,
            CutoutClearanceRules.contentPillWidthWithCutout(123f, holeWidthDp = 60f, maxWidthDp = 180f, leftSlotContentWidthDp = 70f, rightSlotContentWidthDp = 70f),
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
        val p = clearance.rightSlotPlacement(contentWidthDp = 30f)
        assertEquals(138f - PillCutoutClearance.SLOT_END_PADDING_DP - 30f, p.contentLeftDp, 0.001f)
        assertEquals(30f, p.nodeWidthDp, 0.001f)
        // And the placed rect misses the hole.
        assertFalse(clearance.intersectsHole(p.contentLeftDp, 30f))
    }

    @Test
    fun tooWideContentMovesToTheOppositeSideOfTheHole() {
        // 50 dp does not fit the right segment (44 usable): the content's right edge moves to just
        // left of the hole instead of crossing it.
        val p = clearance.rightSlotPlacement(contentWidthDp = 50f)
        assertEquals(clearance.holeLeftDp - CutoutClearanceRules.CONTENT_GAP_DP - 50f, p.contentLeftDp, 0.001f)
        assertFalse(clearance.intersectsHole(p.contentLeftDp, 50f))
        // Same on the left side, mirrored.
        val lp = clearance.leftSlotPlacement(contentWidthDp = 50f)
        assertEquals(clearance.holeRightDp + CutoutClearanceRules.CONTENT_GAP_DP, lp.contentLeftDp, 0.001f)
        assertFalse(clearance.intersectsHole(lp.contentLeftDp, 50f))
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
    fun slotWidthNeverAsksForMoreThanTheSegmentPhysicallyHas() {
        // A hole mapped outside the pill must not make a slot wider than the pill's own padding allows.
        val pastEdge = PillCutoutClearance(pillWidthDp = 100f, holeLeftDp = -30f, holeRightDp = -4f, crossesBand = true)
        assertTrue(pastEdge.leftSlotWidthDp(120f) <= 100f - PillCutoutClearance.SLOT_START_PADDING_DP)
        val pastOther = PillCutoutClearance(pillWidthDp = 100f, holeLeftDp = 104f, holeRightDp = 130f, crossesBand = true)
        assertTrue(pastOther.rightSlotWidthDp(120f) <= 100f - PillCutoutClearance.SLOT_END_PADDING_DP)
    }

    @Test
    fun placedRectsOfBothSlotsNeverTouchTheHole() {
        // Sweep realistic slot widths (battery %, BT glyph+text row, timer text) on both sides.
        // 50 dp is the widest this pill can hold clear of the centred hole on either side; wider
        // content physically cannot fit and is bounds-clamped instead (see the tests below).
        listOf(10f, 20f, 24f, 30f, 41f, 45f, 50f).forEach { width ->
            val rp = clearance.rightSlotPlacement(width)
            val lp = clearance.leftSlotPlacement(width)
            assertFalse("right $width dp crosses the hole", clearance.intersectsHole(rp.contentLeftDp, width))
            assertFalse("left $width dp crosses the hole", clearance.intersectsHole(lp.contentLeftDp, width))
        }
    }

    // --- Regression (v1.26.2): the placed content rect never leaves the pill's bounds ---

    /**
     * Placed content rects stay inside the pill at every hole offset — including a hole pushed
     * against (or past) the pill's right end, where the old placement math could put slot content
     * beyond the pill's rounded edge.
     */
    @Test
    fun placedRectsStayInsideThePillAtEveryHoleOffset() {
        val pillW = 138f
        val holeW = 26f
        // Centred, right-of-centre, at the right end, segment gone, past the right edge, near the left end.
        listOf(56f, 90f, 112f, 130f, 150f, 20f, 4f).forEach { holeLeft ->
            val c = PillCutoutClearance(pillWidthDp = pillW, holeLeftDp = holeLeft, holeRightDp = holeLeft + holeW, crossesBand = true)
            listOf(8f, 24f, 44f, 50f, 80f, 130f).forEach { width ->
                listOf(
                    "right" to c.rightSlotPlacement(width),
                    "left" to c.leftSlotPlacement(width)
                ).forEach { (side, p) ->
                    assertTrue(
                        "$side w=$width hole@$holeLeft: content left ${p.contentLeftDp} before the pill",
                        p.contentLeftDp >= -0.001f
                    )
                    assertTrue(
                        "$side w=$width hole@$holeLeft: content right ${p.contentLeftDp + width} past the pill ($pillW)",
                        p.contentLeftDp + width <= pillW + 0.001f
                    )
                }
            }
        }
    }

    @Test
    fun contentNearThePillsRightEndStillMissesTheHoleWhenThereIsRoom() {
        // Hole hard against the right end: the right segment is gone, so the right content moves
        // left of the hole — still inside the pill and clear of it.
        val c = PillCutoutClearance(pillWidthDp = 138f, holeLeftDp = 108f, holeRightDp = 134f, crossesBand = true)
        val width = 30f
        val p = c.rightSlotPlacement(width)
        assertTrue(p.contentLeftDp >= 0f)
        assertTrue(p.contentLeftDp + width <= 138f)
        assertFalse(c.intersectsHole(p.contentLeftDp, width))
    }

    @Test
    fun contentWiderThanEverythingPinsInsideThePill() {
        // No segment fits 130 dp anywhere: the rect is clamped inside the pill rather than floating out of it.
        val c = PillCutoutClearance(pillWidthDp = 138f, holeLeftDp = 56f, holeRightDp = 82f, crossesBand = true)
        val right = c.rightSlotPlacement(130f)
        val left = c.leftSlotPlacement(130f)
        assertTrue(right.contentLeftDp >= 0f && right.contentLeftDp + 130f <= 138f + 0.001f)
        assertTrue(left.contentLeftDp >= 0f && left.contentLeftDp + 130f <= 138f + 0.001f)
    }

    @Test
    fun contentAwareFloorLeavesBothSlotsClearOfTheHole() {
        // The floor is exactly the width where each side's content fits its own segment beside the hole.
        val leftW = 16f
        val rightW = 24f
        val holeW = 26f
        val floorW = CutoutClearanceRules.minContentPillWidthDp(holeW, leftW, rightW)!!
        val c = PillCutoutClearance(
            pillWidthDp = floorW,
            holeLeftDp = (floorW - holeW) / 2f,
            holeRightDp = (floorW + holeW) / 2f,
            crossesBand = true
        )
        val lp = c.leftSlotPlacement(leftW)
        val rp = c.rightSlotPlacement(rightW)
        assertFalse("left content crosses the hole at the floor width", c.intersectsHole(lp.contentLeftDp, leftW))
        assertFalse("right content crosses the hole at the floor width", c.intersectsHole(rp.contentLeftDp, rightW))
        assertTrue(lp.contentLeftDp >= 0f && lp.contentLeftDp + leftW <= floorW + 0.001f)
        assertTrue(rp.contentLeftDp >= 0f && rp.contentLeftDp + rightW <= floorW + 0.001f)
    }

    // --- Regression (v1.26.3): comfortable, symmetric internal spacing at the floor width ---

    /**
     * A short card (DND: minus icon left, 'ON' right) at the floor width keeps a real inset from
     * both rounded edges and a real gap between the two content groups — the pill is not a tight
     * wrap around its content, and the placed rects still miss the hole.
     */
    @Test
    fun shortContentKeepsComfortableInsetsAndAnInterSlotGap() {
        val leftW = 22f
        val rightW = 26f
        val holeW = 26f
        val floorW = CutoutClearanceRules.minContentPillWidthDp(holeW, leftW, rightW)!!
        val c = PillCutoutClearance(
            pillWidthDp = floorW,
            holeLeftDp = (floorW - holeW) / 2f,
            holeRightDp = (floorW + holeW) / 2f,
            crossesBand = true
        )
        val lp = c.leftSlotPlacement(leftW)
        val rp = c.rightSlotPlacement(rightW)
        // Symmetric minimum insets from the pill's rounded edges.
        assertTrue(
            "left content inset ${lp.contentLeftDp} below the minimum",
            lp.contentLeftDp >= CutoutClearanceRules.MIN_SLOT_INSET_DP - 0.001f
        )
        val rightInset = floorW - (rp.contentLeftDp + rightW)
        assertTrue(
            "right content inset $rightInset below the minimum",
            rightInset >= CutoutClearanceRules.MIN_SLOT_INSET_DP - 0.001f
        )
        // The two groups never sit bunched together.
        val interSlotGap = rp.contentLeftDp - (lp.contentLeftDp + leftW)
        assertTrue(
            "inter-slot gap $interSlotGap below the minimum",
            interSlotGap >= CutoutClearanceRules.MIN_INTER_SLOT_GAP_DP - 0.001f
        )
        // Comfort never costs hole clearance.
        assertFalse(c.intersectsHole(lp.contentLeftDp, leftW))
        assertFalse(c.intersectsHole(rp.contentLeftDp, rightW))
    }

    /** The floor is never narrower than content + both insets + the inter-slot gap. */
    @Test
    fun floorNeverShrinksBelowContentPlusInsetsPlusGap() {
        listOf(
            22f to 26f,   // DND icon + 'ON'
            10f to 8f,    // tiny glyphs
            0f to 0f      // empty slots
        ).forEach { (leftW, rightW) ->
            val floor = CutoutClearanceRules.minContentPillWidthDp(26f, leftW, rightW)!!
            val comfort = 2f * CutoutClearanceRules.MIN_SLOT_INSET_DP + leftW + rightW +
                CutoutClearanceRules.MIN_INTER_SLOT_GAP_DP
            assertTrue(
                "floor $floor below content comfort $comfort for ($leftW, $rightW)",
                floor >= comfort - 0.001f
            )
        }
    }

    /** The comfort term never reintroduces the v1.26.1-style giant fixed empty stretches. */
    @Test
    fun comfortFloorStaysContentSized() {
        // Short content: far under the old fixed hole + 2x60dp floor.
        val floor = CutoutClearanceRules.minContentPillWidthDp(26f, 22f, 26f)!!
        assertTrue("floor $floor reintroduces the fixed stretch", floor < 26f + 2f * 60f)
        // And it still tracks content: widening a slot widens the floor by 2x the delta.
        val wider = CutoutClearanceRules.minContentPillWidthDp(26f, 22f, 56f)!!
        assertEquals(floor + 2f * (56f - 26f), wider, 0.001f)
    }

    // --- Regression (v1.26.4): the capped pill keeps out of the status bar's corners ---

    /** The cap is the screen's middle band share; unknown screen width caps nothing. */
    @Test
    fun contentPillCapIsTheMiddleBandShareOfTheScreen() {
        val cap = CutoutClearanceRules.maxContentPillWidthDp(393f)!!
        assertEquals(393f * CutoutClearanceRules.MAX_CONTENT_PILL_SCREEN_SHARE, cap, 0.001f)
        assertNull(CutoutClearanceRules.maxContentPillWidthDp(0f))
        assertNull(CutoutClearanceRules.maxContentPillWidthDp(-1f))
    }

    /**
     * The user's screen recording: a wide detected cutout area (the Nothing camera housing, ~59 dp)
     * plus the recorder card's slots (glyph 22 + elapsed 20) floor the pill at ~151 dp — its left
     * end slides over the system's screen-record chip beside the clock. The capped width keeps the
     * pill inside the middle band, and there the left slot's glyph yields.
     */
    @Test
    fun wideCutoutFloorIsCappedToTheMiddleBand() {
        val holeW = 59f
        val floor = CutoutClearanceRules.minContentPillWidthDp(holeW, 22f, 20f)!!
        assertTrue("floor $floor should exceed the cap on a 393 dp screen", floor > CutoutClearanceRules.maxContentPillWidthDp(393f)!!)
        val cap = CutoutClearanceRules.maxContentPillWidthDp(393f)!!
        // Capped geometry: hole centred in the capped pill.
        val c = PillCutoutClearance(
            pillWidthDp = cap,
            holeLeftDp = (cap - holeW) / 2f,
            holeRightDp = (cap + holeW) / 2f,
            crossesBand = true
        )
        // The left glyph no longer fits anywhere comfortable: it yields.
        assertTrue("left glyph should yield on the capped pill", c.leftSlotMustYield(22f))
        // The right slot keeps the card's value: placed inside the pill, clear of the hole.
        val rp = c.rightSlotPlacement(20f)
        assertTrue(rp.contentLeftDp >= 0f)
        assertTrue(rp.contentLeftDp + 20f <= cap + 0.001f)
        assertFalse("right value crosses the hole", c.intersectsHole(rp.contentLeftDp, 20f))
    }

    /** A small-hole device never enters the capped state: both slots keep their usual placement. */
    @Test
    fun smallCutoutKeepsBothSlotsWithoutYielding() {
        val leftW = 22f
        val rightW = 26f
        val holeW = 26f
        val floorW = CutoutClearanceRules.minContentPillWidthDp(holeW, leftW, rightW)!!
        assertTrue(floorW <= CutoutClearanceRules.maxContentPillWidthDp(393f)!!)
        val c = PillCutoutClearance(
            pillWidthDp = floorW,
            holeLeftDp = (floorW - holeW) / 2f,
            holeRightDp = (floorW + holeW) / 2f,
            crossesBand = true
        )
        assertFalse("left glyph should stay on a floor-width pill", c.leftSlotMustYield(leftW))
        assertFalse(c.leftSlotMustYield(0f))
        assertFalse(c.leftSlotMustYield(-4f))
    }

    /** No vertical overlap with the hole band: no yield decision at all. */
    @Test
    fun yieldNeedsAHoleInTheBand() {
        val c = PillCutoutClearance(pillWidthDp = 120f, holeLeftDp = 40f, holeRightDp = 90f, crossesBand = false)
        assertFalse(c.leftSlotMustYield(22f))
    }

    /** The yielding slot's place is taken without the two slots' contents overlapping each other. */
    @Test
    fun cappedPillSlotsNeverOverlapEachOther() {
        val cap = CutoutClearanceRules.maxContentPillWidthDp(393f)!!
        val holeW = 59f
        val c = PillCutoutClearance(
            pillWidthDp = cap,
            holeLeftDp = (cap - holeW) / 2f,
            holeRightDp = (cap + holeW) / 2f,
            crossesBand = true
        )
        // Even in the worst frame (before the left glyph's yield flag lands), the placements the
        // composition draws must not share pixels: the left glyph is placed across the hole at the
        // pill's right padding, the right value across the hole at the pill's left padding.
        val lp = c.leftSlotPlacement(22f)
        val rp = c.rightSlotPlacement(20f)
        val leftRect = lp.contentLeftDp..(lp.contentLeftDp + 22f)
        val rightRect = rp.contentLeftDp..(rp.contentLeftDp + 20f)
        assertTrue(
            "capped-pill slot rects overlap: left $leftRect right $rightRect",
            leftRect.start >= rightRect.endInclusive - 0.001f || rightRect.start >= leftRect.endInclusive - 0.001f
        )
    }
}
