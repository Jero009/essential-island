/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.expanded

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.model.IslandNotification

/** Voice / audio recorder apps: mic glyph, timer, and the recorder's own Pause/Resume and Stop buttons. */
@Composable
fun AudioRecordingExpanded(
    notification: IslandNotification?,
    bottomPadding: Dp,
    onCollapse: () -> Unit,
    settings: SmartIslandSettings = SmartIslandSettings.Default
) {
    RecorderCard(
        notification = notification,
        bottomPadding = bottomPadding,
        onCollapse = onCollapse,
        accent = LocalIslandPalette.current.readableCardColor(settings.screenRecordingColor),
        defaultTitle = "Audio recording",
        statusLabel = "Audio recording",
        leadingIcon = Icons.Rounded.Mic
    )
}
