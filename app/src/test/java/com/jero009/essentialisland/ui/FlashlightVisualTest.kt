/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui

import com.jero009.essentialisland.ui.components.FlashlightVisual
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashlightVisualTest {

    @Test
    fun theTorchNeverBreathesFullyDark() {
        // Even at the bottom of the breath the halo and LED stay visible.
        assertEquals(0.45f, FlashlightVisual.glowAlpha(0f), 0.001f)
        // At full breath the glow is solid.
        assertEquals(1f, FlashlightVisual.glowAlpha(1f), 0.001f)
    }

    @Test
    fun theGlowRisesWithTheBreath() {
        assertTrue(FlashlightVisual.glowAlpha(0.2f) < FlashlightVisual.glowAlpha(0.8f))
    }

    @Test
    fun outOfRangeBreathValuesClamp() {
        assertEquals(FlashlightVisual.glowAlpha(0f), FlashlightVisual.glowAlpha(-1f), 0.001f)
        assertEquals(FlashlightVisual.glowAlpha(1f), FlashlightVisual.glowAlpha(2f), 0.001f)
    }

    @Test
    fun statusLineSaysWhetherTheTorchBurns() {
        assertEquals("Torch on", FlashlightVisual.statusLine(isOn = true))
        assertEquals("Torch off", FlashlightVisual.statusLine(isOn = false))
    }
}
