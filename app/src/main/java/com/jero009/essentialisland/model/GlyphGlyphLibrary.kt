/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.model

import com.jero009.essentialisland.data.GlyphCustomGlyphs

/**
 * Built-in pixel-art glyph library for the Nothing Glyph Matrix notification rules engine.
 *
 * Glyphs are defined as string bitmaps ("X" = lit, "." = dark), 7×7 or 9×9 — sized so a glyph
 * nearly fills the Phone (4a) Pro's 13×13 matrix at scale 100 with a comfortable border.
 * [render] composites a glyph centered onto a blank, size-parameterized brightness grid
 * (row-major, top-left origin, 0..255 per cell), so the same pure code drives the real matrix
 * (via [com.jero009.essentialisland.service.GlyphMatrixController]) and the on-screen debug
 * preview. Glyph ids are the stable keys stored in notification-rule JSON; an unknown id falls
 * back to [DEFAULT_GLYPH_ID] so hand-edited rule JSON can never break rendering.
 */
object GlyphGlyphLibrary {

    const val DEFAULT_GLYPH_ID: String = "pulse"

    /** Largest glyph art width/height in the library (the pixel editor / preview uses this). */
    const val MAX_ART_SIZE: Int = 9

    private const val MAX_BRIGHTNESS: Int = 255

    private val BELL: List<String> = listOf(
        "..XXX..",
        ".XXXXX.",
        "XXXXXXX",
        "XXXXXXX",
        ".XXXXX.",
        "...X...",
        "..XXX..",
    )

    private val HEART: List<String> = listOf(
        ".XX.XX.",
        "XXXXXXX",
        "XXXXXXX",
        ".XXXXX.",
        "..XXX..",
        "...X...",
        ".......",
    )

    private val STAR: List<String> = listOf(
        "...X...",
        "...X...",
        "XXXXXXX",
        ".XXXXX.",
        "..XXX..",
        ".XX.XX.",
        "X.....X",
    )

    private val MESSAGE: List<String> = listOf(
        "XXXXXXX",
        "X.....X",
        "X.X.X.X",
        "X.....X",
        "X.....X",
        "XXXXXXX",
        "..X....",
    )

    private val ENVELOPE: List<String> = listOf(
        "XXXXXXX",
        "XX...XX",
        "XX.X.XX",
        "X..X..X",
        "XX...XX",
        "XXXXXXX",
        ".......",
    )

    private val LIGHTNING: List<String> = listOf(
        "....XX.",
        "...XX..",
        "..XXX..",
        "XXXXX..",
        "..XXX..",
        "..XX...",
        ".XX....",
    )

    private val PAW: List<String> = listOf(
        ".X...X.",
        "XXXXXXX",
        "XX.X.XX",
        "XXXXXXX",
        ".XXXXX.",
        "..XXX..",
        ".......",
    )

    private val ART: Map<String, List<String>> = mapOf(
        "bell" to BELL,
        "heart" to HEART,
        "star" to STAR,
        "message" to MESSAGE,
        "envelope" to ENVELOPE,
        "lightning" to LIGHTNING,
        "paw" to PAW,
    )

    /** All library glyph ids, stable order for pickers/previews. */
    val glyphIds: List<String> = ART.keys.toList()

    /** The string bitmap for [glyphId], or null for unknown ids / the procedural [DEFAULT_GLYPH_ID]. */
    fun definition(glyphId: String): List<String>? = ART[glyphId]

    fun isValid(glyphId: String): Boolean =
        glyphId == DEFAULT_GLYPH_ID || ART.containsKey(glyphId) ||
            GlyphCustomGlyphs.isCustomGlyphId(glyphId)

    /** Rules-JSON sanitization: an unknown/blank id never breaks rendering, it becomes the pulse. */
    fun safeGlyphId(glyphId: String?): String =
        if (glyphId != null && isValid(glyphId)) glyphId else DEFAULT_GLYPH_ID

    /**
     * The procedural fallback glyph: a filled disk with a dark rim, computable at any matrix
     * size — this is what unknown glyph ids and "any notification" flashes render.
     */
    fun renderPulse(matrixSize: Int): IntArray {
        val size = matrixSize.coerceAtLeast(1)
        val grid = IntArray(size * size)
        val center = (size - 1) / 2.0
        val radius = maxOf(size / 2.0 - 0.6, 0.6)
        val rimInner = radius - 0.9
        for (y in 0 until size) {
            for (x in 0 until size) {
                val d = distance(x.toDouble(), y.toDouble(), center, center)
                grid[y * size + x] = when {
                    d <= rimInner -> MAX_BRIGHTNESS
                    d <= radius -> MAX_BRIGHTNESS / 2
                    else -> 0
                }
            }
        }
        return grid
    }

    /**
     * Composites [glyphId] centered onto a blank [matrixSize]×[matrixSize] grid at [brightness]
     * (clamped 0..255). Unknown ids render the default pulse. The glyph is bounds-clamped, so
     * art larger than the matrix renders its central crop instead of throwing.
     */
    fun render(glyphId: String, matrixSize: Int, brightness: Int = MAX_BRIGHTNESS): IntArray {
        val size = matrixSize.coerceAtLeast(1)
        if (!isValid(glyphId) || glyphId == DEFAULT_GLYPH_ID) return renderPulse(size)
        val art = ART.getValue(glyphId)
        val clamped = brightness.coerceIn(0, MAX_BRIGHTNESS)
        val grid = IntArray(size * size)
        val artHeight = art.size
        val artWidth = art.firstOrNull()?.length ?: 0
        val offsetX = (size - artWidth) / 2
        val offsetY = (size - artHeight) / 2
        for (ay in 0 until artHeight) {
            val gy = ay + offsetY
            if (gy < 0 || gy >= size) continue
            val row = art[ay]
            for (ax in 0 until artWidth) {
                val gx = ax + offsetX
                if (gx < 0 || gx >= size) continue
                if (row[ax] == 'X') grid[gy * size + gx] = clamped
            }
        }
        return grid
    }

    /**
     * The physical test frame: EVERY pixel at FULL brightness (255) for a [matrixSize]×[matrixSize]
     * matrix — "Test matrix" in settings flashes this for the configured duration so the matrix
     * can be verified to physically light. Pure; asserted pixel-complete in unit tests.
     */
    fun renderTestAllOn(matrixSize: Int): IntArray {
        val size = matrixSize.coerceAtLeast(1)
        return IntArray(size * size) { MAX_BRIGHTNESS }
    }

    private fun distance(x: Double, y: Double, cx: Double, cy: Double): Double {
        val dx = x - cx
        val dy = y - cy
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }
}
