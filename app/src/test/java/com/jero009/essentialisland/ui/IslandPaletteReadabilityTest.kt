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


    // --- The v1.28.1 bug class: expanded message/notification cards rendered BLACK TEXT on the
    // --- flat dark card. The palette's ink tokens are per-look, so the guard they must pass is
    // --- against THIS look's card surface (palette.surface — the surface the card's own backdrop
    // --- paints). Title, body, timestamp and muted captions are asserted on both looks below; if
    // --- a token is ever changed to a colour unreadable on its own surface, these fail.

    @Test
    fun messageCardInkReadsOnTheDarkCardSurface() {
        val card = dark.surface
        for (token in listOf(dark.text, dark.textSecondary, dark.textTertiary, dark.textMuted)) {
            assertTrue(
                "ink token ${token} must clear 4.5:1 on the dark card surface",
                dark.contrastRatio(token, card) >= 4.5f
            )
        }
    }

    @Test
    fun messageCardInkReadsOnTheLightCardSurface() {
        val card = light.surface
        for (token in listOf(light.text, light.textSecondary, light.textTertiary, light.textMuted)) {
            assertTrue(
                "ink token ${token} must clear 4.5:1 on the light card surface",
                light.contrastRatio(token, card) >= 4.5f
            )
        }
    }

    @Test
    fun theCardSurfaceIsNeverAMixOfTheTwoLooks() {
        // The pairing invariant behind the fix: the card backdrop and the ink come from ONE
        // palette. The dark look's surface is the flat black; the light look's is pale — never a
        // dark surface under the light look's black ink (or white ink under a pale surface).
        assertTrue(dark.contrastRatio(dark.text, dark.surface) >= 4.5f)
        assertTrue(light.contrastRatio(light.text, light.surface) >= 4.5f)
    }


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
    fun glyphPickerTilePixelsAndConnectorLineRead() {
        // The "Choose an icon" picker draws dim grey pixels on a theme-derived tile panel
        // (surfaceVariant at 45% over the page background); the rule editor's connector lines
        // and rule-card dividers are ink at 35% over the page. Both must stay visible on BOTH
        // looks (no black on black / white on white).
        val dimPixel = Color(0xFF6A6A6A)
        val darkPanel = composited(Color(0xFF1B1B1B).copy(alpha = 0.45f), Color(0xFF000000))
        val lightPanel = composited(Color(0xFFF1F1F1).copy(alpha = 0.45f), Color(0xFFF1F1F1))
        assertTrue(
            "dim picker pixel reads on the dark tile panel",
            dark.contrastRatio(dimPixel, darkPanel) >= MIN_TEXT_CONTRAST,
        )
        assertTrue(
            "dim picker pixel reads on the light tile panel",
            light.contrastRatio(dimPixel, lightPanel) >= MIN_TEXT_CONTRAST,
        )
        val darkConnector = composited(Color.White.copy(alpha = 0.35f), Color(0xFF000000))
        val lightConnector = composited(Color(0xFF0A0A0A).copy(alpha = 0.35f), Color(0xFFF1F1F1))
        assertTrue(
            "connector line reads on the dark page",
            dark.contrastRatio(darkConnector, Color(0xFF000000)) >= MIN_TEXT_CONTRAST,
        )
        assertTrue(
            "connector line reads on the light page",
            light.contrastRatio(lightConnector, Color(0xFFF1F1F1)) >= MIN_TEXT_CONTRAST,
        )
    }

    @Test
    fun glyphMatrixAccentsReadOnTheirPanelAndBothIslandLooks() {
        // Glyph Matrix (Phase 3) colored elements, per the standing no-black-on-black rule:
        // the debug preview draws dark lit cells on its own light panel (never theme-dependent),
        // the glyph-picker selection ring and the capability-banner accent are NothingRed.
        val preview = com.jero009.essentialisland.ui.components.GlyphMatrixPreviewColors
        listOf(dark, light).forEach { look ->
            val lookName = if (look === dark) "dark" else "light"
            assertTrue(
                "preview lit cell reads on the panel ($lookName)",
                look.contrastRatio(preview.lit, preview.panel) >= IslandPalette.MIN_ACCENT_CONTRAST,
            )
            assertTrue(
                "selection ring reads on the preview panel ($lookName)",
                look.contrastRatio(preview.selectionRing, preview.panel) >= IslandPalette.MIN_ACCENT_CONTRAST,
            )
            assertTrue(
                "banner/ring red reads on the $lookName island surface",
                look.contrastRatio(preview.selectionRing, look.surface) >= IslandPalette.MIN_ACCENT_CONTRAST,
            )
            assertTrue(
                "NothingRed banner accent reads on the $lookName island surface",
                look.contrastRatio(NothingRed, look.surface) >= IslandPalette.MIN_ACCENT_CONTRAST,
            )
        }
    }

    @Test
    fun glyphMatrixIllustrationAndChipsRead() {
        // The phone-back illustration: lit glyph pixels must read on the dark matrix panel.
        val illustration = com.jero009.essentialisland.ui.sections.GlyphMatrixIllustrationColors
        val preview = com.jero009.essentialisland.ui.components.GlyphMatrixPreviewColors
        assertTrue(
            "illustration lit dot reads on the matrix panel",
            dark.contrastRatio(illustration.litDot, illustration.matrixBg) >= IslandPalette.MIN_ACCENT_CONTRAST,
        )
        // Contact-letter chips: near-black letter on the WHITE circle (screenshot 2), readable
        // over both surfaces where the circle meets the card.
        listOf(true, false).forEach { isDark ->
            val look = if (isDark) dark else light
            val lookName = if (isDark) "dark" else "light"
            assertTrue(
                "letter reads on the white chip ($lookName)",
                look.contrastRatio(preview.chipLetter, preview.chipBg) >= IslandPalette.MIN_ACCENT_CONTRAST,
            )
        }
    }

    @Test
    fun glyphEditorDrawingSurfaceReads() {
        // The draw screen reuses the preview constants: lit pixel vs the light panel must clear
        // the accent bar, and the grid guide lines must stay visible (text floor).
        val preview = com.jero009.essentialisland.ui.components.GlyphMatrixPreviewColors
        assertTrue(
            "drawn pixel reads on the editor panel",
            dark.contrastRatio(preview.lit, preview.panel) >= IslandPalette.MIN_ACCENT_CONTRAST,
        )
        assertTrue(
            "grid guide lines stay visible on the editor panel",
            dark.contrastRatio(preview.border, preview.panel) >= MIN_TEXT_CONTRAST,
        )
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
            // Filled text-field insets (the settings text fields compose on surfaceContainerHighest).
            assertReadable("$look onSurface/surfaceContainerHighest", s.onSurface, s.surfaceContainerHighest)
            assertReadable("$look onSurfaceVariant/surfaceContainerHighest", s.onSurfaceVariant, s.surfaceContainerHighest)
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
