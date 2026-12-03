/*
 * Essential Island (2026)
 * Based on SmartIsland © Animesh Gupta — github.com/agupta07505 (GPL-3.0)
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.util

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every collapsed pill must stay completely rigid under swipes, empty or with a card or the idle widget on it
 * (no lean, no stretch, no content slide, no arm swell, no dead-zone cue). Jernej first had the empty pill
 * frozen (v1.12.x: "the island is bouncy when empty … make it fixed"), then asked for the same with a
 * notification on it: "i always want it solid". A swipe still arms and fires its configured action on lift;
 * nothing visual moves.
 */
class SwipeFeelTest {

    @Test
    fun thePillIsFrozenEmpty() {
        assertTrue(SwipeFeel.collapsedPillFrozen(hasCards = false, widgetOnPill = false))
    }

    @Test
    fun thePillIsFrozenWithCards() {
        assertTrue(SwipeFeel.collapsedPillFrozen(hasCards = true, widgetOnPill = false))
    }

    @Test
    fun thePillIsFrozenWithTheIdleWidget() {
        assertTrue(SwipeFeel.collapsedPillFrozen(hasCards = false, widgetOnPill = true))
        assertTrue(SwipeFeel.collapsedPillFrozen(hasCards = true, widgetOnPill = true))
    }
}
