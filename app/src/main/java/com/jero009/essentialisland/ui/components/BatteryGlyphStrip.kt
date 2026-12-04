/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jero009.essentialisland.ui.theme.DIM_FRACTION
import com.jero009.essentialisland.ui.theme.NothingSpec
import com.jero009.essentialisland.ui.theme.darken
import kotlin.math.roundToInt

/**
 * The state of one segment of the battery light strip, as drawn left-to-right (the first slot is
 * the leading edge of the strip — the low-battery red accent).
 */
enum class BatterySegmentKind { Lit, Unlit, Red, RedDim }

/**
 * The Nothing Phone glyph light strip as a battery gauge: a horizontal row of small rounded
 * segments with gaps; the level fills from the left (the leading edge), the lit segments glow
 * bright white (ink on the light look), the unlit ones stay dim gray, and the leading segment
 * turns red when the battery is low. Pure decision logic, unit tested in
 * [com.jero009.essentialisland.ui.BatteryVisualTest]. The same rules size the mini strip in the
 * collapsed pill and the small strip on the Bluetooth device card.
 */
object BatteryGlyphStripRules {
    /** Segments of the expanded card's strip (the reference strip has eight). */
    const val SEGMENTS = 8

    /** Segments of the collapsed pill's mini strip and the Bluetooth card's small strip. */
    const val MINI_SEGMENTS = 5

    /** At or below this level the leading segment is the red low-battery accent. */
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
     * The draw order of the strip: the first slot is the leading (left) edge, the last is the far
     * (right) end. The level fills from the leading edge; when the battery is low the leading slot
     * becomes the red accent (bright red while it is lit, dim red below the level).
     */
    fun segmentStates(progress: Float, isLow: Boolean, segments: Int = SEGMENTS): List<BatterySegmentKind> {
        val lit = litSegments(progress, segments)
        return (0 until segments).map { slot ->
            val isLit = slot < lit
            val isLeading = slot == 0
            when {
                isLeading && isLow -> if (isLit) BatterySegmentKind.Red else BatterySegmentKind.RedDim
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
 * on light — the reference strip's "bright white with a bloom"); the low accent is the SIGNAL role
 * (Nothing red by default, ui/theme/NothingColorTokens) in both looks — the spec's low-battery
 * threshold signal. The user's battery colour is not used here: the glyph strip is the light
 * strip, like the reference.
 */
fun batterySegmentColor(kind: BatterySegmentKind, isLight: Boolean, signal: Color = Color(NothingSpec.SIGNAL_RED)): Color = when (kind) {
    BatterySegmentKind.Lit -> if (isLight) Color(0xFF0A0A0A) else Color.White
    BatterySegmentKind.Unlit -> if (isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.20f)
    // The spec's signal accent on the leading low segment; the dim twin is the ramp's darkened
    // step (press darkens, never lightens) so the unlit red still reads as red, not grey.
    BatterySegmentKind.Red -> signal
    BatterySegmentKind.RedDim -> Color(darken(signal.toArgb().toLong() and 0xFFFFFFFFL, DIM_FRACTION))
}

/**
 * The battery level of a connected device (Bluetooth earbuds, headphones), read from the card the
 * connection monitor keeps refreshed — pure so the graceful-omission decision ("no level reported
 * → no indicator, never a placeholder") is unit tested.
 *
 * The level comes from the card's progress (the adapter's battery read; 1..100 only, 0 is the
 * "unknown" placeholder the monitors post), falling back to a percent in the card's text. Null
 * when the device reports no battery at all.
 */
object DeviceBatteryLevel {
    private val pctInText = Regex("""(\d{1,3})%""")

    fun resolve(progress: Int, progressMax: Int, text: String?): Int? {
        if (progress in 1..100 && progressMax == 100) return progress
        return pctInText.find(text.orEmpty())?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 100)
    }
}

/**
 * The horizontal light strip: rounded segments with gaps, filling left-to-right, lit cells glowing
 * white with a soft bloom, dim gray unlit cells and a red leading segment while the battery is low.
 * The caller sizes the strip through [modifier] (the expanded battery card spans it under the
 * percentage like a progress bar); the height comes from [height].
 */
@Composable
fun BatteryGlyphStrip(
    progress: Float,
    isLow: Boolean,
    isLight: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    gap: Dp = 3.dp,
    segments: Int = BatteryGlyphStripRules.SEGMENTS
) {
    val kinds = remember(progress, isLow, segments) {
        BatteryGlyphStripRules.segmentStates(progress, isLow, segments)
    }
    // The signal role (Nothing red by default) resolved for the look this strip draws in.
    val signal = Color(com.jero009.essentialisland.ui.expanded.LocalIslandPalette.current.roles.forLook(isLight).signal)
    Canvas(modifier = modifier.height(height)) {
        val gapPx = gap.toPx()
        val segmentWidth = (size.width - gapPx * (segments - 1)) / segments
        val corner = CornerRadius(minOf(size.height, 2.4.dp.toPx()) / 2f)
        kinds.forEachIndexed { slot, kind ->
            val left = slot * (segmentWidth + gapPx)
            val color = batterySegmentColor(kind, isLight, signal)
            if (kind == BatterySegmentKind.Lit || kind == BatterySegmentKind.Red) {
                // The bloom: two soft, larger copies of the segment under the crisp cell — the glow
                // that bleeds around the lit strip in the reference. Layers, not a blur, so the draw
                // stays cheap and works on every Compose version.
                val spread = size.height * 0.45f
                drawRoundRect(
                    color = color.copy(alpha = 0.10f),
                    topLeft = Offset(left - spread, -spread),
                    size = Size(segmentWidth + 2 * spread, size.height + 2 * spread),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = color.copy(alpha = 0.22f),
                    topLeft = Offset(left - spread / 2f, -spread / 2f),
                    size = Size(segmentWidth + spread, size.height + spread),
                    cornerRadius = corner
                )
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(left, 0f),
                size = Size(segmentWidth, size.height),
                cornerRadius = corner
            )
        }
    }
}

/**
 * The mini strip for the collapsed pill and the Bluetooth device card: the same language read at
 * 4 dp — small rounded segments with gaps, filled from the leading (left) edge, the low accent on
 * the first segment. No bloom: it is too small to read.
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
    val signal = Color(com.jero009.essentialisland.ui.expanded.LocalIslandPalette.current.roles.forLook(isLight).signal)
    Canvas(modifier = modifier.size(width, height)) {
        val gapPx = gap.toPx()
        val segmentWidth = (size.width - gapPx * (segments - 1)) / segments
        val corner = CornerRadius(size.height / 2f)
        // The fill starts at the leading edge, and the list is already in draw order (slot 0 = left).
        kinds.forEachIndexed { slot, kind ->
            val left = slot * (segmentWidth + gapPx)
            drawRoundRect(
                color = batterySegmentColor(kind, isLight, signal),
                topLeft = Offset(left, 0f),
                size = Size(segmentWidth, size.height),
                cornerRadius = corner
            )
        }
    }
}
