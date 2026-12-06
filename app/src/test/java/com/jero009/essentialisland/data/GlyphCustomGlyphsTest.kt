/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.data

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphCustomGlyphsTest {

    private val n = GlyphCustomGlyph.GRID_SIZE

    private fun glyph(
        id: String = "c1",
        name: String = "Smile",
        pattern: (x: Int, y: Int) -> Int = { x, y -> if (x == y) 1 else 0 },
        createdAt: Long = 100L,
    ) = GlyphCustomGlyph(
        id = id,
        name = name,
        grid = IntArray(n * n) { i -> pattern(i % n, i / n) },
        createdAt = createdAt,
    )

    @Test
    fun roundTripPreservesIdNameGridAndCreatedAt() {
        val original = listOf(glyph())
        val parsed = GlyphCustomGlyphs.parse(GlyphCustomGlyphs.listToJsonString(original))
        assertEquals(1, parsed.size)
        assertEquals(original[0], parsed[0])
    }

    @Test
    fun corruptJsonYieldsEmptyListNeverThrows() {
        assertTrue(GlyphCustomGlyphs.parse(null).isEmpty())
        assertTrue(GlyphCustomGlyphs.parse("").isEmpty())
        assertTrue(GlyphCustomGlyphs.parse("garbage {").isEmpty())
        assertTrue(GlyphCustomGlyphs.parse("[\"string\"]").isEmpty())
    }

    @Test
    fun wrongGridSizeEntriesAreSkipped() {
        val json = """[
            {"id": "small", "grid": [1,0,1]},
            {"id": "big", "grid": [${List(170) { 0 }.joinToString(",")}]}
        ]"""
        assertTrue(GlyphCustomGlyphs.parse(json).isEmpty())
    }

    @Test
    fun pixelValuesClampToZeroOrOne() {
        val json = """[{"id": "clampy", "grid": [${List(169) { 7 }.joinToString(",")}]}]"""
        val parsed = GlyphCustomGlyphs.parse(json)
        assertEquals(1, parsed.size)
        assertTrue(parsed[0].grid.all { it == 1 })
    }

    @Test
    fun listIsCappedAtMaxGlyphs() {
        val many = (0 until GlyphCustomGlyph.MAX_GLYPHS + 10).map { glyph(id = "c$it") }
        val json = GlyphCustomGlyphs.listToJsonString(many)
        assertEquals(GlyphCustomGlyph.MAX_GLYPHS, GlyphCustomGlyphs.parse(json).size)
        assertEquals(GlyphCustomGlyph.MAX_GLYPHS, JSONArray(json).length())
    }

    @Test
    fun missingFieldsGetSaneDefaults() {
        val parsed = GlyphCustomGlyphs.parse("""[{"id": "minimal"}]""")
        assertEquals(1, parsed.size)
        assertEquals("", parsed[0].name)
        assertEquals(0L, parsed[0].createdAt)
        assertTrue(parsed[0].grid.all { it == 0 })
    }

    @Test
    fun findAcceptsPrefixedAndPlainIdsAndReturnsNullForDeleted() {
        val customs = listOf(glyph(id = "c1"))
        assertEquals("c1", GlyphCustomGlyphs.find(customs, "custom:c1")!!.id)
        assertEquals("c1", GlyphCustomGlyphs.find(customs, "c1")!!.id)
        assertNull(GlyphCustomGlyphs.find(customs, "custom:deleted"))
        assertNull(GlyphCustomGlyphs.find(emptyList(), "custom:c1"))
    }

    @Test
    fun isCustomGlyphIdDetectsOnlyThePrefix() {
        assertTrue(GlyphCustomGlyphs.isCustomGlyphId("custom:abc"))
        assertTrue(!GlyphCustomGlyphs.isCustomGlyphId("bell"))
        assertTrue(!GlyphCustomGlyphs.isCustomGlyphId("customised")) // prefix must match exactly
    }

    @Test
    fun renderScaledIsIdentityAt13() {
        val g = glyph()
        val out = GlyphCustomGlyphs.renderScaled(g, 13, 255)
        assertTrue(out.contentEquals(g.grid.map { it * 255 }.toIntArray()))
    }

    @Test
    fun renderScaledNearestNeighbourKeepsTheShapeAt25() {
        // A 13x13 diagonal scales to a 25x25 STAIRCASE (nearest neighbour): every lit pixel's
        // source cell must still sit on the source diagonal, and every source cell keeps >=1 lit.
        val g = glyph(pattern = { x, y -> if (x == y) 1 else 0 })
        val out = GlyphCustomGlyphs.renderScaled(g, 25, 200)
        assertEquals(25 * 25, out.size)
        var lit = 0
        val litSourceCells = mutableSetOf<Pair<Int, Int>>()
        for (y in 0 until 25) {
            for (x in 0 until 25) {
                if (out[y * 25 + x] > 0) {
                    lit++
                    val srcX = (x * 13) / 25
                    val srcY = (y * 13) / 25
                    assertEquals("lit pixel must map onto the source diagonal", srcX, srcY)
                    litSourceCells.add(srcX to srcY)
                }
            }
        }
        assertTrue("diagonal survives scaling", lit >= 25)
        assertEquals("every source diagonal cell is represented", 13, litSourceCells.size)
        assertTrue(out.all { it == 0 || it == 200 }) // brightness applied, no stray values
    }

    @Test
    fun resolveLitGridReturnsNullForDeletedCustomGlyphs() {
        assertNull(GlyphCustomGlyphs.resolveLitGrid("custom:gone", listOf(glyph()), 13, 255))
        // Non-custom ids return null here — the caller falls back to the built-in library.
        assertNull(GlyphCustomGlyphs.resolveLitGrid("bell", listOf(glyph()), 13, 255))
        val lit = GlyphCustomGlyphs.resolveLitGrid("custom:c1", listOf(glyph()), 13, 255)
        assertTrue(lit != null && lit.size == 13 * 13)
    }

    @Test
    fun scaleGridIsIdentityAtTheSameSize() {
        val g = glyph()
        val out = GlyphCustomGlyphs.scaleGrid(g.grid, 13, 13, 255)
        assertTrue(out.contentEquals(g.grid.map { it * 255 }.toIntArray()))
    }

    @Test
    fun scaleGridAppliesBrightnessClamped() {
        val g = glyph()
        assertTrue(GlyphCustomGlyphs.scaleGrid(g.grid, 13, 13, 128).all { it == 0 || it == 128 })
        assertTrue(GlyphCustomGlyphs.scaleGrid(g.grid, 13, 13, 999).all { it == 0 || it == 255 })
        assertTrue(GlyphCustomGlyphs.scaleGrid(g.grid, 13, 13, -1).all { it == 0 })
    }

    @Test
    fun scaleGridRejectsWrongSourceSizeGracefully() {
        val out = GlyphCustomGlyphs.scaleGrid(IntArray(4), 2, 13, 255)
        assertEquals(13 * 13, out.size)
        assertTrue(out.all { it == 0 })
    }

    @Test
    fun isEmptyGridDetectsDrawnVersusBlank() {
        assertTrue(GlyphCustomGlyphs.isEmptyGrid(IntArray(169)))
        assertTrue(GlyphCustomGlyphs.isEmptyGrid(intArrayOf()))
        assertEquals(false, GlyphCustomGlyphs.isEmptyGrid(IntArray(169) { if (it == 40) 1 else 0 }))
        // Any positive value counts as lit (the canvas writes 0/1, but stay permissive).
        assertEquals(false, GlyphCustomGlyphs.isEmptyGrid(intArrayOf(3)))
    }

    @Test
    fun newIdsAreUniqueWithinAProcess() {
        assertTrue(GlyphCustomGlyph.newId(nowMs = 1L) != GlyphCustomGlyph.newId(nowMs = 1L))
    }

    @Test
    fun ruleGlyphIdCarriesThePrefix() {
        assertEquals("custom:c1", glyph(id = "c1").ruleGlyphId())
    }
}
