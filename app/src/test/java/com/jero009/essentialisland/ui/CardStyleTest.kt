/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui

import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.ui.expanded.CARD_SCRIM_SCALE
import org.junit.Assert.assertEquals
import org.junit.Test

class CardStyleTest {
    private val base = SmartIslandSettings.Default

    @Test
    fun scrimIsTheFixedNothingValue() {
        assertEquals(0.3f, CARD_SCRIM_SCALE, 0.001f)
    }

    @Test
    fun seeThroughBlurIsOffByDefault() {
    }
}
