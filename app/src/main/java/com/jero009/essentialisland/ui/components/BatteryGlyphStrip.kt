/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * The state of one segment of the battery light strip, as drawn top-to-bottom (the last slot is the
 * bottom of the strip — the low-battery red accent).
 */
enum class BatterySegmentKind { Lit, Unlit, Red, RedDim }

/**
 * The Nothing Phone glyph light strip as a battery gauge: a vertical column of small rounded
 * segments with gaps; the level fills from the bottom, the lit segments glow bright white (ink on
 * the light look), the unlit ones stay dim gray, and the bottom segment turns red when the battery
 * is low. Pure decision logic, unit tested in [com.jero009.essentialisland.ui.BatteryVisualTest].
 */
object BatteryGlyphStripRules {
    /** Segments of the expanded card's strip (the reference strip has eight). */
    const val SEGMENTS = 8

    /** Segments of the collapsed pill's mini strip. */
    const val MINI_SEGMENTS = 5

    /** At or below this level the bottom segment is the red low-battery accent. */
    const val LOW_PCT = 20

    /**
     * How many segments are lit for a level: rounded to the nearest segment, never zero while there
     * is any charge (1% still shows one segment), never more than [segments].
     */
    fun litSegments(progress: Float, segments: Int = SEGMENTS): Int {
        val clamped = progress.coerceIn(0f, 1f)
        val lit = (clamped * segments).roundToInt()
        return if (clamped > 0f) lit.coerceIn(1, segments) else 0
    }

    /**
     * The draw order of the strip: the first slot is the top (the far end), the last is the bottom.
     * The level fills from the bottom; when the battery is low the bottom slot becomes the red
     * accent (bright red while it is lit, dim red below the level).
     */
    fun segmentStates(progress: Float, isLow: Boolean, segments: Int = SEGMENTS): List<BatterySegmentKind> {
        val lit = litSegments(progress, segments)
        return (0 until segments).map { slot ->
            val fromBottom = segments - slot
            val isLit = fromBottom <= lit
            val isBottom = slot == segments - 1
            when {
                isBottom && isLow -> if (isLit) BatterySegmentKind.Red else BatterySegmentKind.RedDim
                isLit -> BatterySegmentKind.Lit
                else -> BatterySegmentKind.Unlit
            }
        }
    }

    /** True when the level is at or below the low threshold: the strip gets its red accent. */
    fun isLow(pct: Float): Boolean = pct <= LOW_PCT
}

/**
 * The colour of one segment. The lit cells follow the Nothing monochrome ink (white on dark, black
 * on light — the reference strip's "bright white with a bloom"); the low accent is the palette's
 * danger red in both looks. The user's battery colour is not used here: the glyph strip is the
 * monochrome light strip, like the reference.
 */
fun batterySegmentColor(kind: BatterySegmentKind, isLight: Boolean): Color = when (kind) {
    BatterySegmentKind.Lit -> if (isLight) Color(0xFF0A0A0A) else Color.White
    BatterySegmentKind.Unlit -> if (isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.20f)
    BatterySegmentKind.Red -> if (isLight) Color(0xFFB91C1C) else Color(0xFFD71921)
    BatterySegmentKind.RedDim ->
        (if (isLight) Color(0xFFB91C1C) else Color(0xFFD71921)).copy(alpha = 0.40f)
}

/**
 * The vertical light strip for the expanded battery card. Each lit segment draws twice: a blurred
 * copy underneath for the soft bloom, then the crisp rounded segment on top.
 */
@Composable
fun BatteryGlyphStrip(
    progress: Float,
    isLow: Boolean,
    isLight: Boolean,
    modifier: Modifier = Modifier,
    width: Dp = 16.dp,
    height: Dp = 56.dp,
    gap: Dp = 2.dp,
    segments: Int = BatteryGlyphStripRules.SEGMENTS
) {
    val kinds = remember(progress, isLow, segments) {
        BatteryGlyphStripRules.segmentStates(progress, isLow, segments)
    }
    Canvas(modifier = modifier.size(width, height)) {
        val gapPx = gap.toPx()
        val segmentHeight = (size.height - gapPx * (segments - 1)) / segments
        val segmentWidth = size.width
        val corner = CornerRadius(minOf(segmentHeight, 2.4.dp.toPx()) / 2f)
        kinds.forEachIndexed { slot, kind ->
            val top = slot * (segmentHeight + gapPx)
            val color = batterySegmentColor(kind, isLight)
            if (kind == BatterySegmentKind.Lit || kind == BatterySegmentKind.Red) {
                // The bloom: two soft, larger copies of the segment under the crisp cell — the glow
                // that bleeds around the lit strip in the reference. Layers, not a blur, so the draw
                // stays cheap and works on every Compose version.
                val spread = segmentHeight * 0.45f
                drawRoundRect(
                    color = color.copy(alpha = 0.10f),
                    topLeft = Offset(-spread, top - spread),
                    size = Size(segmentWidth + 2 * spread, segmentHeight + 2 * spread),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = color.copy(alpha = 0.22f),
                    topLeft = Offset(-spread / 2f, top - spread / 2f),
                    size = Size(segmentWidth + spread, segmentHeight + spread),
                    cornerRadius = corner
                )
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(0f, top),
                size = Size(segmentWidth, segmentHeight),
                cornerRadius = corner
            )
        }
    }
}

/**
 * The mini strip for the collapsed pill: the same language read at 4 dp — small rounded segments
 * with gaps, filled from the left (the left end is the strip's bottom, so the low accent sits
 * first). No bloom: it is too small to read.
 */
@Composable
fun BatteryGlyphBar(
    progress: Float,
    isLow: Boolean,
    isLight: Boolean,
    modifier: Modifier = Modifier,
    width: Dp = 18.dp,
    height: Dp = 4.dp,
    gap: Dp = 1.dp,
    segments: Int = BatteryGlyphStripRules.MINI_SEGMENTS
) {
    val kinds = remember(progress, isLow, segments) {
        BatteryGlyphStripRules.segmentStates(progress, isLow, segments)
    }
    Canvas(modifier = modifier.size(width, height)) {
        val gapPx = gap.toPx()
        val segmentWidth = (size.width - gapPx * (segments - 1)) / segments
        val corner = CornerRadius(size.height / 2f)
        // The fill starts at the left end, so the list (top-to-bottom) is drawn reversed.
        kinds.asReversed().forEachIndexed { position, kind ->
            val left = position * (segmentWidth + gapPx)
            drawRoundRect(
                color = batterySegmentColor(kind, isLight),
                topLeft = Offset(left, 0f),
                size = Size(segmentWidth, size.height),
                cornerRadius = corner
            )
        }
    }
}
