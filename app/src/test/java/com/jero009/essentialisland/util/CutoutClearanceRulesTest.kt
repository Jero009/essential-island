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
 * Tests for the MINIMAL cutout clearance rules (v1.27.0 reset): the expanded card's
 * below-cutout top offset and the collapsed pill's move-content-only clamp. The v1.26.x
 * width floors / screen-share caps / glyph yields / slot-width reporting are GONE — their
 * tests went with them; the pill's width is content-driven exactly as in v1.25.0.
 */
class CutoutClearanceRulesTest {

    // ---------- expandedTopBelowCutout (kept from v1.26.0, portrait only) ----------

    @Test
    fun expandedTopUnchangedWhenHoleAboveBase() {
        assertEquals(40f, CutoutClearanceRules.expandedTopBelowCutout(baseTopDp = 40f, holeBottomWindowDp = 20f), 0.01f)
    }

    @Test
    fun expandedTopPushedBelowHoleBottom() {
        // Hole bottom at window dp 50 -> top = 50 + 8 clearance.
        assertEquals(58f, CutoutClearanceRules.expandedTopBelowCutout(baseTopDp = 40f, holeBottomWindowDp = 50f), 0.01f)
    }

    // ---------- PillCutoutClearance.of mapping ----------

    private val hole = CutoutArea(centreXDp = 10f, topDp = 0f, widthDp = 40f, heightDp = 30f)

    @Test
    fun ofReturnsNullWithoutArea() {
        assertNull(PillCutoutClearance.of(null, pillWidthDp = 120f, pillHeightDp = 30f, pillCentreXDp = 0f, pillTopDp = 8f))
    }

    @Test
    fun ofMapsHoleIntoPillCoordinates() {
        // Pill centred at xOffset 10 = hole centre, width 120: hole spans 40..80 in pill coords.
        val c = PillCutoutClearance.of(hole, pillWidthDp = 120f, pillHeightDp = 30f, pillCentreXDp = 10f, pillTopDp = 8f)!!
        assertEquals(40f, c.holeLeftDp, 0.01f)
        assertEquals(80f, c.holeRightDp, 0.01f)
        assertTrue(c.crossesBand) // pill top 8, height 30; hole 0..30 overlaps
    }

    @Test
    fun ofReportsNoCrossWhenHoleBelowPillBand() {
        // Pill hangs at yOffset 60, hole ends at 30: no vertical overlap.
        val c = PillCutoutClearance.of(hole, pillWidthDp = 120f, pillHeightDp = 30f, pillCentreXDp = 10f, pillTopDp = 60f)!!
        assertFalse(c.crossesBand)
    }

    // ---------- clampedContentLeftDp: move content, never resize the pill ----------

    private fun clearance(pillWidth: Float = 120f, holeCentreOffset: Float = 0f) =
        PillCutoutClearance.of(
            CutoutArea(centreXDp = holeCentreOffset, topDp = 0f, widthDp = 40f, heightDp = 30f),
            pillWidthDp = pillWidth, pillHeightDp = 30f, pillCentreXDp = 0f, pillTopDp = 8f
        )!!

    @Test
    fun clearContentStaysPut() {
        // Left slot at 8dp, width 20 -> ends at 28, hole starts at 40: no overlap, no move.
        assertEquals(8f, clearance().clampedContentLeftDp(contentWidthDp = 20f, defaultLeftDp = 8f, minLeftDp = 8f, maxLeftDp = 92f), 0.01f)
    }

    @Test
    fun overlappingContentMovesToNearestClearSide() {
        // Content straddles the hole's left edge (28+20=48 > 40): nearest clear shift.
        val moved = clearance().clampedContentLeftDp(contentWidthDp = 20f, defaultLeftDp = 28f, minLeftDp = 8f, maxLeftDp = 92f)
        // Shorter shift is left of the hole (40 - 6 - 20 = 14) vs right (46); 14 is closer to 28.
        assertEquals(14f, moved, 0.01f)
        assertFalse(clearance().intersectsHole(moved, 20f))
    }

    @Test
    fun contentMovesRightWhenLeftSideTooNarrow() {
        // Hole hugging the pill's left edge: the left slot's content can only clear it to the right.
        val c = clearance(holeCentreOffset = -45f) // hole spans -5..35 in pill coords
        val moved = c.clampedContentLeftDp(contentWidthDp = 30f, defaultLeftDp = 8f, minLeftDp = 8f, maxLeftDp = 82f)
        assertEquals(41f, moved, 0.01f) // holeRight 35 + gap 6
        assertFalse(c.intersectsHole(moved, 30f))
    }

    @Test
    fun impossibleGeometryKeepsNaturalPosition() {
        // Content wider than either flanking gap: no clear position fits, so the slot keeps its
        // natural v1.25.0 position (a forced edge jump would collide with the other slot).
        val moved = clearance().clampedContentLeftDp(contentWidthDp = 110f, defaultLeftDp = 5f, minLeftDp = 8f, maxLeftDp = 2f)
        assertEquals(5f, moved, 0.01f)
    }

    @Test
    fun inactiveClearanceReturnsDefault() {
        // Hole below the pill band: crossesBand false -> default position, whatever it is.
        val c = PillCutoutClearance.of(hole, pillWidthDp = 120f, pillHeightDp = 30f, pillCentreXDp = 10f, pillTopDp = 60f)!!
        assertEquals(8f, c.clampedContentLeftDp(contentWidthDp = 20f, defaultLeftDp = 8f, minLeftDp = 8f, maxLeftDp = 92f), 0.01f)
    }
}
