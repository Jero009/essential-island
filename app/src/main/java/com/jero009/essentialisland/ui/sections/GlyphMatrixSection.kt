/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.sections

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jero009.essentialisland.R
import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.data.SmartIslandSettingsRepository
import com.jero009.essentialisland.service.GlyphMatrixCoordinator
import com.jero009.essentialisland.ui.FeatureDetailSection
import com.jero009.essentialisland.ui.SliderSettingItem
import com.jero009.essentialisland.ui.glass.Switch
import com.jero009.essentialisland.util.GlyphCapability
import com.jero009.essentialisland.util.GlyphCapabilityResolver
import kotlinx.coroutines.launch

/** Screenshot tone: big radii, container-color-only cards, no BorderStroke (banned). */
internal val GLYPH_CARD_SHAPE = RoundedCornerShape(20.dp)

/**
 * The Glyph main page (replica of Nothing's Glyph screen, screenshot 1): Essential Notifications
 * wide card, Tools and Triggers groups (unimplemented controls are honest disabled "Coming later"
 * cards), the physical "Test matrix" control, the epilepsy warning line, plus our master switch /
 * flash tuning and the capability banner with build diagnostics.
 *
 * NOTE: no verticalScroll — DetailScreenHost already provides it (nested scroller = crash).
 */
@Composable
internal fun GlyphMatrixSection(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    onNavigateTo: (FeatureDetailSection) -> Unit = {},
) {
    val capability = remember {
        GlyphCapabilityResolver.resolve(
            manufacturer = Build.MANUFACTURER,
            deviceModel = Build.MODEL,
            systemVersion = GlyphCapabilityResolver.systemVersionOf(Build.VERSION.INCREMENTAL, Build.DISPLAY),
            sdkPresent = true,
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!capability.supported) {
            GlyphCapabilityBanner(capability)
        }

        // Ungated diagnostics (standing lesson): the register/push status line makes bind races
        // visible on-device — "register=ok matrix=13 push=queued" is the healthy shape.
        Text(
            text = "Glyph Matrix status: ${GlyphMatrixCoordinator.statusLine()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        GlyphMasterCard(settings = settings, repository = repository)

        GlyphWideCard(
            title = stringResource(R.string.glyph_essential_notifications_title),
            subtitle = stringResource(R.string.glyph_essential_notifications_subtitle),
            icon = Icons.Rounded.Notifications,
            onClick = { onNavigateTo(FeatureDetailSection.GlyphMatrixRules) },
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.GridOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            },
        )

        GlyphSectionLabel(stringResource(R.string.glyph_tools_header))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlyphComingLaterCard(
                title = stringResource(R.string.glyph_tool_alwayson_title),
                subtitle = stringResource(R.string.glyph_tool_alwayson_subtitle),
                toggleChecked = false,
                modifier = Modifier.weight(1f),
            )
            GlyphComingLaterCard(
                title = stringResource(R.string.glyph_tool_timer_title),
                subtitle = stringResource(R.string.glyph_tool_timer_subtitle),
                modifier = Modifier.weight(1f),
            )
        }

        GlyphSectionLabel(stringResource(R.string.glyph_triggers_header))
        GlyphComingLaterCard(
            title = stringResource(R.string.glyph_trigger_flip_title),
            subtitle = stringResource(R.string.glyph_trigger_flip_subtitle),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlyphComingLaterCard(
                title = stringResource(R.string.glyph_trigger_volume_title),
                subtitle = stringResource(R.string.glyph_trigger_volume_subtitle),
                toggleChecked = true,
                modifier = Modifier.weight(1f),
            )
            GlyphComingLaterCard(
                title = stringResource(R.string.glyph_trigger_progress_title),
                subtitle = stringResource(R.string.glyph_trigger_progress_subtitle),
                toggleChecked = false,
                modifier = Modifier.weight(1f),
            )
        }

        GlyphTestMatrixCard(settings = settings)

        if (settings.glyphMatrixEnabled) {
            GlyphTuningCard(settings = settings, repository = repository)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.glyph_epilepsy_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Wide card with icon/title/subtitle (+ optional trailing content) — screenshot 1's row shape. */
@Composable
internal fun GlyphWideCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(GLYPH_CARD_SHAPE)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing?.invoke()
    }
}

