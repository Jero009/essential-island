/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.expanded

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material3.Icon
import com.jero009.essentialisland.ui.IslandText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.model.IslandNotification
import com.jero009.essentialisland.ui.bounceClick
import com.jero009.essentialisland.ui.components.FlashlightVisual

/**
 * The Nothing flashlight card: the torch itself on the left — a quiet disc whose halo and LED dot
 * breathe while it burns — the plain word "Flashlight" with one muted status line, and a stadium
 * turn-off chip on the right. No filled Material button, no gradients; the accent is the torch's
 * own colour and it only glows.
 */
@Composable
fun FlashlightExpanded(
    notification: IslandNotification?,
    bottomPadding: Dp,
    onCollapse: () -> Unit,
    settings: SmartIslandSettings = SmartIslandSettings.Default
) {
    val context = LocalContext.current
    val torchColor = LocalIslandPalette.current.readableCardColor(settings.flashlightColor)

    // The breath: the halo and the LED dot swing between 0 and 1, slow and soft.
    val transition = rememberInfiniteTransition(label = "torchBreath")
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "torchBreathValue"
    )
    val glow = FlashlightVisual.glowAlpha(breath)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(start = 18.dp, top = 20.dp, end = 18.dp, bottom = bottomPadding)
            .height(56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // The torch: a breathing halo behind the quiet disc, the glyph carries the semantics.
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(torchColor.copy(alpha = 0.16f * glow)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(LocalIslandPalette.current.tint(0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FlashlightOn,
                        contentDescription = "Flashlight Active",
                        tint = LocalIslandPalette.current.text,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column {
                Text(
                    text = "Flashlight",
                    color = LocalIslandPalette.current.text,
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // The LED dot: the torch's colour, breathing with the halo.
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .graphicsLayer { alpha = glow }
                            .clip(CircleShape)
                            .background(torchColor)
                    )
                    Text(
                        text = FlashlightVisual.statusLine(isOn = true),
                        color = LocalIslandPalette.current.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }
        }

        // The turn-off chip: a quiet stadium pill, ink on the card, like every action chip.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(LocalIslandPalette.current.tint(0.2f))
                .bounceClick {
                    turnOffFlashlight(context)
                    onCollapse()
                }
                .padding(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Power,
                contentDescription = null,
                tint = LocalIslandPalette.current.text,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Turn off",
                color = LocalIslandPalette.current.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

fun turnOffFlashlight(context: Context) {
    try {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        if (cameraId != null) {
            cameraManager.setTorchMode(cameraId, false)
        }
    } catch (_: Exception) {}
}
