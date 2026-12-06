/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphCapabilityTest {

    @Test
    fun phone4aProIsSupportedAt13With25111pTarget() {
        val cap = GlyphCapabilityResolver.resolve("Nothing", "A00125111p_device", 20250801L, sdkPresent = true)
        assertTrue(cap.supported)
        assertEquals(13, cap.matrixSize)
        assertEquals(GlyphCapabilityResolver.TARGET_DEVICE_25111P, cap.registerTarget)
        assertNull(cap.reason)
    }

    @Test
    fun phone4aProBelowSystemVersionIsUnsupportedButReportsItsSize() {
        val cap = GlyphCapabilityResolver.resolve("Nothing", "25111p", 20250731L, sdkPresent = true)
        assertFalse(cap.supported)
        assertEquals(13, cap.matrixSize)
        assertNull(cap.registerTarget)
        assertEquals("system_version_too_old", cap.reason)
    }

    @Test
    fun phone3IsSupportedAt25With23112Target() {
        val cap = GlyphCapabilityResolver.resolve("Nothing", "Phone3_23112", 20250801L, sdkPresent = true)
        assertTrue(cap.supported)
        assertEquals(25, cap.matrixSize)
        assertEquals(GlyphCapabilityResolver.TARGET_DEVICE_23112, cap.registerTarget)
    }

    @Test
    fun nonNothingOemIsUnsupportedRegardlessOfModel() {
        val cap = GlyphCapabilityResolver.resolve("samsung", "SM-25111-anything", 20260101L, sdkPresent = true)
        assertFalse(cap.supported)
        assertEquals("not_nothing_device", cap.reason)
        // The fallback size is the 4a Pro's 13 — every consumer stays 4a-Pro-first.
        assertEquals(13, cap.matrixSize)
    }

    @Test
    fun unknownNothingModelIsSupportedAs4aProFirst() {
        // The real Phone (4a) Pro's Build.MODEL does NOT contain "25111" (learned on device):
        // model strings pick the register target, never gate support. Any unrecognized Nothing
        // model defaults to the 4a-Pro-first target.
        val cap = GlyphCapabilityResolver.resolve("Nothing", "future_phone_9", 20250801L, sdkPresent = true)
        assertTrue(cap.supported)
        assertEquals(13, cap.matrixSize)
        assertEquals(GlyphCapabilityResolver.TARGET_DEVICE_25111P, cap.registerTarget)
        assertNull(cap.reason)
    }

    @Test
    fun realWorld4aProModelWithoutThe25111FragmentResolvesTo25111p() {
        // Regression: the shipped whitelist bricked the feature on the actual device.
        val cap = GlyphCapabilityResolver.resolve("Nothing", "A059P", 20260115L, sdkPresent = true)
        assertTrue(cap.supported)
        assertEquals(13, cap.matrixSize)
        assertEquals(GlyphCapabilityResolver.TARGET_DEVICE_25111P, cap.registerTarget)
    }

    @Test
    fun missingGlyphServiceIsUnsupportedEvenOnAKnownDevice() {
        val cap = GlyphCapabilityResolver.resolve("Nothing", "25111p", 20250801L, sdkPresent = false)
        assertFalse(cap.supported)
        assertEquals("glyph_service_unavailable", cap.reason)
        // Still reports the true matrix size so diagnostics can show it.
        assertEquals(13, cap.matrixSize)
    }

    @Test
    fun systemVersionIsExtractedFromLeadingBuildDateDigits() {
        assertEquals(20250801L, GlyphCapabilityResolver.systemVersionOf("20250801something_AO"))
        assertEquals(20260115L, GlyphCapabilityResolver.systemVersionOf("20260115-1837-NOS"))
        assertEquals(20250801L, GlyphCapabilityResolver.systemVersionOf(null, "  20250801abc", ""))
        assertEquals(20250801L, GlyphCapabilityResolver.systemVersionOf("short123", "20250801xyz"))
        assertEquals(0L, GlyphCapabilityResolver.systemVersionOf("no digits here"))
        assertEquals(0L, GlyphCapabilityResolver.systemVersionOf())
        assertEquals(0L, GlyphCapabilityResolver.systemVersionOf(null, null))
    }

    @Test
    fun undeterminableSystemVersionIsUnsupportedWithAReasonRatherThanGuessed() {
        val cap = GlyphCapabilityResolver.resolve("Nothing", "25111p", 0L, sdkPresent = true)
        assertFalse(cap.supported)
        assertEquals(GlyphCapabilityResolver.REASON_SYSTEM_VERSION_UNKNOWN, cap.reason)
    }

    @Test
    fun nullOrBlankBuildFieldsNeverThrow() {
        assertFalse(GlyphCapabilityResolver.resolve(null, null, 0L, sdkPresent = true).supported)
        assertFalse(GlyphCapabilityResolver.resolve("", " ", 20250801L, sdkPresent = true).supported)
    }

    @Test
    fun deviceMatchIsCaseInsensitive() {
        val cap = GlyphCapabilityResolver.resolve("NOTHING", "Model 25111P", 20250801L, sdkPresent = true)
        assertTrue(cap.supported)
        assertEquals(13, cap.matrixSize)
    }
}
