/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui

import androidx.compose.ui.graphics.Color
import com.jero009.essentialisland.ui.components.BatterySegmentKind
import com.jero009.essentialisland.ui.components.BatteryGlyphStripRules
import com.jero009.essentialisland.ui.components.BatteryVisual
import com.jero009.essentialisland.ui.components.batterySegmentColor
import com.jero009.essentialisland.ui.components.batteryVisualColor
import com.jero009.essentialisland.ui.components.vivid
import com.jero009.essentialisland.ui.components.resolveBatteryVisual
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryVisualTest {
    @Test
    fun categoryDecidesTheState() {
        assertEquals(BatteryVisual.PluggedIn, resolveBatteryVisual("battery_plugged_in", "Plugged in", 15f))
        assertEquals(BatteryVisual.PluggedOut, resolveBatteryVisual("battery_plugged_out", "Unplugged", 80f))
        assertEquals(BatteryVisual.Full, resolveBatteryVisual("battery_full", "Fully Charged", 100f))
        assertEquals(BatteryVisual.Low, resolveBatteryVisual("battery_low", "Low Battery", 15f))
        assertEquals(BatteryVisual.Saver, resolveBatteryVisual("battery_saver", "Battery Saver ON", 60f))
    }

    @Test
    fun unpluggingAtLowPercentStaysUnplugged() {
        assertEquals(BatteryVisual.PluggedOut, resolveBatteryVisual("battery_plugged_out", "Unplugged", 12f))
    }

    @Test
    fun unknownCategoryFallsBackToTitleAndPercent() {
        assertEquals(BatteryVisual.Saver, resolveBatteryVisual(null, "Battery Saver ON", 60f))
        assertEquals(BatteryVisual.Low, resolveBatteryVisual(null, "Battery", 10f))
        assertEquals(BatteryVisual.PluggedIn, resolveBatteryVisual(null, "Battery", 60f))
    }

    @Test
    fun unpluggedLowAndSaverUseTheirOwnColours() {
        val user = Color(0xFF10B981)
        // PluggedIn and Full show the user's colour, brightened (see vividKeepsHueAndRaisesBrightness).
        assertEquals(vivid(user), batteryVisualColor(BatteryVisual.PluggedIn, user))
        assertEquals(vivid(user), batteryVisualColor(BatteryVisual.Full, user))
        assertNotEquals(user, batteryVisualColor(BatteryVisual.PluggedOut, user))
        assertNotEquals(user, batteryVisualColor(BatteryVisual.Low, user))
        assertNotEquals(user, batteryVisualColor(BatteryVisual.Saver, user))
    }

    @Test
    fun vividKeepsHueAndRaisesBrightness() {
        val dull = Color(0xFF10B981)
        val bright = vivid(dull)
        assertEquals(0.96f, maxOf(bright.red, bright.green, bright.blue), 0.01f)
        // Same hue family: green still leads, blue is still above red.
        assertTrue(bright.green > bright.blue && bright.blue > bright.red)
        // Already bright stays bright; grey stays grey; alpha is kept.
        assertEquals(1f, maxOf(vivid(Color.White).red, 0f), 0.001f)
        assertEquals(vivid(Color(0xFF808080)).red, vivid(Color(0xFF808080)).blue, 0.001f)
        // Colour alpha is stored in 8 bits (0.5 becomes 128/255), so allow one step of rounding.
        assertEquals(0.5f, vivid(dull.copy(alpha = 0.5f)).alpha, 0.005f)
    }

    // --- The segmented glyph light strip (Nothing Phone battery gauge) ---

    @Test
    fun litSegmentsRoundToTheNearestSegment() {
        // 8 segments: 0% none, 1% still one, 49% four, 87% seven, 100% all eight.
        assertEquals(0, BatteryGlyphStripRules.litSegments(0f))
        assertEquals(1, BatteryGlyphStripRules.litSegments(0.01f))
        assertEquals(4, BatteryGlyphStripRules.litSegments(0.49f))
        assertEquals(7, BatteryGlyphStripRules.litSegments(0.87f))
        assertEquals(8, BatteryGlyphStripRules.litSegments(1f))
        // Out-of-range levels clamp instead of breaking the strip.
        assertEquals(8, BatteryGlyphStripRules.litSegments(1.5f))
        assertEquals(0, BatteryGlyphStripRules.litSegments(-0.5f))
    }

    @Test
    fun stripFillsFromTheBottom() {
        // 87% on eight segments: the top segment is dark, the bottom seven are lit.
        assertEquals(
            listOf(BatterySegmentKind.Unlit) + List(7) { BatterySegmentKind.Lit },
            BatteryGlyphStripRules.segmentStates(0.87f, isLow = false)
        )
    }

    @Test
    fun lowBatteryTurnsTheBottomSegmentRed() {
        // 20% on eight segments, low: two bottom cells within the level, the bottom one is the red accent.
        val states = BatteryGlyphStripRules.segmentStates(0.20f, isLow = true)
        assertEquals(8, states.size)
        assertEquals(BatterySegmentKind.Red, states.last())
        assertEquals(BatterySegmentKind.Lit, states[6])
        assertEquals(BatterySegmentKind.Unlit, states.first())
        // Not low: the same level has no red accent.
        assertEquals(BatterySegmentKind.Lit, BatteryGlyphStripRules.segmentStates(0.20f, isLow = false).last())
    }

    @Test
    fun belowEverySegmentTheBottomStaysADimRedAccent() {
        // 1% lights exactly one cell, and low battery makes that bottom cell the red accent.
        val states = BatteryGlyphStripRules.segmentStates(0.01f, isLow = true)
        assertEquals(BatterySegmentKind.Red, states.last())
        assertEquals(BatterySegmentKind.Unlit, states.first())
        assertTrue(states.dropLast(1).all { it == BatterySegmentKind.Unlit })
    }

    @Test
    fun miniStripUsesItsOwnSegmentCount() {
        // The collapsed pill reads five segments; 49% lights two of them, filling from the low end.
        val states = BatteryGlyphStripRules.segmentStates(0.49f, isLow = false, segments = 5)
        assertEquals(5, states.size)
        assertEquals(2, states.count { it == BatterySegmentKind.Lit })
        assertEquals(BatterySegmentKind.Unlit, states.first())
        assertEquals(BatterySegmentKind.Lit, states.last())
    }

    @Test
    fun lowThresholdMatchesTheVisualRules() {
        assertTrue(BatteryGlyphStripRules.isLow(20f))
        assertTrue(BatteryGlyphStripRules.isLow(5f))
        assertTrue(!BatteryGlyphStripRules.isLow(21f))
        // Same threshold as the card's low-battery state.
        assertEquals(resolveBatteryVisual(null, "Battery", 20f), BatteryVisual.Low)
        assertTrue(!BatteryGlyphStripRules.isLow(21f))
    }

    @Test
    fun segmentColoursFollowBothThemeLooks() {
        // Lit cells are the monochrome ink: white on dark, near-black on light.
        assertEquals(Color.White, batterySegmentColor(BatterySegmentKind.Lit, isLight = false))
        assertEquals(Color(0xFF0A0A0A), batterySegmentColor(BatterySegmentKind.Lit, isLight = true))
        // Unlit cells are dim in both looks, clearly quieter than the lit ink.
        assertTrue(batterySegmentColor(BatterySegmentKind.Unlit, isLight = false).alpha < 1f)
        assertTrue(batterySegmentColor(BatterySegmentKind.Unlit, isLight = true).alpha < 1f)
        // The low accent is the danger red in both looks; the dim variant keeps the hue, drops the alpha.
        assertEquals(Color(0xFFD71921), batterySegmentColor(BatterySegmentKind.Red, isLight = false))
        assertEquals(Color(0xFFB91C1C), batterySegmentColor(BatterySegmentKind.Red, isLight = true))
        assertEquals(
            batterySegmentColor(BatterySegmentKind.Red, isLight = false).copy(alpha = 0.40f),
            batterySegmentColor(BatterySegmentKind.RedDim, isLight = false)
        )
    }
}
