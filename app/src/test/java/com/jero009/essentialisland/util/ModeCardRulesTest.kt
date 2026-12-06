/*
 * Essential Island (2026)
 * Based on SmartIsland © Animesh Gupta — github.com/agupta07505 (GPL-3.0)
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.util

import com.jero009.essentialisland.model.DndModes
import com.jero009.essentialisland.model.IslandMode
import com.jero009.essentialisland.model.IslandNotification
import com.jero009.essentialisland.model.LandscapeSurfacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The vibration and Do-Not-Disturb mode cards: what the system states mean, that the cards never
 * expand, that they never wake the hidden landscape island, and how the show/hide decisions
 * coalesce rapid mode toggles.
 */
class ModeCardRulesTest {

    // --- Reading the system state ---

    @Test
    fun vibrationIsActiveOnlyInVibrateRingerMode() {
        assertTrue(ModeCardRules.vibrationActive(ModeCardRules.RINGER_VIBRATE))
        assertFalse(ModeCardRules.vibrationActive(ModeCardRules.RINGER_SILENT))
        assertFalse(ModeCardRules.vibrationActive(ModeCardRules.RINGER_NORMAL))
    }

    @Test
    fun dndIsActiveForEveryDisturbFilterAndOnlyThose() {
        assertTrue(ModeCardRules.dndActive(DndModes.FILTER_PRIORITY))
        assertTrue(ModeCardRules.dndActive(DndModes.FILTER_NONE))
        assertTrue(ModeCardRules.dndActive(DndModes.FILTER_ALARMS))
        assertFalse(ModeCardRules.dndActive(DndModes.FILTER_ALL))
        assertFalse(ModeCardRules.dndActive(DndModes.FILTER_UNKNOWN))
    }

    @Test
    fun dndLabelNamesTheFilterInEffect() {
        assertEquals("Do Not Disturb", ModeCardRules.dndLabel(DndModes.FILTER_PRIORITY))
        assertEquals("Total silence", ModeCardRules.dndLabel(DndModes.FILTER_NONE))
        assertEquals("Alarms only", ModeCardRules.dndLabel(DndModes.FILTER_ALARMS))
    }

    // --- The cards are collapsed-only ---

    @Test
    fun muteIsActiveOnlyInSilentRingerMode() {
        assertTrue(ModeCardRules.muteActive(ModeCardRules.RINGER_SILENT))
        assertFalse(ModeCardRules.muteActive(ModeCardRules.RINGER_VIBRATE))
        assertFalse(ModeCardRules.muteActive(ModeCardRules.RINGER_NORMAL))
    }

    @Test
    fun muteAndVibrateAreMutuallyExclusive() {
        // One ringer mode, one card: silence never shows the vibration card, vibrate never shows mute.
        val silent = ModeCardRules.RINGER_SILENT
        val vibrate = ModeCardRules.RINGER_VIBRATE
        assertFalse(ModeCardRules.vibrationActive(silent) && ModeCardRules.muteActive(silent))
        assertFalse(ModeCardRules.vibrationActive(vibrate) && ModeCardRules.muteActive(vibrate))
        assertTrue(ModeCardRules.vibrationActive(vibrate))
        assertTrue(ModeCardRules.muteActive(silent))
    }

    @Test
    fun muteCardNeverExpandsLikeTheOtherModeCards() {
        assertFalse(ModeCardRules.mayExpand(IslandMode.Bluetooth, ModeCardRules.CATEGORY_MUTE))
        assertTrue(ModeCardRules.mayExpand(IslandMode.Notification, ModeCardRules.CATEGORY_MUTE))
    }

    @Test
    fun nfcIsActiveOnlyWhileTheAdapterReportsEnabled() {
        assertTrue(ModeCardRules.nfcActive(true))
        assertFalse(ModeCardRules.nfcActive(false))
        // A phone with no NFC adapter at all never shows the card (the reader maps null -> false).
        assertFalse(ModeCardRules.nfcActive(false))
    }

    @Test
    fun nfcCardNeverExpandsLikeTheOtherModeCards() {
        assertFalse(ModeCardRules.mayExpand(IslandMode.Bluetooth, ModeCardRules.CATEGORY_NFC))
        assertTrue(ModeCardRules.mayExpand(IslandMode.Notification, ModeCardRules.CATEGORY_NFC))
    }

