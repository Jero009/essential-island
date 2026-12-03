/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

/**
 * The numbers behind how calm the swipe gestures feel, kept together for tuning. (The stretch, rubber-band and lean
 * numbers sit with their maths: [SwipeDownPull], `RUBBER_BAND_*` in ExpandedSwipe.kt.)
 */
object SwipeFeel {
    /**
     * Every spring that lets a swipe's temporary state go (arm swell, dead-zone shrink, lock cue) is critically
     * damped: it stops at rest, no overshoot.
     */
    const val RETURN_DAMPING_RATIO = 1f

    /** Compose's "medium" stiffness. */
    const val RETURN_STIFFNESS = 400f

    /**
     * Stiffness of the springs that bring a swipe's drag (shell, content, lean, pull, card) back to rest: a third of
     * Compose's StiffnessMedium (1500), still critically damped, so the release glides.
     */
    const val EASE_BACK_STIFFNESS = 550f

    /** How far (dp) the collapsed pill and the corner pill lean vertically with the finger (35 % of the drag, capped). */
    const val PILL_LEAN_Y_MAX_DP = 6f

    /**
     * The collapsed pill is ALWAYS completely rigid under swipes, empty or with a card or the idle widget on it:
     * no lean, no stretch, no content slide, no arm swell, no dead-zone cue. The gestures still arm and fire their
     * configured actions on lift, but nothing visual moves. First the empty pill went rigid (v1.12.x: "the island
     * is bouncy when empty … make it fixed"); since then every pill is solid (Jernej: "i always want it solid").
     */
    fun collapsedPillFrozen(hasCards: Boolean, widgetOnPill: Boolean): Boolean = true
}
