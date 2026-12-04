/*
 * Essential Island (2026)
 * Based on SmartIsland © Animesh Gupta — github.com/agupta07505 (GPL-3.0)
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.ui

import androidx.compose.ui.graphics.Color
import com.jero009.essentialisland.ui.expanded.IslandPalette
import com.jero009.essentialisland.ui.theme.DIM_FRACTION
import com.jero009.essentialisland.ui.theme.PRESSED_FRACTION
import com.jero009.essentialisland.ui.theme.darken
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

    // --- The standing "no black on black" rule (Jernej): no text, icon or chip may render in a
    // --- colour unreadable against its background, on either look. The app theme's foreground /
    // --- background pairs and the island palette's tokens are swept below; the notification rows
    // --- (demo and history) draw exactly these onSurface / onSurfaceVariant pairs.

    /** Composite [fg] over [bg] respecting alpha — what drawing the pair actually produces. */
    private fun composited(fg: Color, bg: Color): Color = Color(
        red = fg.red * fg.alpha + bg.red * (1f - fg.alpha),
        green = fg.green * fg.alpha + bg.green * (1f - fg.alpha),
        blue = fg.blue * fg.alpha + bg.blue * (1f - fg.alpha),
        alpha = 1f
    )

    /** The general readability floor: below 2:1 a colour is effectively invisible on its surface. */
    private val MIN_TEXT_CONTRAST = 2f

    private fun assertReadable(label: String, fg: Color, bg: Color) {
        val ratio = dark.contrastRatio(composited(fg, bg), bg)
        assertTrue("$label reads on its background (got $ratio:1)", ratio >= MIN_TEXT_CONTRAST)
    }

    @Test
    fun everyAppSchemePairReadsOnBothLooks() {
        // The "no black on black" standing rule: sweep every foreground / background pair the app
        // composes with, in both the dark and the light scheme. Any new pair added to a screen must
        // go through these tokens, so this sweep covers it too.
        listOf(true, false).forEach { isDark ->
            val s = nothingColorScheme(isDark)
            val look = if (isDark) "dark" else "light"
            assertReadable("$look onSurface/surface", s.onSurface, s.surface)
            assertReadable("$look onSurface/background", s.onBackground, s.background)
            assertReadable("$look onSurfaceVariant/surface", s.onSurfaceVariant, s.surface)
            assertReadable("$look onSurfaceVariant/surfaceContainer", s.onSurfaceVariant, s.surfaceContainer)
            assertReadable("$look onSurfaceVariant/surfaceContainerHigh", s.onSurfaceVariant, s.surfaceContainerHigh)
            assertReadable("$look onPrimaryContainer/primaryContainer", s.onPrimaryContainer, s.primaryContainer)
            assertReadable("$look onSecondaryContainer/secondaryContainer", s.onSecondaryContainer, s.secondaryContainer)
            assertReadable("$look onTertiaryContainer/tertiaryContainer", s.onTertiaryContainer, s.tertiaryContainer)
            assertReadable("$look onErrorContainer/errorContainer", s.onErrorContainer, s.errorContainer)
            assertReadable("$look onPrimary/primary", s.onPrimary, s.primary)
            assertReadable("$look onSecondary/secondary", s.onSecondary, s.secondary)
            assertReadable("$look onTertiary/tertiary", s.onTertiary, s.tertiary)
            assertReadable("$look onError/error", s.onError, s.error)
            // Filled controls must also be visible against the page.
            assertReadable("$look primary/surface", s.primary, s.surface)
        }
    }

    @Test
    fun islandTextTokensReadOnTheirLookSurface() {
        // The island's own text hierarchy on its surface (black pill on the dark look, pale card on light).
        listOf(dark, light).forEach { p ->
            assertReadable("text/surface", p.text, p.surface)
            assertReadable("textSecondary/surface", p.textSecondary, p.surface)
            assertReadable("textTertiary/surface", p.textTertiary, p.surface)
            assertReadable("textMuted/surface", p.textMuted, p.surface)
            assertReadable("accentCyan/surface", p.accentCyan, p.surface)
            // The action chip pair.
            assertReadable("chipText/chipFill", p.chipText, p.chipFill)
        }
    }

    // --- The Nothing-spec accent roles (ui/theme/NothingColorTokens): every new coloured element
    // --- sweeps both looks against the surface it composes on (the standing rule).

    @Test
    fun signalAccentReadsOnBothLookSurfaces() {
        // The signal red is the low-battery / error / destructive accent; it composes directly on
        // the card surface and as the glyph strip's low segment, in both looks.
        listOf(dark, light).forEach { p ->
            assertReadable("signal/surface", p.danger, p.surface)
            assertReadable("error/surface", Color(p.roles.forLook(p.isLight).error), p.surface)
        }
    }

    @Test
    fun roleEncodingsReadOnBothLookSurfaces() {
        // Data, positive and goal are data encodings; on the pale look they resolve to the spec's
        // darkened twins so they never wash out. Each is guarded like a stored colour, so even a
        // deliberately unreadable user pick draws as ink.
        listOf(dark, light).forEach { p ->
            assertReadable("success/surface", p.success, p.surface)
            assertReadable("goal/surface", Color(p.roles.forLook(p.isLight).goal), p.surface)
            assertReadable("data/surface", Color(p.roles.forLook(p.isLight).data), p.surface)
        }
    }

    @Test
    fun signalRampStepsReadOnBothLookSurfaces() {
        // The dim / pressed ramp steps (used by the glyph strip's unlit red segment and press
        // states) darken, never lighten, and still read against the surface.
        listOf(dark, light).forEach { p ->
            val signal = p.roles.forLook(p.isLight).signal
            val dim = Color(darken(signal, DIM_FRACTION))
            val pressed = Color(darken(signal, PRESSED_FRACTION))
            assertTrue("press darkens", pressed.toArgbLong() < signal)
            assertTrue("dim darkens", dim.toArgbLong() < signal)
            assertReadable("signalDim/surface", dim, p.surface)
            assertReadable("signalPressed/surface", pressed, p.surface)
        }
    }

    @Test
    fun unreadableUserRolePicksFallBackToInk() {
        // A user pick that would go unreadable on a look's surface renders as ink (the readableCardColor
        // guard inside the danger / success tokens): near-black on the dark look, near-surface pale on light.
        listOf(dark, light).forEach { p ->
            val unreadable = if (p.isLight) 0xFFF1F1F1L else 0xFF141414L
            val guarded = IslandPalette.of(p.isLight, p.roles.copy(signal = unreadable))
            assertEquals(p.accentCyan, guarded.danger)
        }
        // Positive on the dark look (the light look darkens custom picks first, so the guard reads
        // the resolved value there).
        val darkGuarded = IslandPalette.of(false, dark.roles.copy(positive = 0xFF141414L))
        assertEquals(dark.accentCyan, darkGuarded.success)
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