    @Test
    fun vibrationAndDndCardsNeverExpand() {
        assertFalse(ModeCardRules.mayExpand(IslandMode.Bluetooth, ModeCardRules.CATEGORY_VIBRATION))
        assertFalse(ModeCardRules.mayExpand(IslandMode.Bluetooth, ModeCardRules.CATEGORY_DND))
    }

    @Test
    fun everyOtherCardKeepsTheIslandsOwnExpandRules() {
        assertTrue(ModeCardRules.mayExpand(IslandMode.Bluetooth, "bt_earbuds"))
        assertTrue(ModeCardRules.mayExpand(IslandMode.Bluetooth, "wifi"))
        assertTrue(ModeCardRules.mayExpand(IslandMode.Bluetooth, null))
        assertTrue(ModeCardRules.mayExpand(IslandMode.Notification, ModeCardRules.CATEGORY_DND))
        assertTrue(ModeCardRules.mayExpand(IslandMode.Battery, ModeCardRules.CATEGORY_VIBRATION))
    }

    // --- Device-state card rules: never wake the hidden landscape island ---

    @Test
    fun modeCardsNeverWakeTheHiddenLandscapeIsland() {
        val alwaysOn: (String) -> Boolean = { true }
        val vibration = card(ModeCardRules.CATEGORY_VIBRATION)
        val dnd = card(ModeCardRules.CATEGORY_DND)
        // Like every device-state card (battery, Bluetooth, Wi-Fi, ...): no wake, even though the
        // per-event landscape switch is on.
        assertFalse(LandscapeSurfacing.wakesHiddenIsland(vibration, alwaysOn))
        assertFalse(LandscapeSurfacing.wakesHiddenIsland(dnd, alwaysOn))
        // Control: an app notification with its landscape switch on does wake it.
        assertTrue(
            LandscapeSurfacing.wakesHiddenIsland(
                card(null, mode = IslandMode.Notification),
                alwaysOn
            )
        )
    }

    private fun card(category: String?, mode: IslandMode = IslandMode.Bluetooth) =
        IslandNotification(
            key = "test",
            packageName = "com.android.systemui",
            appName = "Sound",
            title = "Test",
            text = "On",
            category = category,
            mode = mode,
            timeMillis = 0L
        )

    // --- Show / hide decisions and rapid-toggle coalescing ---

    @Test
    fun modeOnPostsTheCardAndStayingOnKeepsIt() {
        var now = 1_000L
        val decider = ModeCardDecider { now }
        assertEquals(ModeCardAction.Post, decider.decide(active = true, cardShown = false))
        assertEquals(ModeCardAction.Keep, decider.decide(active = true, cardShown = true))
        now += 60_000L
        assertEquals(ModeCardAction.Keep, decider.decide(active = true, cardShown = true))
    }

    @Test
    fun modeOffRemovesTheCardOnlyOnceTheOffStateHasSettled() {
        var now = 0L
        val decider = ModeCardDecider { now }
        decider.decide(active = true, cardShown = false)
        now = 10_000L
        // Off: the card is held through the settle window (rapid toggles coalesce)…
        assertEquals(ModeCardAction.Keep, decider.decide(active = false, cardShown = true))
        now += ModeCardRules.HIDE_SETTLE_MS - 1
        assertEquals(ModeCardAction.Keep, decider.decide(active = false, cardShown = true))
        // …and removed once it has really settled.
        now += 1
        assertEquals(ModeCardAction.Remove, decider.decide(active = false, cardShown = true))
    }

    @Test
    fun rapidTogglesNeverFlickerTheCardAwayAndBack() {
        var now = 0L
        val decider = ModeCardDecider { now }
        assertEquals(ModeCardAction.Post, decider.decide(active = true, cardShown = false))
        // A flutter: off / on / off / on, all inside the settle window.
        now += 100
        assertEquals(ModeCardAction.Keep, decider.decide(active = false, cardShown = true))
        now += 100
        // Back on with the card still up: no re-post, the card just stays.
        assertEquals(ModeCardAction.Keep, decider.decide(active = true, cardShown = true))
        now += 100
        assertEquals(ModeCardAction.Keep, decider.decide(active = false, cardShown = true))
        now += 100
        assertEquals(ModeCardAction.Keep, decider.decide(active = true, cardShown = true))
        // Still exactly one card, one post — no flicker.
        now += 60_000L
        assertEquals(ModeCardAction.Keep, decider.decide(active = true, cardShown = true))
    }

