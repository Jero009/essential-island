/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphRuleSummaryTest {

    @Test
    fun allOnTestFrameIsPixelCompleteAtMaxBrightness() {
        listOf(13, 25).forEach { size ->
            val frame = GlyphGlyphLibrary.renderTestAllOn(size)
            assertEquals(size * size, frame.size)
            frame.forEachIndexed { i, b ->
                assertTrue("pixel $i must be 255 at size $size", b == 255)
            }
        }
    }

    @Test
    fun singleContactSingleAppSummary() {
        assertEquals(
            "From Ožbi šušel in Snapchat",
            GlyphRuleSummary.build(listOf("Ožbi šušel"), listOf("Snapchat")),
        )
    }

    @Test
    fun multipleContactsUseAndNMore() {
        assertEquals(
            "From Ožbi šušel and 2 more in Snapchat",
            GlyphRuleSummary.build(listOf("Ožbi šušel", "Nika P", "Carbon"), listOf("Snapchat")),
        )
    }

    @Test
    fun multipleAppsUseAndOtherNApps() {
        assertEquals(
            "From Ožbi šušel and 2 more in Snapchat and other 1 apps",
            GlyphRuleSummary.build(listOf("Ožbi šušel", "Nika P", "Carbon"), listOf("Snapchat", "WhatsApp")),
        )
    }

    @Test
    fun noCriteriaFallBackToAllContactsInAnyApp() {
        assertEquals(
            "From All Contacts in any app",
            GlyphRuleSummary.build(emptyList(), emptyList()),
        )
    }

    @Test
    fun appsOnlyAndContactsOnlyHalvesAreIndependent() {
        assertEquals(
            "From All Contacts in Calendar",
            GlyphRuleSummary.build(emptyList(), listOf("Calendar")),
        )
        assertEquals(
            "From Nika P in any app",
            GlyphRuleSummary.build(listOf("Nika P"), emptyList()),
        )
    }

    @Test
    fun contactInitialsAreUppercaseFirstLettersOneChipPerName() {
        assertEquals(listOf("O", "O", "C"), GlyphRuleChips.initials(listOf("Ožbi šušel", "oana", "070 carbon")))
        assertEquals(listOf("N"), GlyphRuleChips.initials(listOf("Nika P")))
        assertEquals(listOf("U", "K"), GlyphRuleChips.initials(listOf("Urška", "kiki")))
    }

    @Test
    fun blankNamesRenderAQuestionChipInsteadOfAnEmptyCircle() {
        assertEquals(listOf("?", "A"), GlyphRuleChips.initials(listOf("   ", "Aljaž")))
        assertEquals(listOf("?"), GlyphRuleChips.initials(listOf("")))
    }

    @Test
    fun emptyListGivesEmptyChips() {
        assertTrue(GlyphRuleChips.initials(emptyList()).isEmpty())
    }
}
