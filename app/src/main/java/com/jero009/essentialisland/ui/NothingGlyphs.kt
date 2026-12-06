/*
 * Essential Island (2026)
 * Based on SmartIsland © Animesh Gupta — github.com/agupta07505 (GPL-3.0)
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Nothing-style status glyphs (outline set, Jernej's pick over the solid/chevron variants): monochrome
 * single-colour vectors in the [EarbudsGlyph] pattern — stroked shapes, tint like any other icon.
 *
 *  - [VibrateGlyph]: phone outline with a speaker slit and two vibration arcs per side;
 *  - [NfcGlyph]: rounded square with a speaker bar and two concentric connection arcs inside;
 *  - [DndGlyph]: outlined circle with a minus bar;
 *  - [BluetoothGlyph]: the angular rune.
 *
 * The VPN key is the Material horizontal key (kept); battery percentage and internet speed are text
 * in Nothing's status bar and stay text on the island; wired headphones keep their Material icon.
 */
val VibrateGlyph: ImageVector = ImageVector.Builder(
    name = "VibrateGlyph",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    // phone outline: a rounded-rect body with a small speaker slit, stroked not filled
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(8.6f, 4.6f)
        lineTo(15.4f, 4.6f)
        arcTo(1.6f, 1.6f, 0f, false, true, 17f, 6.2f)
        lineTo(17f, 17.8f)
        arcTo(1.6f, 1.6f, 0f, false, true, 15.4f, 19.4f)
        lineTo(8.6f, 19.4f)
        arcTo(1.6f, 1.6f, 0f, false, true, 7f, 17.8f)
        lineTo(7f, 6.2f)
        arcTo(1.6f, 1.6f, 0f, false, true, 8.6f, 4.6f)
        close()
    }
    // speaker slit
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(10.6f, 6.4f)
        lineTo(13.4f, 6.4f)
    }
    // left vibration arcs, small then large
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(4.6f, 9.4f)
        arcTo(4.4f, 4.4f, 0f, false, false, 4.6f, 14.6f)
    }
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(2.6f, 7.6f)
        arcTo(7.4f, 7.4f, 0f, false, false, 2.6f, 16.4f)
    }
    // right vibration arcs
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(19.4f, 9.4f)
        arcTo(4.4f, 4.4f, 0f, false, true, 19.4f, 14.6f)
    }
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(21.4f, 7.6f)
        arcTo(7.4f, 7.4f, 0f, false, true, 21.4f, 16.4f)
    }
}.build()

/** NFC: rounded-square outline with a bar and two concentric connection arcs inside. */
val NfcGlyph: ImageVector = ImageVector.Builder(
    name = "NfcGlyph",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    // rounded square outline
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(5.2f, 3.6f)
        lineTo(18.8f, 3.6f)
        arcTo(1.6f, 1.6f, 0f, false, true, 20.4f, 5.2f)
        lineTo(20.4f, 18.8f)
        arcTo(1.6f, 1.6f, 0f, false, true, 18.8f, 20.4f)
        lineTo(5.2f, 20.4f)
        arcTo(1.6f, 1.6f, 0f, false, true, 3.6f, 18.8f)
        lineTo(3.6f, 5.2f)
        arcTo(1.6f, 1.6f, 0f, false, true, 5.2f, 3.6f)
        close()
    }
    // bar
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(9.2f, 8.6f)
        lineTo(9.2f, 15.4f)
    }
    // concentric arcs growing to the right
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(12.4f, 7.2f)
        arcTo(6.6f, 6.6f, 0f, false, true, 12.4f, 16.8f)
    }
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(15.2f, 5.8f)
        arcTo(9.4f, 9.4f, 0f, false, true, 15.2f, 18.2f)
    }
}.build()

/** Do Not Disturb: outlined circle with a minus bar. */
val DndGlyph: ImageVector = ImageVector.Builder(
    name = "DndGlyph",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(12f, 3.4f)
        arcTo(8.6f, 8.6f, 0f, true, false, 12.001f, 3.4f)
        close()
    }
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round
    ) {
        moveTo(8f, 12f)
        lineTo(16f, 12f)
    }
}.build()

/** Bluetooth: the angular rune. */
val BluetoothGlyph: ImageVector = ImageVector.Builder(
    name = "BluetoothGlyph",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        moveTo(6.5f, 8.2f)
        lineTo(16.6f, 16.2f)
        lineTo(12f, 20f)
        lineTo(12f, 4f)
        lineTo(16.6f, 7.8f)
        lineTo(6.5f, 15.8f)
    }
}.build()
