/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui

import com.jero009.essentialisland.util.HotspotUtil
import com.jero009.essentialisland.util.TimerStopwatchParser
import com.jero009.essentialisland.ui.components.BatteryCutoutBadge
import com.jero009.essentialisland.ui.components.BatteryGlyphBar
import com.jero009.essentialisland.ui.components.BatteryGlyphStripRules
import com.jero009.essentialisland.ui.components.DeviceBatteryLevel
import com.jero009.essentialisland.ui.components.batteryVisualColor
import com.jero009.essentialisland.util.PillCutoutClearance
import kotlin.math.roundToInt
import com.jero009.essentialisland.ui.components.rememberBatteryPulse
import com.jero009.essentialisland.ui.components.BatteryVisual
import com.jero009.essentialisland.ui.components.resolveBatteryVisual
import com.jero009.essentialisland.ui.expanded.LocalIslandPalette

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.Icon
import com.jero009.essentialisland.ui.IslandText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.jero009.essentialisland.model.IslandMode
import com.jero009.essentialisland.model.IslandNotification
import com.jero009.essentialisland.data.SmartIslandSettings
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
fun IslandCollapsedContent(
    mode: IslandMode,
    notification: IslandNotification?,
    collapsedAlpha: Float,
    settings: SmartIslandSettings,
    modifier: Modifier = Modifier,
    /** The idle widget to draw while no card is on the island (mode Empty); null = nothing. See ui/IdleWidgets.kt. */
    idleWidget: IdleWidgetFrame? = null,
    /**
     * The camera hole mapped into this pill's own coordinates (null = no cutout / not the primary
     * pill). When set, the two content slots are clamped around the hole: a slot whose content is
     * wider than its side segment moves to the opposite side of the pill from the cutout instead of
     * crossing it — the pill's inline text never sits under the physical camera hole.
     */
    cutoutClearance: com.jero009.essentialisland.util.PillCutoutClearance? = null
) {
    val density = LocalDensity.current
    val maxTranslationPx = with(density) { COLLAPSED_TRANSLATION_MAX_DP.toPx() }
    val translationProgress = 1f - collapsedAlpha
    val translationXLeft = translationProgress * maxTranslationPx
    val translationXRight = -translationProgress * maxTranslationPx
    // The slots' natural widths feed the pill's content-aware cutout floor: the pill widens only as
    // far as its content needs to clear the hole, never into fixed empty side segments.
    var leftSlotNaturalPx by remember { mutableStateOf<Float?>(null) }
    var rightSlotNaturalPx by remember { mutableStateOf<Float?>(null) }
    val reportPillSlotWidths = LocalPillSlotWidthReport.current
    val slotsActive = cutoutClearance?.crossesBand == true
    // Width-capped pill on a wide-cutout device: both slots' contents cannot flank the hole inside
    // the middle-band width, so the left slot's glyph yields and the right slot keeps the card's
    // value (one visible content element, hole-clear, nothing drawn over anything). The slot keeps
    // composing (invisible) so its natural width keeps being measured and reported.
    val leftSlotYields = cutoutClearance != null && slotsActive &&
        leftSlotNaturalPx?.let { leftNatDp ->
            cutoutClearance.leftSlotMustYield(with(density) { leftNatDp.toDp().value })
        } == true
    LaunchedEffect(slotsActive, leftSlotNaturalPx, rightSlotNaturalPx) {
        reportPillSlotWidths?.invoke(
            if (slotsActive && leftSlotNaturalPx != null && rightSlotNaturalPx != null) {
                com.jero009.essentialisland.util.PillSlotContentWidths(
                    with(density) { leftSlotNaturalPx!!.toDp().value },
                    with(density) { rightSlotNaturalPx!!.toDp().value }
                )
            } else {
                null
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = LEFT_SLOT_PADDING_START_DP.dp)
                .graphicsLayer {
                    translationX = translationXLeft
                    alpha = if (leftSlotYields) 0f else 1f
                },
            contentAlignment = Alignment.Center
        ) {
            CutoutSafeSlot(cutoutClearance, rightSide = false, onNaturalWidth = { leftSlotNaturalPx = it }) {
            when (mode) {
                IslandMode.Notification -> NotificationGlyph(notification = notification, settings = settings)
                IslandMode.IncomingCall -> {
                    val icon = notification?.largeIcon ?: notification?.icon
                    if (icon != null) {
                        Image(
                            bitmap = icon.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Call,
                            contentDescription = null,
                            tint = LocalIslandPalette.current.text,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IslandMode.Music -> {
                    val artwork = notification?.let { com.jero009.essentialisland.util.MediaArt.glyphBitmap(it) }
                    if (artwork != null) {
                        Image(
                            bitmap = androidx.compose.runtime.remember(artwork) { artwork.asImageBitmap() },
                            contentDescription = null,
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(LocalIslandPalette.current.readableCardColor(settings.musicVisualizerColor)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                IslandMode.Battery -> {
                    BatteryCollapsedGlyph(notification = notification, settings = settings)
                }
                IslandMode.LiveActivity -> {
                    LiveActivityCollapsedGlyph(notification = notification, settings = settings)
                }
                IslandMode.Navigation -> {
                    NavigationCollapsedGlyph(notification = notification, settings = settings)
                }
                IslandMode.DownloadUpload -> {
                    NotificationGlyph(notification = notification, settings = settings)
                }
                IslandMode.Hotspot -> {
                    HotspotCollapsedGlyph(notification = notification, settings = settings)
                }
                IslandMode.Bluetooth -> {
                    val connectionAccent = com.jero009.essentialisland.ui.expanded.connectivityAccent(notification?.category, LocalIslandPalette.current.text)
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(LocalIslandPalette.current.tint(0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            com.jero009.essentialisland.ui.expanded.connectivityLeadingIcon(notification?.category),
                            contentDescription = "Connection",
                            tint = LocalIslandPalette.current.text,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                IslandMode.Flashlight -> {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(LocalIslandPalette.current.tint(0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.FlashlightOn,
                            contentDescription = "Flashlight",
                            tint = LocalIslandPalette.current.text,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                IslandMode.ScreenRecording -> {
                    ScreenRecordingCollapsedGlyph(settings = settings, paused = notification?.recordingPaused == true)
                }
                IslandMode.AudioRecording -> {
                    AudioRecordingCollapsedGlyph(settings = settings, paused = notification?.recordingPaused == true)
                }
                IslandMode.Timer -> {
                    TimerCollapsedGlyph(notification = notification, settings = settings)
                }
                IslandMode.Stopwatch -> {
                    StopwatchCollapsedGlyph(notification = notification, settings = settings)
                }
                IslandMode.Empty -> IdleWidgetSlot(idleWidget, right = false)
            }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = RIGHT_SLOT_PADDING_END_DP.dp)
                .graphicsLayer {
                    translationX = translationXRight
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
        Box(contentAlignment = Alignment.Center) {
            CutoutSafeSlot(cutoutClearance, rightSide = true, onNaturalWidth = { rightSlotNaturalPx = it }) {
            when (mode) {
                IslandMode.Notification -> {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(LocalIslandPalette.current.readableCardColor(settings.notificationDotColor))
                    )
                }
                IslandMode.IncomingCall -> {
                    if (notification?.isCallRinging == true || notification?.isCallConnecting == true) {
                        Text(
                            text = notification?.callStatusText?.takeIf { it.isNotBlank() } ?: "Ringing...",
                            color = LocalIslandPalette.current.readableCardColor(settings.callColor),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        val time = notification?.timeMillis ?: System.currentTimeMillis()
                        CallTimer(postTimeMillis = time, color = LocalIslandPalette.current.readableCardColor(settings.callColor))
                    }
                }
                IslandMode.Music -> {
                    AudioVisualizer(
                        isPlaying = notification?.mediaIsPlaying == true,
                        color = LocalIslandPalette.current.readableCardColor(settings.musicVisualizerColor)
                    )
                }
                IslandMode.Battery -> {
                    val pctText = notification?.text ?: "49%"
                    val textColor = batteryVisualColor(
                        resolveBatteryVisual(
                            notification?.category,
                            notification?.title,
                            pctText.replace("%", "").toFloatOrNull() ?: 50f
                        ),
                        LocalIslandPalette.current.readableCardColor(settings.batteryColor),
                        signal = LocalIslandPalette.current.danger
                    )
                    Text(
                        text = pctText,
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IslandMode.LiveActivity -> {
                    LiveActivityCollapsedRight(notification = notification, settings = settings)
                }
                IslandMode.Navigation -> {
                    NavigationCollapsedRight(notification = notification, settings = settings)
                }
                IslandMode.DownloadUpload -> {
                    DownloadUploadCollapsedRight(notification = notification, settings = settings)
                }
                IslandMode.Hotspot -> {
                    HotspotCollapsedRight(notification = notification, settings = settings)
                }
                IslandMode.Bluetooth -> {
                    BluetoothCollapsedRight(notification = notification, settings = settings)
                }
                IslandMode.Flashlight -> {
                    // The torch's own colour, like every event's right-side value.
                    Text(
                        text = "ON",
                        color = LocalIslandPalette.current.readableCardColor(settings.flashlightColor),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IslandMode.ScreenRecording, IslandMode.AudioRecording -> {
                    RecordingTimerText(notification = notification, color = LocalIslandPalette.current.readableCardColor(settings.screenRecordingColor))
                }
                IslandMode.Timer -> {
                    TimerCountdown(notification = notification, color = LocalIslandPalette.current.readableCardColor(settings.timerColor))
                }
                IslandMode.Stopwatch -> {
                    StopwatchTimer(notification = notification, color = LocalIslandPalette.current.readableCardColor(settings.stopwatchColor))
                }
                IslandMode.Empty -> IdleWidgetSlot(idleWidget, right = true)
            }
            }
        }
        }

        // The small idle circle has no two sides: its one value sits in the middle.
        if (mode == IslandMode.Empty) {
            Box(modifier = Modifier.align(Alignment.Center)) { IdleWidgetCompact(idleWidget) }
        }
    }
}

@Composable
internal fun HotspotCollapsedGlyph(notification: IslandNotification?, settings: SmartIslandSettings = SmartIslandSettings.Default) {
    val hotspotColor = LocalIslandPalette.current.readableCardColor(settings.hotspotColor)
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(LocalIslandPalette.current.tint(0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.WifiTethering,
            contentDescription = "Hotspot",
            tint = LocalIslandPalette.current.text,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun HotspotCollapsedRight(notification: IslandNotification?, settings: SmartIslandSettings) {
    val countText = remember(notification?.text, notification?.title) {
        HotspotUtil.parseDeviceCount(notification?.title, notification?.text).toString()
    }

    Text(
        text = countText,
        color = LocalIslandPalette.current.readableCardColor(settings.hotspotColor),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
internal fun BatteryCollapsedGlyph(notification: IslandNotification?, settings: SmartIslandSettings) {
    val pct = notification?.text?.replace("%", "")?.trim()?.toFloatOrNull() ?: 49f
    val visual = resolveBatteryVisual(notification?.category, notification?.title, pct)
    // Nothing theme: no battery glyph in the pill — a tiny segmented light strip, the same language
    // as the expanded card's glyph strip (fill from the left, red first segment when low).
    val pulse = rememberBatteryPulse(visual)
    BatteryGlyphBar(
        progress = (pct / 100f).coerceIn(0f, 1f),
        isLow = BatteryGlyphStripRules.isLow(pct),
        isLight = LocalIslandPalette.current.isLight,
        modifier = Modifier.graphicsLayer { alpha = if (visual == BatteryVisual.Low) pulse.value else 1f }
    )
}

@Composable
internal fun NotificationGlyph(notification: IslandNotification?, settings: SmartIslandSettings = SmartIslandSettings.Default) {
    val largeIcon = notification?.largeIcon
    val icon = notification?.icon
    val mainIcon = largeIcon ?: icon
    if (mainIcon != null) {
        Box(modifier = Modifier.size(22.dp)) {
            Image(
                bitmap = mainIcon.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
            if (largeIcon != null && icon != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.BottomEnd)
                        .background(Color.Black, CircleShape)
                        .padding(1.dp)
                ) {
                    Image(
                        bitmap = icon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(LocalIslandPalette.current.readableCardColor(settings.notificationDotColor)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = notification?.appName?.firstOrNull()?.uppercase() ?: "S",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AudioVisualizer(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "audio_visualizer")
        val heights = listOf(0.3f to 0.9f, 0.5f to 1.0f, 0.2f to 0.7f)

        heights.forEachIndexed { index, (min, max) ->
            val heightFraction by infiniteTransition.animateFloat(
                initialValue = min,
                targetValue = if (isPlaying) max else min,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 350 + index * 80, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$index"
            )

            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 14.dp)
                    .graphicsLayer {
                        scaleY = if (isPlaying) heightFraction else min
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f)
                    }
                    .clip(RoundedCornerShape(1.dp))
                    .background(color)
            )
        }
    }
}

@Composable
internal fun CallTimer(postTimeMillis: Long, color: Color) {
    var elapsedSeconds by remember(postTimeMillis) {
        mutableLongStateOf(((System.currentTimeMillis() - postTimeMillis) / 1000).coerceAtLeast(0L))
    }
    LaunchedEffect(postTimeMillis) {
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - postTimeMillis) / 1000).coerceAtLeast(0L)
            kotlinx.coroutines.delay(1000)
        }
    }
    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    Text(
        text = "%02d:%02d".format(minutes, seconds),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
internal fun LiveActivityCollapsedGlyph(notification: IslandNotification?, settings: SmartIslandSettings = SmartIslandSettings.Default) {
    val palette = LocalIslandPalette.current
    val brandColor = remember(palette, settings.liveActivityColor) {
        palette.readableCardColor(settings.liveActivityColor)
    }
    val progress = remember(notification) {
        if (notification != null && notification.progressMax > 0) {
            (notification.progress.toFloat() / notification.progressMax.toFloat()).coerceIn(0.15f, 1f)
        } else {
            0.65f
        }
    }

    Box(
        modifier = Modifier.size(24.dp),
        contentAlignment = Alignment.Center
    ) {
        SmoothCircularRingProgress(
            progress = progress,
            color = brandColor,
            strokeWidthDp = 4.8f,
            modifier = Modifier.size(24.dp)
        )
        val mainIcon = notification?.largeIcon ?: notification?.icon
        if (mainIcon != null) {
            Image(
                bitmap = mainIcon.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
            )
        } else {
            NotificationGlyph(notification = notification, settings = settings)
        }
    }
}

@Composable
private fun SmoothCircularRingProgress(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 4.5f
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val strokeWidth = strokeWidthDp.dp.toPx()
        val diameter = size.minDimension - strokeWidth
        val topLeftOffset = androidx.compose.ui.geometry.Offset(strokeWidth / 2f, strokeWidth / 2f)
        val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)

        drawArc(
            color = Color(0x4DFFFFFF),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeftOffset,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        val sweepAngle = (360f * progress.coerceIn(0f, 1f))
        if (sweepAngle > 0f) {
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeftOffset,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun LiveActivityCollapsedRight(notification: IslandNotification?, settings: SmartIslandSettings = SmartIslandSettings.Default) {
    val palette = LocalIslandPalette.current
    val brandColor = remember(palette, settings.liveActivityColor) {
        palette.readableCardColor(settings.liveActivityColor)
    }
    val etaText = remember(notification) {
        if (notification == null) return@remember "Active"
        val text = "${notification.title} ${notification.text}"
        val matcher = java.util.regex.Pattern.compile("(\\d+)\\s*(?:mins?|minutes?|min|m)\\b", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(text)
        if (matcher.find()) {
            "${matcher.group(1)} min"
        } else if (text.lowercase().contains("arrived")) {
            "Arrived"
        } else {
            "Active"
        }
    }

    Text(
        text = etaText,
        color = brandColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
internal fun NavigationCollapsedGlyph(notification: IslandNotification?, settings: SmartIslandSettings = SmartIslandSettings.Default) {
    val navColor = LocalIslandPalette.current.readableCardColor(settings.navigationColor)
    val turnDirection = remember(notification) {
        val title = notification?.title.orEmpty()
        val text = notification?.text.orEmpty()
        com.jero009.essentialisland.util.NavigationParser.parseTurnDirection("$title $text".lowercase())
    }

    val angle = when (turnDirection) {
        com.jero009.essentialisland.util.TurnDirection.LEFT -> -90f
        com.jero009.essentialisland.util.TurnDirection.RIGHT -> 90f
        com.jero009.essentialisland.util.TurnDirection.SLIGHT_LEFT -> -45f
        com.jero009.essentialisland.util.TurnDirection.SLIGHT_RIGHT -> 45f
        com.jero009.essentialisland.util.TurnDirection.U_TURN -> 180f
        else -> 0f
    }

    if (turnDirection == com.jero009.essentialisland.util.TurnDirection.DESTINATION) {
        Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = "Destination",
            tint = LocalIslandPalette.current.text,
            modifier = Modifier.size(18.dp)
        )
    } else {
        Icon(
            imageVector = Icons.Rounded.Navigation,
            contentDescription = "Turn direction",
            tint = LocalIslandPalette.current.text,
            modifier = Modifier
                .size(18.dp)
                .rotate(angle)
        )
    }
}

@Composable
private fun NavigationCollapsedRight(notification: IslandNotification?, settings: SmartIslandSettings = SmartIslandSettings.Default) {
    val distanceText = remember(notification) {
        if (notification == null) return@remember "200 m"
        val title = notification.title
        val text = notification.text
        val pattern = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:m|km|ft|mi|miles?|meters?)\\b", java.util.regex.Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher("$title $text")
        if (matcher.find()) matcher.group(0) else "In 200 m"
    }

    Text(
        text = distanceText,
        color = LocalIslandPalette.current.readableCardColor(settings.navigationColor),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun CustomPremiumTransferIcon(
    isUpload: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    motionProgress: Float = 0.5f,
    alphaFraction: Float = 1f
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        val strokeWidth = 1.8.dp.toPx()
        val arrowHeadWidth = 3.5.dp.toPx()
        val arrowHeadHeight = 3.5.dp.toPx()
        val shaftLength = 6.dp.toPx()

        val startY = if (isUpload) h * 0.95f else -h * 0.15f
        val endY = if (isUpload) -h * 0.15f else h * 0.95f
        val currentCenterY = startY + (endY - startY) * motionProgress

        val tipY = if (isUpload) currentCenterY - shaftLength / 2f else currentCenterY + shaftLength / 2f
        val tailY = if (isUpload) currentCenterY + shaftLength / 2f else currentCenterY - shaftLength / 2f

        val drawAlpha = alphaFraction.coerceIn(0f, 1f)
        val drawColor = color.copy(alpha = drawAlpha)

        drawLine(
            color = drawColor,
            start = androidx.compose.ui.geometry.Offset(cx, tailY),
            end = androidx.compose.ui.geometry.Offset(cx, tipY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        val wingY = if (isUpload) tipY + arrowHeadHeight else tipY - arrowHeadHeight
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx - arrowHeadWidth, wingY)
            lineTo(cx, tipY)
            lineTo(cx + arrowHeadWidth, wingY)
        }
        drawPath(
            path = path,
            color = drawColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        )

        val particleOffsetY = if (isUpload) 4.5.dp.toPx() else -4.5.dp.toPx()
        val particleY = tailY + particleOffsetY
        val particleAlpha = (drawAlpha * 0.5f).coerceIn(0f, 1f)
        drawCircle(
            color = color.copy(alpha = particleAlpha),
            radius = strokeWidth * 0.6f,
            center = androidx.compose.ui.geometry.Offset(cx, particleY)
        )
    }
}

@Composable
private fun DownloadUploadCollapsedRight(
    notification: IslandNotification?,
    settings: SmartIslandSettings = SmartIslandSettings.Default
) {
    val isUpload = notification?.transferKind?.pointsUp == true
    val accentColor = LocalIslandPalette.current.readableCardColor(settings.transferColor)

    val progress = remember(notification) {
        if (notification != null && notification.progressMax > 0) {
            (notification.progress.toFloat() / notification.progressMax.toFloat()).coerceIn(0.1f, 1f)
        } else {
            0.55f
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "downloadUploadAnim")

    val motionFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arrowFlow"
    )

    val arrowAlpha = when {
        motionFraction < 0.2f -> motionFraction / 0.2f
        motionFraction > 0.8f -> (1f - motionFraction) / 0.2f
        else -> 1f
    }.coerceIn(0f, 1f)

    Box(
        modifier = Modifier.size(22.dp),
        contentAlignment = Alignment.Center
    ) {
        SmoothCircularRingProgress(
            progress = progress,
            color = accentColor,
            strokeWidthDp = 2.5f,
            modifier = Modifier.size(19.dp)
        )

        Box(
            modifier = Modifier
                .size(19.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            CustomPremiumTransferIcon(
                isUpload = isUpload,
                color = accentColor,
                motionProgress = motionFraction,
                alphaFraction = arrowAlpha,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
internal fun ScreenRecordingCollapsedGlyph(settings: SmartIslandSettings = SmartIslandSettings.Default, paused: Boolean = false) {
    val infiniteTransition = rememberInfiniteTransition(label = "collapsedRecordingPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val recordingColor = LocalIslandPalette.current.readableCardColor(settings.screenRecordingColor)

    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(recordingColor.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .graphicsLayer { alpha = if (paused) 0.5f else pulseAlpha }
                .clip(CircleShape)
                .background(recordingColor)
        )
    }
}

@Composable
internal fun AudioRecordingCollapsedGlyph(settings: SmartIslandSettings = SmartIslandSettings.Default, paused: Boolean = false) {
    val infiniteTransition = rememberInfiniteTransition(label = "collapsedAudioPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "audioPulseAlpha"
    )
    val color = LocalIslandPalette.current.readableCardColor(settings.screenRecordingColor)
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .size(13.dp)
                .graphicsLayer { alpha = if (paused) 0.5f else pulseAlpha }
        )
    }
}

@Composable
internal fun TimerCollapsedGlyph(notification: IslandNotification?, settings: SmartIslandSettings = SmartIslandSettings.Default) {
    val timerColor = LocalIslandPalette.current.readableCardColor(settings.timerColor)
    val isPaused = remember(notification?.key, notification?.actionIntents, notification?.text, notification?.title) {
        val resumeKeywords = listOf("resume", "start", "play", "continue", "unpause", "reanudar", "reprendre", "weiter", "riprendi", "continuar", "शुरू", "继续", "再開", "возобновить")
        val pausedKeywords = listOf("paused", "pause", "en pause", "pausado", "pausada", "angehalten", "sospeso", "sospesa", "रोक दिया गया", "已暂停", "一時停止中", "приостановлено")
        val actions = notification?.actionIntents.orEmpty()
        actions.any { act ->
            val t = act.title.lowercase()
            resumeKeywords.any { t.contains(it) }
        } || pausedKeywords.any {
            notification?.text?.contains(it, ignoreCase = true) == true ||
            notification?.title?.contains(it, ignoreCase = true) == true
        }
    }
    val infiniteTransition = rememberInfiniteTransition(label = "timerPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "timerPulseScale"
    )

    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(LocalIslandPalette.current.tint(0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.HourglassBottom,
            contentDescription = "Timer",
            tint = LocalIslandPalette.current.text,
            modifier = Modifier
                .size(13.dp)
                .graphicsLayer {
                    if (!isPaused) {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                }
        )
    }
}

@Composable
internal fun StopwatchCollapsedGlyph(notification: IslandNotification?, settings: SmartIslandSettings = SmartIslandSettings.Default) {
    val stopwatchColor = LocalIslandPalette.current.readableCardColor(settings.stopwatchColor)
    val infiniteTransition = rememberInfiniteTransition(label = "stopwatchRotate")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stopwatchRot"
    )

    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(LocalIslandPalette.current.tint(0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AvTimer,
            contentDescription = "Stopwatch",
            tint = LocalIslandPalette.current.text,
            modifier = Modifier
                .size(14.dp)
                .graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
internal fun TimerCountdown(notification: IslandNotification?, color: Color) {
    val isMiuiRom = com.jero009.essentialisland.util.OemDeviceRules.isMiuiOrHyperOs()
    val isPaused = remember(notification?.key, notification?.actionIntents, notification?.text, notification?.title) {
        val resumeKeywords = listOf("resume", "start", "play", "continue", "unpause", "reanudar", "reprendre", "weiter", "riprendi", "continuar", "शुरू", "继续", "再開", "возобновить")
        val pausedKeywords = listOf("paused", "pause", "en pause", "pausado", "pausada", "angehalten", "sospeso", "sospesa", "रोक दिया गया", "已暂停", "一時停止中", "приостановлено")
        val actions = notification?.actionIntents.orEmpty()
        actions.any { act ->
            val t = act.title.lowercase()
            resumeKeywords.any { t.contains(it) }
        } || pausedKeywords.any {
            notification?.text?.contains(it, ignoreCase = true) == true ||
            notification?.title?.contains(it, ignoreCase = true) == true
        }
    }

    val targetTime = notification?.timeMillis ?: remember { System.currentTimeMillis() + 300000L }
    // Exact cards truncate to whole seconds like the shade.
    val exact = !isMiuiRom && notification?.exactClock == true

    var remainingSec by remember(notification?.key) {
        val parsed = notification?.let { TimerStopwatchParser.parseTimerRemainingSeconds(it) }
        val rem = if (isMiuiRom) {
            notification?.timerRemainingSeconds
                ?: if (parsed != null && parsed > 0L) {
                    parsed
                } else if (targetTime > System.currentTimeMillis()) {
                    ((targetTime - System.currentTimeMillis() + 500L) / 1000L).coerceAtLeast(0L)
                } else {
                    0L
                }
        } else {
            if (exact && !isPaused && targetTime > System.currentTimeMillis()) {
                com.jero009.essentialisland.util.TimerClock.secondsLeft(targetTime - System.currentTimeMillis())
            } else if (parsed != null && parsed > 0) {
                parsed
            } else if (targetTime > System.currentTimeMillis()) {
                ((targetTime - System.currentTimeMillis() + 500L) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
        }
        mutableLongStateOf(rem)
    }

    // The paused remaining time the listener froze; the text of a paused timer can still show its full length.
    val frozenSec = if (isPaused && notification?.recordingPaused == true) {
        notification.recordingFrozenMs?.let {
            com.jero009.essentialisland.util.TimerClock.displaySeconds(it, exact, 500L)
        }
    } else {
        null
    }

    LaunchedEffect(notification?.text, notification?.title, notification?.timerRemainingSeconds) {
        if (isPaused && notification != null) {
            if (isMiuiRom) {
                val pausedRemaining = notification.timerRemainingSeconds
                    ?: TimerStopwatchParser.parseTimerRemainingSeconds(notification)

                if (pausedRemaining != null && pausedRemaining >= 0L) {
                    remainingSec = pausedRemaining
                }
            } else {
                if (frozenSec == null) {
                    val parsed = TimerStopwatchParser.parseTimerRemainingSeconds(notification)
                    if (parsed != null && parsed > 0) {
                        remainingSec = parsed
                    }
                }
            }
        }
    }

    LaunchedEffect(notification?.key, targetTime, isPaused, notification?.timerRemainingSeconds) {
        if (isMiuiRom) {
            if (isPaused) {
                notification?.timerRemainingSeconds?.let {
                    remainingSec = it
                }
            } else {
                while (true) {
                    val now = System.currentTimeMillis()
                    val rem = if (targetTime > now) {
                        ((targetTime - now + 999L) / 1000L).coerceAtLeast(0L)
                    } else {
                        0L
                    }
                    remainingSec = rem
                    if (rem <= 0L) break
                    kotlinx.coroutines.delay(100L)
                }
            }
        } else {
            if (!isPaused) {
                while (true) {
                    val now = System.currentTimeMillis()
                    val remMs = (targetTime - now).coerceAtLeast(0L)
                    val rem = com.jero009.essentialisland.util.TimerClock.displaySeconds(remMs, exact, 500L)
                    remainingSec = rem
                    if (exact) {
                        if (remMs <= 0L) break
                        // Wake just after the shown second changes.
                        kotlinx.coroutines.delay(com.jero009.essentialisland.util.TimerClock.msToNextTick(remMs))
                    } else {
                        if (rem <= 0L) break
                        kotlinx.coroutines.delay(500L)
                    }
                }
            }
        }
    }

    val shownSec = if (isMiuiRom) remainingSec else (frozenSec ?: remainingSec)
    val text = remember(shownSec) {
        TimerStopwatchParser.formatTime(shownSec)
    }

    Text(
        text = text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
internal fun StopwatchTimer(notification: IslandNotification?, color: Color) {
    if (com.jero009.essentialisland.util.OemDeviceRules.isMiuiOrHyperOs()) {
        val startTime = notification?.timeMillis
            ?: remember { System.currentTimeMillis() }

        val frozenElapsedSeconds = notification?.stopwatchElapsedSeconds
        val chronometerBase = notification?.stopwatchChronometerBase

        val isPaused = remember(
            notification?.key,
            notification?.actionIntents,
            notification?.title,
            notification?.text,
            frozenElapsedSeconds
        ) {
            frozenElapsedSeconds != null ||
                notification?.actionIntents?.any {
                    it.title.contains("resume", ignoreCase = true) ||
                        it.title.contains("start", ignoreCase = true)
                } == true ||
                notification?.title?.contains("paused", ignoreCase = true) == true ||
                notification?.text?.contains("paused", ignoreCase = true) == true
        }

        var elapsedSeconds by remember(
            notification?.key,
            startTime,
            frozenElapsedSeconds,
            chronometerBase
        ) {
            mutableStateOf(
                frozenElapsedSeconds
                    ?: chronometerBase?.let { base ->
                        (
                            (android.os.SystemClock.elapsedRealtime() - base) / 1000L
                        ).coerceAtLeast(0L)
                    }
                    ?: ((System.currentTimeMillis() - startTime) / 1000L)
                        .coerceAtLeast(0L)
            )
        }

        LaunchedEffect(
            notification?.key,
            startTime,
            isPaused,
            frozenElapsedSeconds,
            chronometerBase
        ) {
            if (frozenElapsedSeconds != null) {
                elapsedSeconds = frozenElapsedSeconds
            } else if (!isPaused) {
                while (true) {
                    val clockElapsed = chronometerBase?.let { base ->
                        (
                            (android.os.SystemClock.elapsedRealtime() - base) / 1000L
                        ).coerceAtLeast(0L)
                    }

                    elapsedSeconds = clockElapsed
                        ?: ((System.currentTimeMillis() - startTime) / 1000L)
                            .coerceAtLeast(0L)

                    kotlinx.coroutines.delay(100L)
                }
            }
        }

        val text = remember(elapsedSeconds) {
            com.jero009.essentialisland.util.TimerStopwatchParser.formatTime(elapsedSeconds)
        }

        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    } else {
        // Same clock as the expanded card: frozen while paused, never recomputed from the wall clock.
        val seconds = rememberRecordingSeconds(notification)
        Text(
            text = com.jero009.essentialisland.util.TimerStopwatchParser.formatTime(seconds),
            color = if (notification?.recordingFrozenMs != null) color.copy(alpha = 0.6f) else color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun BluetoothCollapsedRight(
    notification: IslandNotification?,
    settings: SmartIslandSettings
) {
    val batteryLevel = remember(notification?.text, notification?.progress) {
        DeviceBatteryLevel.resolve(notification?.progress ?: 0, notification?.progressMax ?: 0, notification?.text)
    }

    if (notification?.category == "wifi" || notification?.category == "wifi_disconnected") {
        // Same glyph as the expanded card: looping arcs while connected, slashed and still when lost. Portrait pill
        // and landscape cutout alike.
        com.jero009.essentialisland.ui.expanded.WifiArcs(
            accent = com.jero009.essentialisland.ui.expanded.connectivityAccent(notification.category, LocalIslandPalette.current.text),
            lost = notification.category == "wifi_disconnected",
            modifier = Modifier.size(20.dp)
        )
    } else if (notification?.category == "vpn" ||
        com.jero009.essentialisland.ui.expanded.isWiredCategory(notification?.category) ||
        com.jero009.essentialisland.ui.expanded.isConnectionLost(notification?.category)
    ) {
        com.jero009.essentialisland.ui.expanded.SlashableIcon(
            imageVector = com.jero009.essentialisland.ui.expanded.connectivityIcon(notification?.category),
            contentDescription = "Connection",
            tint = com.jero009.essentialisland.ui.expanded.connectivityAccent(notification?.category, LocalIslandPalette.current.text),
            slashed = com.jero009.essentialisland.ui.expanded.isUnpluggedWired(notification?.category),
            modifier = Modifier.size(20.dp)
        )
    } else if (notification?.category == "vibration" || notification?.category == "dnd") {
        // The vibration / Do Not Disturb mode cards: device-state cards with one value — the ink
        // glyph sits in the pill's left slot, a plain muted "ON" here. Red stays signal-only.
        Text(
            text = "ON",
            color = LocalIslandPalette.current.text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    } else if (!settings.showBluetoothBattery || batteryLevel == null) {
        Image(
            painter = painterResource(id = com.jero009.essentialisland.R.drawable.ic_bluetooth_device),
            contentDescription = "Bluetooth Device",
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
        )
    } else {
        var showBattery by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            while (true) {
                kotlinx.coroutines.delay(3000L)
                showBattery = !showBattery
            }
        }

        AnimatedContent(
            targetState = showBattery,
            transitionSpec = {
                (fadeIn(animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f)) +
                        scaleIn(initialScale = 0.72f, animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f)))
                    .togetherWith(
                        fadeOut(animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f)) +
                                scaleOut(targetScale = 0.72f, animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f))
                    )
            },
            label = "BluetoothCollapsedSwitch"
        ) { isBatteryState ->
            if (isBatteryState) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val batteryColor = if (batteryLevel <= 20) LocalIslandPalette.current.danger else LocalIslandPalette.current.text
                    // The device's battery as the same segmented glyph strip the phone's battery
                    // uses, read at pill size: fill from the leading edge, red leading segment
                    // when the device is low. No level reported: the branch is never reached.
                    BatteryGlyphBar(
                        progress = (batteryLevel / 100f).coerceIn(0f, 1f),
                        isLow = BatteryGlyphStripRules.isLow(batteryLevel.toFloat()),
                        isLight = LocalIslandPalette.current.isLight,
                        width = 16.dp,
                        height = 4.dp
                    )
                    Text(
                        text = "$batteryLevel%",
                        color = batteryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(LocalIslandPalette.current.readableCardColor(settings.bluetoothColor).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (notification?.category == "bt_earbuds") com.jero009.essentialisland.ui.EarbudsGlyph else Icons.Rounded.Headphones,
                        contentDescription = "Earbuds",
                        tint = LocalIslandPalette.current.text,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

private val COLLAPSED_TRANSLATION_MAX_DP = 32.dp

// Comfortable, symmetric breathing room (v1.26.3): the collapsed pill tracks its content, so the
// slots' edge insets are the pill's visible padding — one shared value with the cutout placement
// constants the width floor guarantees (util/CutoutClearanceRules).
private val LEFT_SLOT_PADDING_START_DP = PillCutoutClearance.SLOT_START_PADDING_DP
private val RIGHT_SLOT_PADDING_END_DP = PillCutoutClearance.SLOT_END_PADDING_DP

/**
 * Reports the collapsed pill's two content slots' natural widths up to the pill-width floor
 * ([com.jero009.essentialisland.util.CutoutClearanceRules] via IslandViewModel); a null report
 * clears it. Provided by the overlay service for the primary pill only — previews and the
 * landscape side pills provide nothing.
 */
val LocalPillSlotWidthReport = androidx.compose.runtime.staticCompositionLocalOf<((com.jero009.essentialisland.util.PillSlotContentWidths?) -> Unit)?> { null }

/**
 * Keeps one pill content slot clear of the camera hole: the node is as wide as its safe side
 * segment (hole edge minus the content gap), and content wider than that segment is placed on the
 * opposite side of the hole instead of crossing it. The placed content rect is defensively clamped
 * so it can never leave the pill's rounded bounds, whatever the mapped hole geometry claims. A null
 * clearance (no cutout, not the primary pill, or the hole above / below the pill band) measures and
 * places exactly as before. [onNaturalWidth] reports the content's unconstrained width so the
 * content-aware pill width floor can track what the slots actually hold.
 */
@Composable
private fun CutoutSafeSlot(
    clearance: PillCutoutClearance?,
    rightSide: Boolean,
    onNaturalWidth: ((Float) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(content = { content() }) { measurables, constraints ->
        if (measurables.isEmpty()) return@Layout layout(0, 0) {}
        // Unconstrained width: the slot content never wraps to the pill's current width, so both
        // the reported width and the placement stay independent of the pill's stretch animation.
        val placeable = measurables.first().measure(
            constraints.copy(minWidth = 0, minHeight = 0, maxWidth = Constraints.Infinity)
        )
        val natural = placeable.width.toFloat()
        onNaturalWidth?.invoke(natural)
        val active = clearance != null && clearance.crossesBand
        if (!active) {
            val plainWidth = natural.roundToInt().coerceIn(0, constraints.maxWidth)
            // Defensive: content wider than the node never leaves the pill — right-aligned on the
            // right slot (its right edge is the pill's end padding), left-anchored on the left one.
            val plainX = if (rightSide) minOf(0f, plainWidth - natural) else 0f
            return@Layout layout(plainWidth, placeable.height) {
                placeable.placeRelative(plainX.roundToInt(), 0)
            }
        }
        val c = clearance!!
        // The placement API speaks dp, the measure lambda speaks px (v1.26.3 fix): the raw pixel
        // width was fed in as dp — inflated by the density it threw every slot onto the "wider than
        // its segment" branch, and the dp results were applied as px offsets. Short content ended
        // up bunched inward and partially under the mapped hole. Convert at the boundary.
        val naturalDp = natural.toDp().value
        val placement = if (rightSide) c.rightSlotPlacement(naturalDp) else c.leftSlotPlacement(naturalDp)
        val nodeWidth = placement.nodeWidthDp.dp.roundToPx()
        val nodeLeftPx = if (rightSide) {
            // The node hugs the pill's right padding, so its left edge is pillWidth - endPad - width.
            c.pillWidthDp.dp.roundToPx() - PillCutoutClearance.SLOT_END_PADDING_DP.dp.roundToPx() - nodeWidth
        } else {
            // The node hugs the pill's left padding.
            PillCutoutClearance.SLOT_START_PADDING_DP.dp.roundToPx()
        }
        // Pill-local content left edge from the geometry, clamped inside the pill's bounds.
        val pillLocalLeftDp = placement.contentLeftDp.coerceIn(0f, (c.pillWidthDp - naturalDp).coerceAtLeast(0f))
        var childX = pillLocalLeftDp.dp.roundToPx() - nodeLeftPx
        // Hard node-local guarantee: content that fits the node stays inside it; content wider than
        // the node (moved to the opposite side of the hole) pins its outer edge to the node's outer
        // edge — the pill's own padding boundary — so it can never leave the pill's rounded bounds.
        childX = if (naturalDp <= placement.nodeWidthDp) {
            childX.coerceIn(0, nodeWidth - placeable.width)
        } else if (rightSide) {
            minOf(childX, nodeWidth - placeable.width).coerceAtLeast(-nodeLeftPx)
        } else {
            maxOf(childX, 0)
        }
        layout(nodeWidth, placeable.height) {
            placeable.placeRelative(childX, 0)
        }
    }
}