    @Test
    fun modeThatReturnsAfterTheRemovalPostsAgain() {
        var now = 0L
        val decider = ModeCardDecider { now }
        decider.decide(active = true, cardShown = false)
        now = 10_000L
        decider.decide(active = false, cardShown = true)
        now += ModeCardRules.HIDE_SETTLE_MS + 1
        assertEquals(ModeCardAction.Remove, decider.decide(active = false, cardShown = true))
        // On again, for real this time: a fresh card.
        now += 1_000L
        assertEquals(ModeCardAction.Post, decider.decide(active = true, cardShown = false))
    }

    @Test
    fun firstReadWhileOffRemovesAStaleCardOtherwiseDoesNothing() {
        // A process restart finds a stale card: it goes.
        assertEquals(
            ModeCardAction.Remove,
            ModeCardDecider { 0L }.decide(active = false, cardShown = true)
        )
        // Nothing shown, mode off: nothing to do.
        assertEquals(
            ModeCardAction.Keep,
            ModeCardDecider { 0L }.decide(active = false, cardShown = false)
        )
        // A process restart with the mode already on restores the card.
        assertEquals(
            ModeCardAction.Post,
            ModeCardDecider { 0L }.decide(active = true, cardShown = false)
        )
        // …but a restart that finds it already shown leaves it alone.
        assertEquals(
            ModeCardAction.Keep,
            ModeCardDecider { 0L }.decide(active = true, cardShown = true)
        )
    }

    @Test
    fun resetForgetsTheTrackedState() {
        val decider = ModeCardDecider { 0L }
        decider.decide(active = true, cardShown = false)
        // Without a reset the mode is still tracked as on: a lost card is not re-posted.
        assertEquals(ModeCardAction.Keep, decider.decide(active = true, cardShown = false))
        decider.reset()
        // After a reset the next decision starts from scratch: the card comes back.
        assertEquals(ModeCardAction.Post, decider.decide(active = true, cardShown = false))
    }

    // --- Instant off: the vibration card never holds through the settle window ---

    @Test
    fun vibrationCardGoesTheInstantTheModeTurnsOff() {
        var now = 0L
        val decider = ModeCardDecider(instantOff = true) { now }
        decider.decide(active = true, cardShown = false)
        now = 10_000L
        // Off: removed at once — nowhere near the settle window, and still removed.
        assertEquals(ModeCardAction.Remove, decider.decide(active = false, cardShown = true))
        // Off and already off: still Remove (a missed removal is corrected on the next tick).
        now += 100
        assertEquals(ModeCardAction.Remove, decider.decide(active = false, cardShown = true))
    }

    @Test
    fun instantOffKeepsTheOnBehaviorAndRepostsAfterARemoval() {
        var now = 0L
        val decider = ModeCardDecider(instantOff = true) { now }
        assertEquals(ModeCardAction.Post, decider.decide(active = true, cardShown = false))
        now += 100
        assertEquals(ModeCardAction.Keep, decider.decide(active = true, cardShown = true))
        // Off removes instantly; on again afterwards means a fresh card.
        now += 100
        assertEquals(ModeCardAction.Remove, decider.decide(active = false, cardShown = true))
        now += 100
        assertEquals(ModeCardAction.Post, decider.decide(active = true, cardShown = false))
    }

    @Test
    fun defaultDeciderStillSettlesTheRemoval() {
        // The DND decider has no instantOff: the settle-window behavior is unchanged.
        var now = 0L
        val decider = ModeCardDecider { now }
        decider.decide(active = true, cardShown = false)
        now = 10_000L
        assertEquals(ModeCardAction.Keep, decider.decide(active = false, cardShown = true))
        now += ModeCardRules.HIDE_SETTLE_MS + 1
        assertEquals(ModeCardAction.Remove, decider.decide(active = false, cardShown = true))
    }
}
