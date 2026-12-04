/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.theme

import com.jero009.essentialisland.data.SmartIslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Nothing-spec accent roles: fixed defaults, ramp derivation, per-look resolution, hex parsing. */
class NothingColorTokensTest {

    @Test
    fun specDefaultsAreTheDocumentedValues() {
        assertEquals(0xFFD71921L, NothingSpec.SIGNAL_RED)
        assertEquals(0xFFAE141BL, NothingSpec.SIGNAL_RED_DIM)
        assertEquals(0xFFC5171FL, NothingSpec.SIGNAL_RED_PRESSED)
        assertEquals(0xFFFFC700L, NothingSpec.DATA_YELLOW)
        assertEquals(0xFF002F6CL, NothingSpec.DATA_BLUE)
        assertEquals(0xFFE5B300L, NothingSpec.DATA_YELLOW_DIM)
        assertEquals(0xFFF0BB00L, NothingSpec.DATA_YELLOW_PRESSED)
        assertEquals(0xFF22C55EL, NothingSpec.POSITIVE_GREEN)
        assertEquals(0xFF127536L, NothingSpec.POSITIVE_GREEN_LIGHT)
        assertEquals(0xFFFFD700L, NothingSpec.GOAL_GOLD)
        assertEquals(0xFFB8860BL, NothingSpec.GOAL_GOLD_LIGHT)
        assertEquals(0xFFC8102EL, NothingSpec.ERROR_RED)
    }

    @Test
    fun settingsCarryTheSpecDefaults() {
        val s = SmartIslandSettings.Default
        assertEquals("#D71921", s.accentSignalColor)
        assertEquals("#FFC700", s.accentDataColor)
        assertEquals("#22C55E", s.accentPositiveColor)
        assertEquals("#FFD700", s.accentGoalColor)
        assertEquals("#C8102E", s.accentErrorColor)
        assertEquals(AccentRoles.DEFAULTS, AccentRoles.of(s))
    }

    @Test
    fun rampDarkensNeverLightens() {
        val red = accentRamp(NothingSpec.SIGNAL_RED)
        assertTrue("dim is darker than base", red.dim < red.base)
        assertTrue("pressed is darker than base", red.pressed < red.base)
        assertTrue("dim is the darkest step", red.dim < red.pressed)
        val yellow = accentRamp(NothingSpec.DATA_YELLOW)
        assertTrue(yellow.dim < yellow.base && yellow.pressed < yellow.base)
        // Press darkens ~10–15 %, dim ~18–20 % (spec): the derived steps sit between the base and
        // the spec ramp's own dim/pressed constants.
        val redDim = darken(NothingSpec.SIGNAL_RED, DIM_FRACTION)
        val redPressed = darken(NothingSpec.SIGNAL_RED, PRESSED_FRACTION)
        assertTrue(redPressed in (redDim until red.base))
        assertChannelClose(redPressed, NothingSpec.SIGNAL_RED_PRESSED, tolerance = 12)
        assertChannelClose(redDim, NothingSpec.SIGNAL_RED_DIM, tolerance = 6)
    }

    private fun assertChannelClose(got: Long, want: Long, tolerance: Int) {
        listOf(16, 8, 0).forEach { shift ->
            val g = ((got shr shift) and 0xFF).toInt()
            val w = ((want shr shift) and 0xFF).toInt()
            assertTrue("channel $shift: $g vs ${(want and 0xFFFFFFL).toString(16)} (±$tolerance)", Math.abs(g - w) <= tolerance)
        }
    }

    @Test
    fun darkenKeepsAlphaAndZeroFractionIsIdentity() {
        val rgba = 0x80D71921L
        assertEquals(0x80, (darken(rgba, 0.2f) shr 24) and 0xFF)
        assertEquals(rgba, darken(rgba, 0f))
        assertEquals(0xFF000000L, darken(0xFFD71921L, 1f))
    }

    @Test
    fun lightLookDarkensTheGlaringDataEncodingsOnly() {
        val light = AccentRoles.DEFAULTS.forLook(isLight = true)
        // Signal and error stay red on both looks — danger never fades.
        assertEquals(NothingSpec.SIGNAL_RED, light.signal)
        assertEquals(NothingSpec.ERROR_RED, light.error)
        // Positive and goal take the spec's light-mode twins.
        assertEquals(NothingSpec.POSITIVE_GREEN_LIGHT, light.positive)
        assertEquals(NothingSpec.GOAL_GOLD_LIGHT, light.goal)
        // Data yellow derives darker for the pale surface.
        assertTrue(light.data < NothingSpec.DATA_YELLOW)
        // The dark look is verbatim.
        val dark = AccentRoles.DEFAULTS.forLook(isLight = false)
        assertEquals(AccentRoles.DEFAULTS, dark)
    }

    @Test
    fun customPicksResolvePerLookWithoutLosingTheirHue() {
        val custom = AccentRoles(signal = 0xFFD71921, data = 0xFF002F6C, positive = 0xFF123456, goal = 0xFF654321, error = 0xFFC8102E)
        // Unrecognised custom values still darken on the light look (readability), keep hue on dark.
        assertEquals(custom, custom.forLook(false))
        assertTrue(custom.forLook(true).positive < 0xFF123456)
        assertTrue(custom.forLook(true).data < 0xFF002F6C)
        assertTrue(custom.forLook(true).goal < 0xFF654321)
    }

    @Test
    fun hexParsingFallsBackToTheDefault() {
        assertEquals(0xFFD71921L, AccentRoles.parseHex("#D71921", 1L))
        assertEquals(0xFFD71921L, AccentRoles.parseHex("d71921", 1L))
        assertEquals(1L, AccentRoles.parseHex(null, 1L))
        assertEquals(1L, AccentRoles.parseHex("", 1L))
        assertEquals(1L, AccentRoles.parseHex("#ZZZZZZ", 1L))
        assertEquals(1L, AccentRoles.parseHex("#D719", 1L))
        assertEquals(1L, AccentRoles.parseHex("#D719211", 1L))
    }
}
