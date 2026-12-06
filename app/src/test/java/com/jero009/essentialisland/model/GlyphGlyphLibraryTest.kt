/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphGlyphLibraryTest {

    private val SIZE_13 = 13

    @Test
    fun libraryGlyphIdsAreStableAndCoverTheDocumentedSet() {
        assertEquals(
            listOf("bell", "heart", "star", "message", "envelope", "lightning", "paw"),
            GlyphGlyphLibrary.glyphIds,
        )
    }

    @Test
    fun artBitmapsAreSquareSevenOrNineRowsOfEqualLength() {
        GlyphGlyphLibrary.glyphIds.forEach { id ->
            val art = GlyphGlyphLibrary.definition(id)!!
            assertTrue("$id row count", art.size == 7 || art.size == 9)
            art.forEachIndexed { i, row ->
                assertEquals("$id row $i length", art.size, row.length)
            }
        }
    }

    @Test
    fun renderCentersGlyphOnBlank13x13Grid() {
        val grid = GlyphGlyphLibrary.render("heart", SIZE_13)
        assertEquals(13 * 13, grid.size)
        // Every cell outside the 7x7 art bounds is dark.
        for (y in 0 until 13) {
            for (x in 0 until 13) {
                val inArt = x in 3..9 && y in 3..9
                if (!inArt) assertEquals("cell ($x,$y)", 0, grid[y * 13 + x])
            }
        }
        // The art's center pixel is fully lit.
        assertEquals(255, grid[6 * 13 + 6])
    }

    @Test
    fun renderScalesBrightnessAndClamps() {
        // Bell row 0 is "..XXX..", offset (3,3) puts its first lit pixel at (5,3) -> index 3*13+5.
        assertEquals(128, GlyphGlyphLibrary.render("bell", SIZE_13, brightness = 128)[3 * 13 + 5])
        assertEquals(0, GlyphGlyphLibrary.render("bell", SIZE_13, brightness = -5)[3 * 13 + 5])
        assertEquals(255, GlyphGlyphLibrary.render("bell", SIZE_13, brightness = 999)[3 * 13 + 5])
    }

    @Test
    fun unknownGlyphIdFallsBackToThePulseGlyph() {
        val pulse = GlyphGlyphLibrary.render("no_such_glyph", SIZE_13)
        val expected = GlyphGlyphLibrary.renderPulse(SIZE_13)
        assertTrue(pulse.contentEquals(expected))
    }

    @Test
    fun pulseGlyphIsCenteredDiskComputableAtAnySize() {
        listOf(13, 25, 1).forEach { size ->
            val grid = GlyphGlyphLibrary.renderPulse(size)
            assertEquals(size * size, grid.size)
            val center = size / 2
            assertTrue("lit center at size $size", grid[center * size + center] > 0)
            if (size > 1) {
                assertEquals("dark corner at size $size", 0, grid[0])
            }
        }
    }

    @Test
    fun defaultGlyphIdIsValidAndRendersThePulse() {
        assertTrue(GlyphGlyphLibrary.isValid(GlyphGlyphLibrary.DEFAULT_GLYPH_ID))
        val viaDefault = GlyphGlyphLibrary.render(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, SIZE_13)
        assertTrue(viaDefault.contentEquals(GlyphGlyphLibrary.renderPulse(SIZE_13)))
    }

    @Test
    fun safeGlyphIdSanitizesUnknownAndBlankIds() {
        assertEquals(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, GlyphGlyphLibrary.safeGlyphId("nope"))
        assertEquals(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, GlyphGlyphLibrary.safeGlyphId(""))
        assertEquals(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, GlyphGlyphLibrary.safeGlyphId(null))
        assertEquals("bell", GlyphGlyphLibrary.safeGlyphId("bell"))
    }

    @Test
    fun artLargerThanMatrixRendersCentralCropWithoutThrowing() {
        // Defense-in-depth: 9-row art inside a 5x5 matrix must crop, never throw.
        val grid = GlyphGlyphLibrary.render("bell", 5)
        assertEquals(25, grid.size)
        assertTrue(grid.any { it > 0 })
    }

    @Test
    fun definitionOfUnknownGlyphIsNull() {
        assertNull(GlyphGlyphLibrary.definition("nope"))
        assertNull(GlyphGlyphLibrary.definition(GlyphGlyphLibrary.DEFAULT_GLYPH_ID))
        assertFalse(GlyphGlyphLibrary.isValid(""))
    }

    @Test
    fun customGlyphIdsAreValidAndSurviveSanitization() {
        assertTrue(GlyphGlyphLibrary.isValid("custom:abc123"))
        assertEquals("custom:abc123", GlyphGlyphLibrary.safeGlyphId("custom:abc123"))
        // Still sanitizes garbage to the procedural pulse.
        assertEquals(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, GlyphGlyphLibrary.safeGlyphId("garbage"))
        assertEquals(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, GlyphGlyphLibrary.safeGlyphId(null))
    }
}
