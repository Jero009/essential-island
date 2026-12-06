/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

import com.jero009.essentialisland.data.GlyphNotificationRule
import com.jero009.essentialisland.model.GlyphGlyphLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphFlashSchedulerTest {

    private fun rule(id: String = "r", glyphId: String = "bell") =
        GlyphNotificationRule(id = id, glyphId = glyphId)

    @Test
    fun aMatchStartsAFlashForTheConfiguredWindow() {
        val scheduler = GlyphFlashScheduler(nowMs = { 10_000L })
        val flash = scheduler.onMatch(rule(id = "whatsapp"), flashSeconds = 1.5f)
        assertEquals("whatsapp", flash!!.ruleId)
        assertEquals("bell", flash.glyphId)
        assertEquals(10_000L, flash.startMs)
        assertEquals(11_500L, flash.endMs)
        assertTrue(flash.sequence > 0)
    }

    @Test
    fun flashIsActiveInsideItsWindowAndExpiredAfter() {
        val scheduler = GlyphFlashScheduler(nowMs = { 10_000L })
        scheduler.onMatch(rule(), flashSeconds = 1.5f)
        assertTrue(scheduler.active(10_500L) != null)
        assertTrue(scheduler.active(11_499L) != null)
        assertNull(scheduler.active(11_500L))
        assertNull(scheduler.active(12_000L))
    }

    @Test
    fun latestMatchWinsAndRestartsTheWindow() {
        var now = 10_000L
        val scheduler = GlyphFlashScheduler(nowMs = { now })
        val first = scheduler.onMatch(rule(id = "first"), flashSeconds = 5f)!!
        now = 11_000L
        val second = scheduler.onMatch(rule(id = "second"), flashSeconds = 1.5f)!!
        // Replacement, not queue: the new flash is current, the old one is gone.
        assertEquals(second, scheduler.currentFlash())
        assertTrue(first.sequence < second.sequence)
        assertEquals("second", scheduler.active(11_000L)!!.ruleId)
        // The window restarts from the SECOND match, not the first.
        assertNull(scheduler.active(12_500L))
    }

    @Test
    fun aBurstOfMatchesNeverQueuesFlashes() {
        val scheduler = GlyphFlashScheduler(nowMs = { 0L })
        repeat(10) { scheduler.onMatch(rule(id = "r$it"), flashSeconds = 1f) }
        val active = scheduler.active(0L)!!
        assertEquals("r9", active.ruleId)
        // Exactly one flash is remembered — the latest; there is nothing behind it.
        assertEquals(active, scheduler.currentFlash())
    }

    @Test
    fun degenerateDurationsAreRejected() {
        val scheduler = GlyphFlashScheduler(nowMs = { 0L })
        assertNull(scheduler.onMatch(rule(), flashSeconds = 0f))
        assertNull(scheduler.onMatch(rule(), flashSeconds = -1f))
        assertNull(scheduler.currentFlash())
    }

    @Test
    fun unknownGlyphIdsResolveToTheSafeLibraryGlyph() {
        val scheduler = GlyphFlashScheduler(nowMs = { 0L })
        val flash = scheduler.onMatch(rule(glyphId = "dragon"), flashSeconds = 1f)!!
        assertEquals(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, flash.glyphId)
    }

    @Test
    fun clearDropsTheActiveFlash() {
        val scheduler = GlyphFlashScheduler(nowMs = { 0L })
        scheduler.onMatch(rule(), flashSeconds = 1f)
        scheduler.clear()
        assertNull(scheduler.active(0L))
        assertNull(scheduler.currentFlash())
    }

    @Test
    fun tinyButPositiveDurationsStillFlashWhileZeroDoesNot() {
        // Defensive: a corrupt settings parse can never stroke the matrix forever;
        // SmartIslandSettings clamps, the scheduler double-guards. The consecutive flashes use a
        // cooldown-free rule — the 5s default cooldown would legitimately drop the repeats.
        val scheduler = GlyphFlashScheduler(nowMs = { 0L })
        assertNull(scheduler.onMatch(rule(), flashSeconds = 0f))
        val noCooldown = GlyphNotificationRule(id = "tiny", glyphId = "bell", cooldownSeconds = 0)
        assertTrue(scheduler.onMatch(noCooldown, flashSeconds = 0.5f) != null)
        assertTrue(scheduler.onMatch(noCooldown, flashSeconds = 0.01f) != null)
    }

    @Test
    fun aRuleInsideItsCooldownWindowIsDropped() {
        var now = 10_000L
        val scheduler = GlyphFlashScheduler(nowMs = { now })
        val cooled = GlyphNotificationRule(id = "cooled", cooldownSeconds = 10)
        assertTrue(scheduler.onMatch(cooled, flashSeconds = 1.5f) != null)
        now = 15_000L // 5 s later: inside the 10 s cooldown
        assertNull(scheduler.onMatch(cooled, flashSeconds = 1.5f))
        now = 20_001L // past the cooldown
        assertTrue(scheduler.onMatch(cooled, flashSeconds = 1.5f) != null)
    }

    @Test
    fun cooldownOfOneRuleDoesNotBlockAnotherRule() {
        var now = 10_000L
        val scheduler = GlyphFlashScheduler(nowMs = { now })
        val cooled = GlyphNotificationRule(id = "cooled", cooldownSeconds = 60)
        val free = GlyphNotificationRule(id = "free", cooldownSeconds = 0)
        assertTrue(scheduler.onMatch(cooled, flashSeconds = 1.5f) != null)
        now = 11_000L
        assertTrue(scheduler.onMatch(free, flashSeconds = 1.5f) != null)
    }

    @Test
    fun zeroCooldownNeverDrops() {
        var now = 10_000L
        val scheduler = GlyphFlashScheduler(nowMs = { now })
        val rule = GlyphNotificationRule(id = "r", cooldownSeconds = 0)
        assertTrue(scheduler.onMatch(rule, flashSeconds = 1.5f) != null)
        now = 10_100L
        assertTrue(scheduler.onMatch(rule, flashSeconds = 1.5f) != null)
    }

    @Test
    fun clearResetsCooldownMemory() {
        var now = 10_000L
        val scheduler = GlyphFlashScheduler(nowMs = { now })
        val cooled = GlyphNotificationRule(id = "cooled", cooldownSeconds = 30)
        scheduler.onMatch(cooled, flashSeconds = 1.5f)
        scheduler.clear()
        now = 11_000L
        assertTrue(scheduler.onMatch(cooled, flashSeconds = 1.5f) != null)
    }

    @Test
    fun aCustomGlyphIdSurvivesSanitizationInTheFlash() {
        val scheduler = GlyphFlashScheduler(nowMs = { 10_000L })
        val flash = scheduler.onMatch(
            GlyphNotificationRule(id = "r", glyphId = "custom:abc123"),
            flashSeconds = 1.5f,
        )
        assertEquals("custom:abc123", flash!!.glyphId)
    }
}
