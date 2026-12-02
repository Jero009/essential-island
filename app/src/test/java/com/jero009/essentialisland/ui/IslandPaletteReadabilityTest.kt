/*
 * Essential Island (2026)
 * Based on SmartIsland © Animesh Gupta — github.com/agupta07505 (GPL-3.0)
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.ui

import androidx.compose.ui.graphics.Color
import com.jero009.essentialisland.ui.expanded.IslandPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The per-card colour readability guard: a stored colour can never render a card unreadable. */
class IslandPaletteReadabilityTest {
    private val dark = IslandPalette.Dark
    private val light = IslandPalette.Light

    @Test
    fun darkPicksRenderAsInkOnTheBlackIsland() {
        // The bug report's stored colours: near-black greys vanish on the black pill.
        assertEquals(dark.accentCyan, dark.readableCardColor(0xFF1A1A1A))
        assertEquals(dark.accentCyan, dark.readableCardColor(0xFF222222))
        assertEquals(dark.accentCyan, dark.readableCardColor(0xFF2E2D2F))
    }

    @Test
    fun neutralDefaultRendersAsInkOnThePaleLook() {
        // The monochrome default is bright grey: unreadable on the light look's pale surface.
        assertEquals(light.accentCyan, light.readableCardColor(0xFFE5E5E5))
        // ... and clearly readable on the black one, where it is kept verbatim.
        assertEquals(Color(0xFFE5E5E5), dark.readableCardColor(0xFFE5E5E5))
    }

    @Test
    fun huesTheUserPickedAreKeptWhenTheyRead() {
        // The old design-pass greens and a custom blue read on both surfaces and survive unchanged.
        assertEquals(Color(0xFF10B981), dark.readableCardColor(0xFF10B981))
        assertEquals(Color(0xFF6366F1), dark.readableCardColor(0xFF6366F1))
        assertEquals(Color(0xFF6366F1), light.readableCardColor(0xFF6366F1))
    }

    @Test
    fun contrastRatioIsMonotonicAndSymmetric() {
        val black = Color.Black
        val white = Color.White
        assertTrue(dark.contrastRatio(black, white) > dark.contrastRatio(black, Color(0xFF1A1A1A)))
        assertEquals(
            dark.contrastRatio(black, Color(0xFF1A1A1A)),
            dark.contrastRatio(Color(0xFF1A1A1A), black),
            0.0001f
        )
        assertEquals(1f, dark.contrastRatio(black, black), 0.0001f)
    }
}
