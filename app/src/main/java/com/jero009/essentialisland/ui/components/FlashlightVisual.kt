/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.components

/**
 * The pure rules of the flashlight card's look: the torch breathes while it is on (a halo and a
 * small LED dot that fade in and out), everything else stays still. Pure logic, unit tested in
 * [com.jero009.essentialisland.ui.FlashlightVisualTest].
 */
object FlashlightVisual {

    /**
     * The alpha of the torch's halo and status LED for a breath value. [breath] swings between
     * 0 (exhale) and 1 (full glow); the card never goes fully dark — a lit torch always reads lit.
     */
    fun glowAlpha(breath: Float): Float = (0.45f + 0.55f * breath.coerceIn(0f, 1f)).coerceIn(0f, 1f)

    /** The quiet status line under the title. */
    fun statusLine(isOn: Boolean): String = if (isOn) "Torch on" else "Torch off"
}
