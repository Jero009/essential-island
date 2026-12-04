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
import com.jero009.essentialisland.ui.components.DeviceBatteryLevel
import com.jero009.essentialisland.ui.components.batterySegmentColor
import com.jero009.essentialisland.ui.components.batteryVisualColor
import com.jero009.essentialisland.ui.components.vivid
import com.jero009.essentialisland.ui.components.resolveBatteryVisual
import com.jero009.essentialisland.ui.theme.DIM_FRACTION
import com.jero009.essentialisland.ui.theme.NothingSpec
import com.jero009.essentialisland.ui.theme.darken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun everyBatteryStateDrawsTheUserColourExceptLow() {
        val user = Color(0xFF10B981)
        // The state is told by the icon and the pulse, not by a hue — except LOW, which is the
        // spec's SIGNAL accent (colour as alarm on the low-battery threshold).
        BatteryVisual.entries.filter { it != BatteryVisual.Low }.forEach { visual ->
            assertEquals(vivid(user), batteryVisualColor(visual, user))
        }
        assertEquals(Color(NothingSpec.SIGNAL_RED), batteryVisualColor(BatteryVisual.Low, user))
        // A custom signal pick flows through.
        assertEquals(Color(0xFF112233), batteryVisualColor(BatteryVisual.Low, user, signal = Color(0xFF112233)))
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
    fun stripFillsFromTheLeft() {
        // 87% on eight segments: the seven leading cells are lit, the far (last) segment is dark.
        assertEquals(
            List(7) { BatterySegmentKind.Lit } + BatterySegmentKind.Unlit,
            BatteryGlyphStripRules.segmentStates(0.87f, isLow = false)
        )
    }

    @Test
    fun lowBatteryTurnsTheLeadingSegmentRed() {
        // 20% on eight segments, low: two cells within the level, the leading one is the red accent.
        val states = BatteryGlyphStripRules.segmentStates(0.20f, isLow = true)
        assertEquals(8, states.size)
        assertEquals(BatterySegmentKind.Red, states.first())
        assertEquals(BatterySegmentKind.Lit, states[1])
        assertEquals(BatterySegmentKind.Unlit, states.last())
        // Not low: the same level has no red accent.
        assertEquals(BatterySegmentKind.Lit, BatteryGlyphStripRules.segmentStates(0.20f, isLow = false).first())
    }

    @Test
    fun belowEverySegmentTheLeadingStaysTheRedAccent() {
        // 1% lights exactly one cell, and low battery makes that leading cell the red accent.
        val states = BatteryGlyphStripRules.segmentStates(0.01f, isLow = true)
        assertEquals(BatterySegmentKind.Red, states.first())
        assertEquals(BatterySegmentKind.Unlit, states.last())
        assertTrue(states.drop(1).all { it == BatterySegmentKind.Unlit })
        // No charge at all: the leading cell stays a dim red accent, never a lit white one.
        assertEquals(
            BatterySegmentKind.RedDim,
            BatteryGlyphStripRules.segmentStates(0f, isLow = true).first()
        )
    }

    @Test
    fun miniStripUsesItsOwnSegmentCount() {
        // The collapsed pill reads five segments; 49% lights two of them, filling from the leading edge.
        val states = BatteryGlyphStripRules.segmentStates(0.49f, isLow = false, segments = 5)
        assertEquals(5, states.size)
        assertEquals(2, states.count { it == BatterySegmentKind.Lit })
        assertEquals(BatterySegmentKind.Lit, states.first())
        assertEquals(BatterySegmentKind.Unlit, states.last())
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
        // The low accent is the spec's SIGNAL role (Nothing red by default), kept red on both
        // looks; the dim variant is the ramp's darkened step, still red (never grey ink).
        assertEquals(Color(NothingSpec.SIGNAL_RED), batterySegmentColor(BatterySegmentKind.Red, isLight = false))
        assertEquals(Color(NothingSpec.SIGNAL_RED), batterySegmentColor(BatterySegmentKind.Red, isLight = true))
        val dim = batterySegmentColor(BatterySegmentKind.RedDim, isLight = false)
        assertEquals(Color(darken(NothingSpec.SIGNAL_RED, DIM_FRACTION)), dim)
        assertTrue("dim is darker than the lit red", dim != batterySegmentColor(BatterySegmentKind.Red, isLight = false))
        // A custom signal pick flows through too.
        assertEquals(Color(0xFF123456), batterySegmentColor(BatterySegmentKind.Red, isLight = true, signal = Color(0xFF123456)))
    }

    // --- The connected device's battery (Bluetooth card indicator) ---

    @Test
    fun deviceBatteryResolvesFromTheCardProgress() {
        // The adapter's read: progress 1..100 with a 100 scale wins outright.
        assertEquals(82, DeviceBatteryLevel.resolve(82, 100, "Earbuds connected"))
        assertEquals(1, DeviceBatteryLevel.resolve(1, 100, null))
    }

    @Test
    fun deviceBatteryFallsBackToThePercentInTheText() {
        assertEquals(64, DeviceBatteryLevel.resolve(0, 0, "Earbuds connected • 64%"))
        assertEquals(64, DeviceBatteryLevel.resolve(-1, 0, "Headphones connected • 64%"))
    }

    @Test
    fun deviceBatteryWithNoLevelIsOmittedNotZero() {
        // No progress, no percent in the text: the indicator is not shown at all.
        assertNull(DeviceBatteryLevel.resolve(0, 0, "Earbuds connected"))
        assertNull(DeviceBatteryLevel.resolve(0, 0, null))
        assertNull(DeviceBatteryLevel.resolve(0, 0, ""))
        // Progress 0 with no scale is the monitors' "unknown" placeholder, not a real 0%.
        assertNull(DeviceBatteryLevel.resolve(0, 100, "Earbuds connected"))
    }

    @Test
    fun deviceBatteryClampsOutOfRangeTextPercents() {
        assertEquals(100, DeviceBatteryLevel.resolve(0, 0, "connected • 250%"))
        assertEquals(0, DeviceBatteryLevel.resolve(0, 0, "connected • 0%"))
    }
}
