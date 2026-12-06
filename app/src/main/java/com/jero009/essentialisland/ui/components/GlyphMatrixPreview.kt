/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.jero009.essentialisland.model.GlyphGlyphLibrary

/**
 * Fixed preview colors, extracted so [com.jero009.essentialisland.ui.IslandPaletteReadabilityTest]
 * can hold the no-black-on-black guarantee: dark lit cells on a light panel read in BOTH island
 * looks, and the selection ring reads on the panel and on both island surfaces.
 */
object GlyphMatrixPreviewColors {
    val panel = Color(0xFFEDEBE6)
    val lit = Color(0xFF151515)
    val border = Color(0xFF9A968E)
    val selectionRing = Color(0xFFD71921)
    /** Contact-letter chips: white circle, near-black letter (screenshot 2). */
    val chipBg = Color(0xFFF2F1EE)
    val chipLetter = Color(0xFF161616)
}

/**
 * Renders a Glyph Matrix brightness grid (row-major, 0..255 per cell, top-left origin) as an
 * on-screen grid — the debug surface that lets every matrix frame be developed and verified on
 * the emulator, which has no physical matrix. The panel keeps its own fixed light background
 * with dark lit cells and dark borders, so the preview is readable in BOTH island looks
 * (no black on black) regardless of the surrounding theme.
 */
@Composable
fun GlyphMatrixPreview(
    grid: IntArray,
    matrixSize: Int,
    modifier: Modifier = Modifier,
) {
    val panelColor = GlyphMatrixPreviewColors.panel
    val litColor = GlyphMatrixPreviewColors.lit
    val border = GlyphMatrixPreviewColors.border

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, border.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val n = matrixSize.coerceAtLeast(1)
            val cell = size.width / n
            drawRect(color = panelColor)
            for (y in 0 until n) {
                for (x in 0 until n) {
                    val brightness = grid.getOrNull(y * n + x)?.coerceIn(0, 255) ?: 0
                    if (brightness <= 0) continue
                    drawRect(
                        color = litColor.copy(alpha = brightness / 255f),
                        topLeft = Offset(x * cell, y * cell),
                        size = Size(cell, cell),
                    )
                }
            }
            // Cell borders drawn AFTER cells so the grid stays legible when fully lit.
            for (i in 1 until n) {
                drawLine(border.copy(alpha = 0.35f), Offset(i * cell, 0f), Offset(i * cell, size.height))
                drawLine(border.copy(alpha = 0.35f), Offset(0f, i * cell), Offset(size.width, i * cell))
            }
            drawRect(color = border.copy(alpha = 0.6f), style = Stroke(width = 1.dp.toPx()))
        }
    }
}

/**
 * Developer preview card: every built-in library glyph as a tappable thumbnail plus a large
 * selected preview, all rendered by [GlyphMatrixPreview] at the Phone (4a) Pro's 13×13 so the
 * actual art proportions are what gets eyeballed before any device exists.
 */
@Composable
fun GlyphMatrixPreviewDemoCard(modifier: Modifier = Modifier) {
    val glyphIds = remember { GlyphGlyphLibrary.glyphIds }
    var selected by remember { mutableStateOf(glyphIds.first()) }
    val matrixSize = 13

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            glyphIds.forEach { id ->
                val isSelected = id == selected
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphMatrixPreview(
                        grid = remember(id) { GlyphGlyphLibrary.render(id, matrixSize) },
                        matrixSize = matrixSize,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .border(2.dp, GlyphMatrixPreviewColors.selectionRing, RoundedCornerShape(8.dp)),
                        )
                    }
                }
            }
        }
        GlyphMatrixPreview(
            grid = remember(selected) { GlyphGlyphLibrary.render(selected, matrixSize) },
            matrixSize = matrixSize,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(horizontal = 24.dp),
        )
    }
}
