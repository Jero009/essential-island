/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * The card-switch squash is retired: the pill and the cutouts stay solid while the selected card changes
 * (Jernej: "i always want it solid"). The Animatable stays because the render paths multiply its value into
 * their scale; it simply never leaves 1f.
 */
@Composable
internal fun rememberSwitchScaleAnim(): androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    return remember { androidx.compose.animation.core.Animatable(1f) }
}
