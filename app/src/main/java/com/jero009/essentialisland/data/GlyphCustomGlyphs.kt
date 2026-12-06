/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * A user-drawn glyph (the "Custom" tab of Choose-an-icon). Stored as JSON in
 * SmartIslandSettings (`customGlyphsJson`), following the glyph-rules JSON pattern:
 * org.json only, `opt*` accessors, clamps, corrupt input never throws, cap on the list.
 *
 * Rules reference a custom glyph as `glyphId = "custom:<id>"`. A rule whose custom glyph was
 * deleted renders NOTHING on the matrix (silent) — the same policy as unmatched notifications;
 * resolution is [GlyphCustomGlyphs.resolveLitGrid].
 */
data class GlyphCustomGlyph(
    val id: String,
    val name: String,
    /** Exactly [GRID_SIZE]x[GRID_SIZE] = 169 ints, each 0 or 1, row-major top-left origin. */
    val grid: IntArray,
    val createdAt: Long = 0L,
) {
    companion object {
        const val GRID_SIZE: Int = 13
        const val MAX_GLYPHS: Int = 50
        const val MAX_NAME_LENGTH: Int = 60
        const val ID_PREFIX: String = "custom:"

        fun newId(nowMs: Long = System.currentTimeMillis()): String = "g$nowMs-${nextIdCounter++}"

        private var nextIdCounter: Int = 0
    }

    /** The rule-facing glyph id (`custom:<id>`). */
    fun ruleGlyphId(): String = ID_PREFIX + id

    override fun equals(other: Any?): Boolean =
        other is GlyphCustomGlyph && other.id == id && other.name == name &&
            other.createdAt == createdAt && other.grid.contentEquals(grid)

    override fun hashCode(): Int = id.hashCode() * 31 + grid.contentHashCode()
}

object GlyphCustomGlyphs {

    /** Stable prefix stored in rule JSON for user-drawn glyphs (see [GlyphCustomGlyph.ID_PREFIX]). */
    const val ID_PREFIX: String = GlyphCustomGlyph.ID_PREFIX

    fun isCustomGlyphId(glyphId: String): Boolean = glyphId.startsWith(ID_PREFIX)

    /** Strips the `custom:` prefix; a plain id passes through unchanged. */
    fun rawId(glyphId: String): String = glyphId.removePrefix(ID_PREFIX)

    /** Sanitized criterion/name string: trimmed, length-capped, non-blank. */
    private fun safeName(raw: String): String =
        raw.trim().take(GlyphCustomGlyph.MAX_NAME_LENGTH).ifBlank { "" }

    /** Coerces any int to a 0/1 pixel. */
    private fun pixel(raw: Int): Int = if (raw >= 1) 1 else 0

    /**
     * Validates/clamps one glyph. Wrong grid size is REPAIRED only when it can be losslessly
     * reshaped (same cell count); any other size mismatch skips the entry entirely.
     */
    fun glyphFromJson(obj: JSONObject, fallbackId: String): GlyphCustomGlyph? {
        val id = obj.optString("id", fallbackId).ifBlank { return null }
        val expected = GlyphCustomGlyph.GRID_SIZE * GlyphCustomGlyph.GRID_SIZE
        val arr = obj.optJSONArray("grid")
        // Missing grid repairs to an all-dark glyph; a WRONG-SIZED grid skips the entry.
        if (arr != null && arr.length() != expected) return null
        val grid = IntArray(expected) { i -> pixel(arr?.optInt(i, 0) ?: 0) }
        return GlyphCustomGlyph(
            id = id,
            name = safeName(obj.optString("name", "")),
            grid = grid,
            createdAt = obj.optLong("createdAt", 0L).coerceAtLeast(0L),
        )
    }

    fun glyphToJson(glyph: GlyphCustomGlyph): JSONObject {
        val obj = JSONObject()
        obj.put("id", glyph.id.take(GlyphCustomGlyph.MAX_NAME_LENGTH))
        obj.put("name", safeName(glyph.name))
        obj.put("createdAt", glyph.createdAt.coerceAtLeast(0L))
        val arr = JSONArray()
        glyph.grid.take(GlyphCustomGlyph.GRID_SIZE * GlyphCustomGlyph.GRID_SIZE).forEach { arr.put(pixel(it)) }
        obj.put("grid", arr)
        return obj
    }

    fun listToJsonString(glyphs: List<GlyphCustomGlyph>): String {
        val arr = JSONArray()
        glyphs.take(GlyphCustomGlyph.MAX_GLYPHS).forEach { arr.put(glyphToJson(it)) }
        return arr.toString()
    }

    /** NEVER throws: corrupt JSON / wrong shapes degrade to an empty list, broken entries skip. */
    fun parse(json: String?): List<GlyphCustomGlyph> {
        if (json.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val result = ArrayList<GlyphCustomGlyph>(minOf(arr.length(), GlyphCustomGlyph.MAX_GLYPHS))
        for (i in 0 until arr.length()) {
            if (result.size >= GlyphCustomGlyph.MAX_GLYPHS) break
            val obj = arr.optJSONObject(i) ?: continue
            runCatching { glyphFromJson(obj, fallbackId = "recovered-$i") }.getOrNull()?.let { result.add(it) }
        }
        return result
    }

    /** The stored glyph for a rule-facing glyphId ("custom:x" or plain), or null when missing/deleted. */
    fun find(customs: List<GlyphCustomGlyph>, glyphId: String): GlyphCustomGlyph? =
        customs.firstOrNull { it.id == rawId(glyphId) }

    /**
     * Renders a custom glyph at [matrixSize] via nearest-neighbour scaling from the stored
     * 13×13 grid (identity at 13). Pure — the same path the coordinator uses.
     */
    fun renderScaled(glyph: GlyphCustomGlyph, matrixSize: Int, brightness: Int): IntArray =
        scaleGrid(glyph.grid, GlyphCustomGlyph.GRID_SIZE, matrixSize, brightness)

    /**
     * Nearest-neighbour scaling of an n×n 0/1 grid to [toSize]² with [brightness] applied to
     * lit cells. Pure; used by the coordinator's manual test flash for arbitrary grids.
     */
    fun scaleGrid(grid: IntArray, fromSize: Int, toSize: Int, brightness: Int): IntArray {
        val from = fromSize.coerceAtLeast(1)
        val to = toSize.coerceAtLeast(1)
        val clamped = brightness.coerceIn(0, 255)
        if (grid.size != from * from) return IntArray(to * to)
        val out = IntArray(to * to)
        for (y in 0 until to) {
            val srcY = (y * from) / to
            for (x in 0 until to) {
                val srcX = (x * from) / to
                out[y * to + x] = grid[srcY * from + srcX] * clamped
            }
        }
        return out
    }

    /** True when a grid has no lit pixels (draw screen: disable the test flash). */
    fun isEmptyGrid(grid: IntArray): Boolean = grid.all { it <= 0 }

    /**
     * Resolution for the coordinator: the lit grid for a rule glyph id, or NULL when the glyph
     * is a custom id that no longer exists (rule renders silent — same policy as unmatched).
     * Non-custom ids return null here; the caller falls back to the built-in library.
     */
    fun resolveLitGrid(glyphId: String, customs: List<GlyphCustomGlyph>, matrixSize: Int, brightness: Int): IntArray? {
        if (!isCustomGlyphId(glyphId)) return null
        val glyph = find(customs, glyphId) ?: return null
        return renderScaled(glyph, matrixSize, brightness)
    }
}
