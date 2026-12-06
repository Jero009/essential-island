/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.expanded

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.jero009.essentialisland.data.SmartIslandSettings

/** Corner radius of an expanded island (the overlay animates its single island to the same value). Nothing OS 5 lg = 28 dp. */
internal val SPLIT_ISLAND_CORNER = 28.dp

/** Landscape with the sibling picker open: gap between the active card island and the picker island. */
internal val SPLIT_ISLAND_GAP = 14.dp

/** Narrowest the card island gets in the split layout, so tiny cards (battery, Bluetooth) stay tappable. */
internal val SPLIT_CARD_MIN_WIDTH = 240.dp

/** How much of the dark scrim over card artwork / backdrops to keep (the gradient is gone; the lighter scrim stays). */
internal const val CARD_SCRIM_SCALE = 0.3f

/**
 * The colour an expanded island is drawn in: the pill colour from the settings in the dark look, the palette's pale
 * surface in the light look.
 */
internal fun expandedSurfaceColor(settings: SmartIslandSettings, palette: IslandPalette): Color =
    if (palette.isLight) palette.surface else Color(settings.pillColor)

/**
 * Draws one island surface (shadow, rounded clip, pill colour at [alpha]) behind this element, for the two-island
 * layout where the overlay's single surface is off.
 */
internal fun Modifier.islandSurface(
    settings: SmartIslandSettings,
    alpha: Float,
    shape: Shape = RoundedCornerShape(SPLIT_ISLAND_CORNER),
    /** When set (landscape split), the shadow is drawn at this 0..1 share of its strength, read at draw time; null = a plain shadow. */
    shadowStrength: (() -> Float)? = null,
    palette: IslandPalette = IslandPalette.Dark
): Modifier {
    val surfaceColor = expandedSurfaceColor(settings, palette)
    return this
        .clip(shape)
        .background(surfaceColor.copy(alpha = alpha))
}