/** "Test matrix": lights EVERY LED at full brightness for the configured flash duration. */
@Composable
private fun GlyphTestMatrixCard(settings: SmartIslandSettings) {
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GLYPH_CARD_SHAPE)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.glyph_test_matrix_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.glyph_test_matrix_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = { GlyphMatrixCoordinator.flashTestFrame() },
            enabled = settings.glyphMatrixEnabled,
            // Nothing accent control: WHITE pill with black ink (dark look) via the scheme's
            // default primary/onPrimary pair — the inversion handles the light look, and the
            // default disabled pair dims the control to ~40% when the matrix is off.
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.glyph_test_matrix_button),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Banner shown on unsupported devices, with the raw build fields shipped as diagnostics. */
@Composable
private fun GlyphCapabilityBanner(capability: GlyphCapability) {
    val reasonText = when (capability.reason) {
        "not_nothing_device" -> stringResource(R.string.glyph_banner_reason_not_nothing)
        "glyph_service_unavailable" -> stringResource(R.string.glyph_banner_reason_no_service)
        GlyphCapabilityResolver.REASON_SYSTEM_VERSION_UNKNOWN -> stringResource(R.string.glyph_banner_reason_version_unknown)
        "system_version_too_old" -> stringResource(
            R.string.glyph_banner_reason_version_old,
            GlyphCapabilityResolver.MIN_SYSTEM_VERSION.toString(),
        )
        else -> stringResource(R.string.glyph_banner_reason_generic)
    }
    val parsedSystemVersion = GlyphCapabilityResolver.systemVersionOf(Build.VERSION.INCREMENTAL, Build.DISPLAY)
    val buildInfo = stringResource(
        R.string.glyph_banner_build_info,
        Build.MANUFACTURER,
        Build.MODEL,
        if (parsedSystemVersion == 0L) "?" else parsedSystemVersion.toString(),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = com.jero009.essentialisland.ui.NothingRed,
                modifier = Modifier.size(24.dp),
            )
            Column {
                Text(
                    text = stringResource(R.string.glyph_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = reasonText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = buildInfo,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Master switch + scope copy (unmatched notifications stay silent; island never changes). */
@Composable
private fun GlyphMasterCard(settings: SmartIslandSettings, repository: SmartIslandSettingsRepository) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GLYPH_CARD_SHAPE)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.glyph_master_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.glyph_unmatched_silent_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = settings.glyphMatrixEnabled,
            onCheckedChange = { enabled ->
                scope.launch {
                    repository.setGlyphMatrixEnabled(enabled)
                    if (enabled) {
                        // Idempotent: a no-op when the listener already attached the coordinator.
                        GlyphMatrixCoordinator.attach(context.applicationContext)
                    }
                }
            }
        )
    }
}

/** Brightness and flash duration sliders, persisted through the existing repository setters. */
@Composable
private fun GlyphTuningCard(settings: SmartIslandSettings, repository: SmartIslandSettingsRepository) {
    val scope = rememberCoroutineScope()

    var brightness by remember(settings.glyphBrightness) {
        mutableStateOf(settings.glyphBrightness.toFloat())
    }
    var flashSeconds by remember(settings.glyphFlashSeconds) {
        mutableStateOf(settings.glyphFlashSeconds)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GLYPH_CARD_SHAPE)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.glyph_tuning_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        SliderSettingItem(
            label = stringResource(R.string.glyph_brightness_label),
            value = brightness,
            range = 0f..100f,
            onValueChange = { brightness = it },
            onValueChangeFinished = { scope.launch { repository.setGlyphBrightness(brightness.toInt()) } },
            suffix = "%",
            step = 5f,
        )
        SliderSettingItem(
            label = stringResource(R.string.glyph_flash_label),
            value = flashSeconds,
            range = SmartIslandSettings.MIN_GLYPH_FLASH_SECONDS..SmartIslandSettings.MAX_GLYPH_FLASH_SECONDS,
            onValueChange = { flashSeconds = it },
            onValueChangeFinished = { scope.launch { repository.setGlyphFlashSeconds(flashSeconds) } },
            suffix = "s",
            step = 0.25f,
        )
    }
}
