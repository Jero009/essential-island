/*
 * Essential Island (2026)
 * Based on SmartIsland © Animesh Gupta — github.com/agupta07505 (GPL-3.0)
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.util

import com.jero009.essentialisland.model.IslandMode

/**
 * The vibration and Do-Not-Disturb cards: pure decisions for MODE cards — a persistent state the
 * card shows while it is on and clears when it ends, never an expanding card.
 *
 *  - reading the system: [vibrationActive] for the ringer mode, [dndActive]/[dndLabel] for the
 *    interruption filter;
 *  - what the card may do: [mayExpand] keeps these categories collapsed-only (tap, swipe and
 *    auto-expand all refuse);
 *  - when to show / hide: [ModeCardDecider], with rapid toggles coalesced by a settle window.
 *
 * Unit tested in util/ModeCardRulesTest.kt.
 */
object ModeCardRules {

    /** Card category of the vibration card (ringer mode cards reuse the connectivity card slot). */
    const val CATEGORY_VIBRATION = "vibration"

    /** Card category of the Do Not Disturb card. */
    const val CATEGORY_DND = "dnd"

    /** Card category of the NFC card. */
    const val CATEGORY_NFC = "nfc"

    /** Card category of the mute card (full silence). */
    const val CATEGORY_MUTE = "mute"

    /** Ringer-mode values, mirroring AudioManager.RINGER_MODE_* (kept local so the rules stay pure). */
    const val RINGER_SILENT = 0
    const val RINGER_VIBRATE = 1
    const val RINGER_NORMAL = 2

    /** The card stays this long after the mode ends before it is really removed (rapid toggles coalesce). */
    const val HIDE_SETTLE_MS = 700L

    /** True when the ringer is in vibration mode. */
    fun vibrationActive(ringerMode: Int): Boolean = ringerMode == RINGER_VIBRATE

    /**
     * True when the ringer is fully silent (RINGER_MODE_SILENT). Mutually exclusive with
     * [vibrationActive] by construction: the ringer mode is one value, so vibrate never shows the
     * mute card and silence never shows the vibration card.
     */
    fun muteActive(ringerMode: Int): Boolean = ringerMode == RINGER_SILENT

    /** True while NFC is switched on (false when the phone has no NFC adapter at all). */
    fun nfcActive(adapterEnabled: Boolean): Boolean = adapterEnabled

    /** True when the interruption filter is one of the Do-Not-Disturb filters (see DndModes). */
    fun dndActive(filter: Int): Boolean =
        com.jero009.essentialisland.model.DndModes.filterActive(filter)

    /** Short card label for the DND filter in effect ("DND", "Total silence", "Alarms only"). */
    fun dndLabel(filter: Int): String = when (filter) {
        com.jero009.essentialisland.model.DndModes.FILTER_NONE -> "Total silence"
        com.jero009.essentialisland.model.DndModes.FILTER_ALARMS -> "Alarms only"
        else -> "Do Not Disturb"
    }

    /**
     * The vibration and DND cards never expand: no expanded content, no tap-to-expand. Every other
     * card keeps the island's own rules (the per-app no-expand set decides there).
     */
    fun mayExpand(mode: IslandMode, category: String?): Boolean =
        mode != IslandMode.Bluetooth ||
            (category != CATEGORY_VIBRATION && category != CATEGORY_DND && category != CATEGORY_NFC && category != CATEGORY_MUTE)
}

/** What one mode's card should do after a state read. */
enum class ModeCardAction { Post, Remove, Keep }

/**
 * The show / hide decision for ONE mode card (one instance per mode). The mode turning on posts
 * the card at once; the mode turning off keeps it for [ModeCardRules.HIDE_SETTLE_MS] so a rapid
 * off-on-off-on flutter never flickers the card away and back — the coalescing rule — and removes
 * it once the off state has really settled. A mode that stays as it was decides [ModeCardAction.Keep]
 * (the caller may still refresh the card's content).
 *
 * [instantOff] drops the settle window for removals: the card goes the moment the mode turns off.
 * Used by the vibration card — a ringer that leaves VIBRATE must clear the card at once (the
 * broadcast and poll path re-post instantly, so a settle delay only ever delayed the removal).
 */
class ModeCardDecider(
    private val instantOff: Boolean = false,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private var active: Boolean? = null
    private var wentOffAtMs: Long = 0L

    /** The decision for the mode's current state; [cardShown] reconciles after a process restart. */
    fun decide(active: Boolean, cardShown: Boolean): ModeCardAction {
        val now = clock()
        val previous = this.active
        this.active = active
        return when {
            active -> when {
                // On: the card appears at once — unless it is still up (it came back inside the
                // settle window, or a process restart finds it already shown).
                previous == true -> ModeCardAction.Keep
                cardShown -> ModeCardAction.Keep
                else -> ModeCardAction.Post
            }
            previous == true -> {
                // Just went off: instant-off modes remove at once; the rest hold the card through
                // the settle window and remove it afterwards.
                if (instantOff) return ModeCardAction.Remove
                wentOffAtMs = now
                ModeCardAction.Keep
            }
            previous == false -> {
                // Off and was already off: remove only once the settle window has passed.
                if (instantOff || now - wentOffAtMs >= ModeCardRules.HIDE_SETTLE_MS) ModeCardAction.Remove else ModeCardAction.Keep
            }
            else -> {
                // First read is off: nothing to show (a stale card from before the restart still goes).
                if (cardShown) ModeCardAction.Remove else ModeCardAction.Keep
            }
        }
    }

    /** Forgets the tracked state (the event was switched off, or the monitor stopped). */
    fun reset() {
        active = null
        wentOffAtMs = 0L
    }
}
