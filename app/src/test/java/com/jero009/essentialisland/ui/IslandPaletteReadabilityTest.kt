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
    fun callActionColoursKeepTheirHueOnBothLooksAndRead() {
        // Deliberate exception (Jernej): green accept / red decline stay coloured through the
        // monochrome pass and clear the 3:1 surface bar on each look.
        assertEquals(dark.callAccept, dark.readableCardColor(dark.callAccept.toArgbLong()))
        assertEquals(light.callAccept, light.readableCardColor(light.callAccept.toArgbLong()))
        assertEquals(dark.callDecline, dark.readableCardColor(dark.callDecline.toArgbLong()))
        assertEquals(light.callDecline, light.readableCardColor(light.callDecline.toArgbLong()))
        assertTrue(dark.contrastRatio(dark.callAccept, dark.surface) >= IslandPalette.MIN_ACCENT_CONTRAST)
        assertTrue(dark.contrastRatio(dark.callDecline, dark.surface) >= IslandPalette.MIN_ACCENT_CONTRAST)
        assertTrue(light.contrastRatio(light.callAccept, light.surface) >= IslandPalette.MIN_ACCENT_CONTRAST)
        assertTrue(light.contrastRatio(light.callDecline, light.surface) >= IslandPalette.MIN_ACCENT_CONTRAST)
    }

    /** A Compose colour back to its 0xAARRGGBB long, for round-tripping through readableCardColor (no android.graphics on the JVM). */
    private fun Color.toArgbLong(): Long =
        ((alpha * 255).toInt().toLong() shl 24) or
            ((red * 255).toInt().toLong() shl 16) or
            ((green * 255).toInt().toLong() shl 8) or
            (blue * 255).toInt().toLong()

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
