/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.sections

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jero009.essentialisland.R
import com.jero009.essentialisland.data.AppShortcutProvider
import com.jero009.essentialisland.data.GlyphCustomGlyph
import com.jero009.essentialisland.data.GlyphCustomGlyphs
import com.jero009.essentialisland.data.GlyphNotificationRule
import com.jero009.essentialisland.data.LaunchableApp
import com.jero009.essentialisland.data.NotificationHistoryEntry
import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.data.SmartIslandSettingsRepository
import com.jero009.essentialisland.service.GlyphMatrixCoordinator
import com.jero009.essentialisland.di.SmartIslandRepositories
import com.jero009.essentialisland.model.GlyphGlyphLibrary
import com.jero009.essentialisland.model.GlyphRuleChips
import com.jero009.essentialisland.model.GlyphRuleSummary
import com.jero009.essentialisland.ui.components.GlyphMatrixPreview
import com.jero009.essentialisland.ui.components.GlyphMatrixPreviewColors
import com.jero009.essentialisland.ui.pickers.rememberAppIcon
import com.jero009.essentialisland.util.GlyphRuleMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The Glyph rules UI replica (Nothing screenshots 2/3/4/5): rule list, full-page rule editor
 * with the sentence card and stacked Apps/Contacts/Keywords cards, and the "Choose an icon"
 * picker. No verticalScroll anywhere — DetailScreenHost provides it.
 */

// ── Screen 2: rule list ─────────────────────────────────────────────────────────────────────

@Composable
internal fun GlyphRulesListSection(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    onBack: () -> Unit = {},
    onNavigateTo: (com.jero009.essentialisland.ui.FeatureDetailSection) -> Unit = {},
) {
    val state = rememberGlyphRulesState(settings, repository)
    val context = LocalContext.current
    val installedApps by produceState(initialValue = emptyList<LaunchableApp>(), context) {
        value = withContext(Dispatchers.IO) { AppShortcutProvider.installedApps(context) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.rules.isEmpty()) {
            Text(
                text = stringResource(R.string.glyph_rules_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        state.rules.forEach { rule ->
            val customs = rememberGlyphCustoms(settings)
            GlyphRuleCard(
                rule = rule,
                appLabels = resolveAppLabels(rule.matchPackages, installedApps),
                customGrid = rememberCustomGrid(rule.glyphId, customs),
                onToggle = { enabled -> state.upsert(rule.copy(enabled = enabled)) },
                onOpen = {
                    GlyphMatrixUiSession.editingRuleId = rule.id
                    GlyphMatrixUiSession.draft = rule
                    GlyphMatrixUiSession.pushReturn(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixRules)
                    onNavigateTo(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixRuleEditor)
                },
            )
        }
        // Bottom-right "+ New rule" pill (screenshot 2).
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    val rule = GlyphNotificationRule(id = GlyphNotificationRule.newId())
                    state.upsert(rule)
                    GlyphMatrixUiSession.editingRuleId = rule.id
                    GlyphMatrixUiSession.draft = rule
                    GlyphMatrixUiSession.pushReturn(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixRules)
                    onNavigateTo(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixRuleEditor)
                },
                enabled = state.rules.size < GlyphNotificationRule.MAX_RULES,
                shape = RoundedCornerShape(50),
                // Screenshot 2: WHITE pill, black text, floating over the last card.
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.glyph_new_rule),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun GlyphRuleCard(
    rule: GlyphNotificationRule,
    appLabels: Map<String, String>,
    customGrid: IntArray?,
    onToggle: (Boolean) -> Unit,
    onOpen: () -> Unit,
) {
    val labels = remember(rule.matchPackages, appLabels) {
        rule.matchPackages.map { appLabels[it] ?: it }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GLYPH_CARD_SHAPE)
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onOpen() }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = rule.name.ifBlank { stringResource(R.string.glyph_rule_untitled) },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (rule.enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.weight(1f),
            )
            com.jero009.essentialisland.ui.glass.Switch(
                checked = rule.enabled,
                onCheckedChange = { onToggle(it) },
            )
        }
        Text(
            text = GlyphRuleSummary.build(rule.matchContacts, labels),
            style = MaterialTheme.typography.bodySmall,
            color = if (rule.enabled) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        )
        // Inner darker preview row: glyph circle | divider | app chips, grey "+", contact chips.
        // A DISABLED rule dims its whole preview row (screenshot 2, the Calendar card).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.alpha(if (rule.enabled) 1f else 0.4f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlyphGlyphCircle(glyphId = rule.glyphId, size = 44.dp, customGrid = customGrid)
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 28.dp)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rule.matchPackages.forEach { pkg ->
                        GlyphAppIconChip(packageName = pkg, labelFallback = appLabels[pkg] ?: pkg)
                    }
                    if (rule.matchContacts.isNotEmpty()) {
                        // The small grey "+" separator between apps and contacts (screenshot 2).
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        GlyphRuleChips.initials(rule.matchContacts).forEach { letter ->
                            GlyphLetterChip(letter)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GlyphAppIconChip(packageName: String, labelFallback: String, modifier: Modifier = Modifier) {
    val icon = rememberAppIcon(packageName)
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            androidx.compose.foundation.Image(
                bitmap = icon,
                contentDescription = labelFallback,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape),
            )
        } else {
            Text(
                text = GlyphRuleChips.initials(listOf(labelFallback)).first(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun resolveAppLabels(packages: List<String>, installedApps: List<LaunchableApp>): Map<String, String> =
    packages.associateWith { pkg -> installedApps.firstOrNull { it.packageName == pkg }?.label ?: pkg }

// ── Screen 3/5: rule editor ─────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GlyphRuleEditorSection(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    onBack: () -> Unit = {},
    onNavigateTo: (com.jero009.essentialisland.ui.FeatureDetailSection) -> Unit = {},
) {
    val state = rememberGlyphRulesState(settings, repository)
    val context = LocalContext.current
    val draft = GlyphMatrixUiSession.draft

    if (draft == null) {
        // Deep-link/session loss guard: nothing to edit, go back.
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val installedApps by produceState(initialValue = emptyList<LaunchableApp>(), context) {
        value = withContext(Dispatchers.IO) { AppShortcutProvider.installedApps(context) }
    }
    val installed = installedApps
    // The picker's confirm lands here; the draft (in the session) survives the round-trip.
    LaunchedEffect(GlyphMatrixUiSession.pickerResultGlyphId) {
        val picked = GlyphMatrixUiSession.pickerResultGlyphId
        if (picked != null) {
            GlyphMatrixUiSession.draft = draft.copy(glyphId = picked)
            GlyphMatrixUiSession.pickerResultGlyphId = null
        }
    }

    fun updateDraft(rule: GlyphNotificationRule) {
        GlyphMatrixUiSession.draft = rule
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Top bar right side: 3-dot overflow (delete) + circular confirm check (host bar has back = X).
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            var menuOpen by remember { mutableStateOf(false) }
            Box {
                FilledIconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.glyph_editor_menu))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.glyph_rule_delete), color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuOpen = false
                            state.delete(draft.id)
                            GlyphMatrixUiSession.draft = null
                            GlyphMatrixUiSession.editingRuleId = null
                            val returnTo = GlyphMatrixUiSession.popReturn()
                            if (returnTo != null) onNavigateTo(returnTo) else onBack()
                        },
                    )
                }
            }
            FilledIconButton(
                onClick = {
                    state.upsert(draft)
                    GlyphMatrixUiSession.draft = null
                    GlyphMatrixUiSession.editingRuleId = null
                    // Pop exactly one destination (the rule list), not the whole flow.
                    val returnTo = GlyphMatrixUiSession.popReturn()
                    if (returnTo != null) onNavigateTo(returnTo) else onBack()
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.glyph_editor_save))
            }
        }

        // The sentence card (screenshot 3): "message from [apps] mentioning [contacts] then [glyph] will light up".
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(GLYPH_CARD_SHAPE)
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlyphSentenceText(stringResource(R.string.glyph_sentence_from))
                if (draft.matchPackages.isEmpty()) {
                    GlyphSentenceBold(stringResource(R.string.glyph_sentence_anything))
                } else {
                    draft.matchPackages.forEach { pkg ->
                        GlyphAppIconChip(packageName = pkg, labelFallback = installed.firstOrNull { it.packageName == pkg }?.label ?: pkg)
                    }
                }
                GlyphSentenceText(stringResource(R.string.glyph_sentence_mentioning))
                if (draft.matchContacts.isEmpty()) {
                    GlyphSentenceBold(stringResource(R.string.glyph_sentence_anything))
                } else {
                    GlyphRuleChips.initials(draft.matchContacts).forEach { letter -> GlyphLetterChip(letter) }
                }
                GlyphSentenceText(stringResource(R.string.glyph_sentence_then))
                val customs = rememberGlyphCustoms(settings)
                Box(
                    modifier = Modifier.clickable {
                        GlyphMatrixUiSession.pickerResultGlyphId = null
                        GlyphMatrixUiSession.pushReturn(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixRuleEditor)
                        onNavigateTo(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixIconPicker)
                    },
                ) {
                    GlyphGlyphCircle(
                        glyphId = draft.glyphId,
                        size = 44.dp,
                        customGrid = rememberCustomGrid(draft.glyphId, customs),
                    )
                }
                GlyphSentenceText(stringResource(R.string.glyph_sentence_will_light))
            }
        }

        // Rule name card with pencil-affordance darker inner field.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(GLYPH_CARD_SHAPE)
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = stringResource(R.string.glyph_rule_name_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.glyph_rule_name_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            OutlinedTextField(
                value = draft.name,
                onValueChange = { name -> updateDraft(draft.copy(name = name.take(GlyphNotificationRule.MAX_NAME_LENGTH))) },
                placeholder = { Text(stringResource(R.string.glyph_rule_untitled)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    // Nothing language: filled dark insets carry NO outline (banned), only tone.
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        GlyphSectionLabel(stringResource(R.string.glyph_when_contains_header))

        // Stacked cards connected by short vertical connector lines (screenshot 3).
        GlyphCriterionCard(
            label = stringResource(R.string.glyph_rule_apps_label),
            collapsedContent = {
                if (draft.matchPackages.isEmpty()) {
                    GlyphSentenceText(stringResource(R.string.glyph_sentence_anything))
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        draft.matchPackages.forEach { pkg ->
                            GlyphAppIconChip(packageName = pkg, labelFallback = installed.firstOrNull { it.packageName == pkg }?.label ?: pkg)
                        }
                    }
                }
            },
        ) {
            GlyphAppMultiSelect(
                selectedPackages = draft.matchPackages,
                onSelectionChange = { packages -> updateDraft(draft.copy(matchPackages = packages)) },
            )
        }
        GlyphConnectorLine()
        GlyphCriterionCard(
            label = stringResource(R.string.glyph_rule_contacts_label),
            collapsedContent = {
                Text(
                    text = if (draft.matchContacts.isEmpty()) stringResource(R.string.glyph_sentence_anything)
                    else draft.matchContacts.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
        ) {
            GlyphCriterionChips(
                hint = stringResource(R.string.glyph_rule_contacts_hint),
                criteria = draft.matchContacts,
                maxItems = GlyphNotificationRule.MAX_CONTACTS,
                onCriteriaChange = { contacts -> updateDraft(draft.copy(matchContacts = contacts)) },
            )
        }
        GlyphConnectorLine()
        GlyphCriterionCard(
            label = stringResource(R.string.glyph_rule_keywords_label),
            leadingIcon = Icons.Rounded.Add,
            collapsedContent = {
                Text(
                    text = if (draft.keywords.isEmpty()) stringResource(R.string.glyph_sentence_anything)
                    else draft.keywords.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
        ) {
            GlyphCriterionChips(
                hint = stringResource(R.string.glyph_rule_keywords_hint),
                criteria = draft.keywords,
                maxItems = GlyphNotificationRule.MAX_KEYWORDS,
                onCriteriaChange = { keywords -> updateDraft(draft.copy(keywords = keywords)) },
            )
        }

        GlyphSectionLabel(stringResource(R.string.glyph_displays_header))
        val displayCustoms = rememberGlyphCustoms(settings)
        val previewGrid = rememberCustomGrid(draft.glyphId, displayCustoms)
        GlyphMatrixDisplayIllustration(
            glyphId = draft.glyphId,
            customs = displayCustoms,
            onOpenPicker = {
                GlyphMatrixUiSession.pickerResultGlyphId = null
                GlyphMatrixUiSession.pushReturn(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixRuleEditor)
                onNavigateTo(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixIconPicker)
            },
        )
        // "Test flash": a dummy-notification test for the whole rule — resolves the glyph the
        // same way the coordinator does (built-in or saved custom) and lights it directly.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = { GlyphMatrixCoordinator.flashGlyphPreview(previewGrid ?: IntArray(0)) },
                enabled = previewGrid != null,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.glyph_test_flash))
            }
            Spacer(modifier = Modifier.weight(1f))
        }

        // "Filtered notifications": recent history entries this rule WOULD match (read-only).
        GlyphSectionLabel(stringResource(R.string.glyph_filtered_header))
        GlyphFilteredNotifications(rule = draft)
    }
}

@Composable
private fun GlyphSentenceText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun GlyphSentenceBold(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/** Stacked criterion card (Apps/Contacts/Keywords): tap to expand its editor below. */
@Composable
private fun GlyphCriterionCard(
    label: String,
    collapsedContent: @Composable () -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    expandedContent: @Composable () -> Unit,
) {
    var expanded by remember(label) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GLYPH_CARD_SHAPE)
            .background(MaterialTheme.colorScheme.surface)
            .clickable { expanded = !expanded }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Label row: Keywords carries a leading "+" and NO chevron (screenshot 3); the others
        // get the chevron.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            leadingIcon?.let {
                Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (leadingIcon == null) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // Inner darker field holding the value / editor (screenshot 3).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (!expanded) collapsedContent() else expandedContent()
        }
    }
}

/** Installed-app multi-select: search + chips (selected apps always surface first). */
@Composable
private fun GlyphAppMultiSelect(selectedPackages: List<String>, onSelectionChange: (List<String>) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val installedApps by produceState(initialValue = emptyList<LaunchableApp>(), context) {
        value = withContext(Dispatchers.IO) { AppShortcutProvider.installedApps(context) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.glyph_rule_apps_search_hint)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val selected = selectedPackages.toSet()
            val candidates = remember(installedApps, query, selected) {
                val byQuery = if (query.isBlank()) installedApps else installedApps.filter {
                    it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
                }
                val extra = selectedPackages.map { pkg ->
                    LaunchableApp(pkg, installedApps.firstOrNull { it.packageName == pkg }?.label ?: pkg)
                }
                (extra + byQuery).distinctBy { it.packageName }.take(24)
            }
            candidates.forEach { app ->
                val isSelected = app.packageName in selected
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onSelectionChange(
                            if (isSelected) selectedPackages - app.packageName
                            else (selectedPackages + app.packageName).take(GlyphNotificationRule.MAX_PACKAGES)
                        )
                    },
                    label = { Text(app.label, maxLines = 1) },
                    // Nothing language: tonal chips, NO outline stroke on either state.
                    border = null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }
        }
    }
}

/** Free-text criteria (keywords / contacts): removable chips + add field. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlyphCriterionChips(
    hint: String,
    criteria: List<String>,
    maxItems: Int,
    onCriteriaChange: (List<String>) -> Unit,
) {
    var draft by remember(hint) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (criteria.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                criteria.forEach { criterion ->
                    FilterChip(
                        selected = true,
                        onClick = { onCriteriaChange(criteria - criterion) },
                        label = { Text(criterion, maxLines = 1) },
                        // Nothing language: tonal chips, NO outline stroke.
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(hint) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.weight(1f),
            )
            FilledIconButton(
                onClick = {
                    val trimmed = draft.trim()
                    if (trimmed.isNotBlank() && criteria.size < maxItems && trimmed !in criteria) {
                        onCriteriaChange(criteria + trimmed)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank() && criteria.size < maxItems,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.glyph_criterion_add))
            }
        }
    }
}

/**
 * "Glyph Matrix displays" preview: stylised dark phone-back with the matrix area rendering the
 * chosen glyph in lit pixels (screenshot 3/5). Pure Canvas, fixed testable colors.
 */
@Composable
private fun GlyphMatrixDisplayIllustration(
    glyphId: String,
    customs: List<GlyphCustomGlyph>,
    modifier: Modifier = Modifier,
    onOpenPicker: () -> Unit = {},
) {
    val colors = GlyphMatrixIllustrationColors
    // Resolution mirrors the coordinator: custom:<id> uses the saved grid (missing -> all dark),
    // built-ins render via the pure library. Full brightness for the preview.
    val grid = remember(glyphId, customs) {
        if (GlyphCustomGlyphs.isCustomGlyphId(glyphId)) {
            GlyphCustomGlyphs.resolveLitGrid(glyphId, customs, GlyphCustomGlyph.GRID_SIZE, 255)
                ?: IntArray(GlyphCustomGlyph.GRID_SIZE * GlyphCustomGlyph.GRID_SIZE)
        } else {
            GlyphGlyphLibrary.render(glyphId, GlyphCustomGlyph.GRID_SIZE, 255)
        }
    }
    // The CARD carries the shared near-black card tone and is TAPPABLE (opens the icon picker,
    // same as the sentence chip); inside, the phone-back is drawn in a slight angle/perspective:
    // matte surface, sheen band, camera bump ring, dark ELLIPTICAL matrix bed, and the glyph as
    // small WHITE rounded-square pixels laid out in the ellipse grid (screenshot 3).
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(GLYPH_CARD_SHAPE)
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onOpenPicker() },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.95f),
        ) {
            val w = size.width
            val h = size.height
            val pivot = Offset(w * 0.5f, h * 0.45f)

            withTransform({
                rotate(-10f, pivot = pivot)
                translate(left = -w * 0.12f, top = h * 0.10f)
            }) {
                // Matte phone-back surface, oversized so the rotation bleeds past the card.
                drawRoundRect(
                    color = colors.phoneSurface,
                    topLeft = Offset(w * -0.1f, h * 0.02f),
                    size = Size(w * 1.25f, h * 1.25f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                )
                // Soft sheen sweeping across the upper-left.
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = w * 0.75f,
                    center = Offset(w * -0.05f, h * -0.15f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.035f),
                    radius = w * 0.5f,
                    center = Offset(w * 0.15f, h * 0.1f),
                )
            }

            // Camera bump, upper-right of the angled back.
            drawCircle(color = colors.bumpOuter, radius = w * 0.085f, center = Offset(w * 0.74f, h * 0.17f))
            drawCircle(color = colors.bumpInner, radius = w * 0.05f, center = Offset(w * 0.74f, h * 0.17f))

            // Dark ELLIPTICAL matrix bed, centred-low.
            val bedCx = w * 0.5f
            val bedCy = h * 0.6f
            val bedRx = w * 0.36f
            val bedRy = h * 0.3f
            drawOval(
                color = colors.matrixBg,
                topLeft = Offset(bedCx - bedRx, bedCy - bedRy),
                size = Size(bedRx * 2f, bedRy * 2f),
            )
            drawOval(
                color = colors.bedRing,
                topLeft = Offset(bedCx - bedRx, bedCy - bedRy),
                size = Size(bedRx * 2f, bedRy * 2f),
                style = Stroke(width = 2.dp.toPx()),
            )

            // Glyph pixels: WHITE rounded squares laid out in the ellipse grid. Grid points
            // outside the ellipse are clipped away, which gives the perspective feel.
            val n = 13
            val px = bedRx * 0.13f
            for (gy in 0 until n) {
                val ny = ((gy + 0.5f) / n) * 2f - 1f
                for (gx in 0 until n) {
                    val nx = ((gx + 0.5f) / n) * 2f - 1f
                    if (nx * nx + ny * ny * 0.62f > 1f) continue // outside the ellipse bed
                    if ((grid.getOrNull(gy * n + gx) ?: 0) == 0) continue
                    val cx = bedCx + nx * bedRx * 0.86f
                    val cy = bedCy + ny * bedRy * 0.8f
                    drawRoundRect(
                        color = colors.litDot,
                        topLeft = Offset(cx - px / 2f, cy - px / 2f),
                        size = Size(px, px),
                        cornerRadius = CornerRadius(px * 0.3f, px * 0.3f),
                    )
                }
            }
        }
    }
}

/** Recent history entries the rule WOULD match (read-only, empty state if history unavailable). */
@Composable
private fun GlyphFilteredNotifications(rule: GlyphNotificationRule) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(emptyList<NotificationHistoryEntry>()) }
    LaunchedEffect(Unit) {
        val repo = runCatching { SmartIslandRepositories.historyRepository(context.applicationContext) }.getOrNull()
        repo?.history?.collect { entries = it }
    }

    val matching = remember(entries, rule) {
        entries
            .sortedByDescending { it.postTimeMillis }
            .filter {
                GlyphRuleMatcher.match(listOf(rule), it.packageName, it.title, it.text, emptySet()) != null
            }
            .take(5)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(GLYPH_CARD_SHAPE)
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (matching.isEmpty()) {
            Text(
                text = stringResource(R.string.glyph_filtered_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(8.dp),
            )
        }
        matching.forEach { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlyphAppIconChip(packageName = entry.packageName, labelFallback = entry.appName)
                Column {
                    Text(
                        text = entry.appName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = listOf(entry.title, entry.text).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

// ── Screen 4: choose an icon ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GlyphIconPickerSection(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    onBack: () -> Unit = {},
    onNavigateTo: (com.jero009.essentialisland.ui.FeatureDetailSection) -> Unit = {},
) {
    val glyphIds = remember { GlyphGlyphLibrary.glyphIds }
    val customState = rememberCustomGlyphsState(settings, repository)
    var selected by remember {
        mutableStateOf(
            GlyphGlyphLibrary.safeGlyphId(GlyphMatrixUiSession.draft?.glyphId ?: GlyphGlyphLibrary.DEFAULT_GLYPH_ID)
        )
    }
    var tab by remember {
        mutableStateOf(if (GlyphCustomGlyphs.isCustomGlyphId(selected)) 1 else 0) // 0 = Nothing, 1 = Custom
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Segmented "Nothing | Custom": one full-width pill; the SELECTED side is the lighter
        // rounded inset (screenshot 1). Circular confirm on the right commits the selection.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(4.dp),
            ) {
                listOf(
                    stringResource(R.string.glyph_picker_tab_nothing),
                    stringResource(R.string.glyph_picker_tab_custom),
                ).forEachIndexed { index, label ->
                    val isSelected = tab == index
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                                else Color.Transparent
                            )
                            .clickable { tab = index }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            FilledIconButton(
                onClick = {
                    GlyphMatrixUiSession.draft = GlyphMatrixUiSession.draft?.copy(glyphId = selected)
                    GlyphMatrixUiSession.pickerResultGlyphId = selected
                    val returnTo = GlyphMatrixUiSession.popReturn()
                    if (returnTo != null) onNavigateTo(returnTo) else onBack()
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.glyph_picker_confirm))
            }
        }

        if (tab == 0) {
            // Nothing tab: the built-in library as square DITHERED pixel tiles.
            glyphIds.chunked(4).forEach { rowIds ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowIds.forEach { id ->
                        val isSelected = id == selected
                        GlyphPixelTile(
                            grid = remember(id) { GlyphGlyphLibrary.render(id, GlyphCustomGlyph.GRID_SIZE, 1) },
                            bright = isSelected,
                            onClick = { selected = id },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(4 - rowIds.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        } else {
            // Custom tab: user glyphs as the same square tiles (tap select, long-press delete),
            // then exactly ONE trailing "+" tile — appended to the last row when short, else its
            // own row. The big dark CIRCLE "+" opens the drawing screen.
            val rows = customState.customs.chunked(4).toMutableList()
            if (rows.isEmpty() || rows.last().size >= 4) rows.add(emptyList())
            rows.forEachIndexed { rowIndex, rowGlyphs ->
                val isPlusRow = rowIndex == rows.lastIndex
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowGlyphs.forEach { custom ->
                        val ruleId = custom.ruleGlyphId()
                        val isSelected = selected == ruleId
                        GlyphPixelTile(
                            grid = remember(custom.id) { custom.grid },
                            bright = isSelected,
                            onClick = { selected = ruleId },
                            onLongClick = { customState.delete(custom.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (isPlusRow) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .clickable {
                                    GlyphMatrixUiSession.editingCustomGlyphId = null
                                    GlyphMatrixUiSession.pushReturn(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixIconPicker)
                                    onNavigateTo(com.jero009.essentialisland.ui.FeatureDetailSection.GlyphMatrixGlyphEditor)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.glyph_draw_new),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                    repeat(4 - rowGlyphs.size - if (isPlusRow) 1 else 0) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            if (customState.customs.isEmpty()) {
                Text(
                    text = stringResource(R.string.glyph_picker_custom_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.glyph_picker_custom_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A glyph tile rendered as a tiny DITHERED PIXEL GRID filling the whole square tile (screenshot 1):
 * lit pixels as small rounded squares — bright white when selected, dim grey otherwise; unlit
 * pixels stay transparent on the tile's near-black panel. No borders or labels.
 */
@Composable
private fun GlyphPixelTile(
    grid: IntArray,
    bright: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val pixelColor = if (bright) Color(0xFFFFFFFF) else Color(0xFF6A6A6A)
    val n = GlyphCustomGlyph.GRID_SIZE
    val clickModifier = if (onLongClick != null) {
        modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        modifier.clickable(onClick = onClick)
    }
    Canvas(
        modifier = clickModifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            // The reference tiles sit on a near-black rounded panel, never bare on the page.
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(2.dp),
    ) {
        val cell = size.width / n
        val cellH = size.height / n
        for (y in 0 until n) {
            for (x in 0 until n) {
                if ((grid.getOrNull(y * n + x) ?: 0) > 0) {
                    drawRoundRect(
                        color = pixelColor,
                        topLeft = Offset(x * cell + cell * 0.14f, y * cellH + cellH * 0.14f),
                        size = Size(cell * 0.72f, cellH * 0.72f),
                        cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f),
                    )
                }
            }
        }
    }
}

// ── Draw screen: 13x13 pixel editor (tap toggles, drag paints) ──────────────────────────────

@Composable
internal fun GlyphGlyphDrawSection(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    onBack: () -> Unit = {},
    onNavigateTo: (com.jero009.essentialisland.ui.FeatureDetailSection) -> Unit = {},
) {
    val state = rememberCustomGlyphsState(settings, repository)
    val existing = state.customs.firstOrNull { it.id == GlyphMatrixUiSession.editingCustomGlyphId }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var grid by remember {
        mutableStateOf(existing?.grid?.copyOf() ?: IntArray(GlyphCustomGlyph.GRID_SIZE * GlyphCustomGlyph.GRID_SIZE))
    }
    // Pen value for drags; a tap toggles its cell and adopts the toggled value as the pen.
    var pen by remember { mutableStateOf(1) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val untitled = stringResource(R.string.glyph_custom_untitled)
            // Secondary control: TONAL pill (no outline); the confirm check stays the accent.
            Button(
                onClick = { grid = IntArray(grid.size) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Text(stringResource(R.string.glyph_draw_clear))
            }
            // "Test flash": lights the CURRENT draft on the physical matrix (no notification
            // needed); disabled until at least one pixel is drawn.
            FilledTonalButton(
                onClick = { GlyphMatrixCoordinator.flashGlyphPreview(grid) },
                enabled = !GlyphCustomGlyphs.isEmptyGrid(grid),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Text(stringResource(R.string.glyph_test_flash))
            }
            FilledIconButton(
                onClick = {
                    val id = existing?.id ?: GlyphCustomGlyph.newId()
                    state.upsert(
                        GlyphCustomGlyph(
                            id = id,
                            name = name.ifBlank { untitled },
                            grid = grid.copyOf(),
                            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        )
                    )
                    // Hand the saved glyph straight back to the picker as the selected one,
                    // and assign it to the rule draft in the same step.
                    val ruleGlyphId = GlyphCustomGlyph.ID_PREFIX + id
                    GlyphMatrixUiSession.pickerResultGlyphId = ruleGlyphId
                    GlyphMatrixUiSession.draft = GlyphMatrixUiSession.draft?.copy(glyphId = ruleGlyphId)
                    GlyphMatrixUiSession.editingCustomGlyphId = null
                    val returnTo = GlyphMatrixUiSession.popReturn()
                    if (returnTo != null) onNavigateTo(returnTo) else onBack()
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.glyph_editor_save))
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(GlyphCustomGlyph.MAX_NAME_LENGTH) },
            placeholder = { Text(stringResource(R.string.glyph_draw_name_hint)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = stringResource(R.string.glyph_draw_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        GlyphDrawGrid(grid = grid, onPenChanged = { pen = it }, onPaint = { index, value ->
            grid = grid.copyOf().also { it[index] = value }
        }, pen = pen)
    }
}

@Composable
private fun GlyphDrawGrid(
    grid: IntArray,
    pen: Int,
    onPenChanged: (Int) -> Unit,
    onPaint: (Int, Int) -> Unit,
) {
    val n = GlyphCustomGlyph.GRID_SIZE
    // The canvas fills the app width; the tap/drag math uses the MEASURED width so every cell
    // stays hit-accurate at any screen size.
    var canvasWidthPx by remember { mutableStateOf(0f) }

    fun cellAt(pos: Offset): Int? {
        if (canvasWidthPx <= 0f) return null
        val cellPx = canvasWidthPx / n
        val x = (pos.x / cellPx).toInt()
        val y = (pos.y / cellPx).toInt()
        if (x < 0 || y < 0 || x >= n || y >= n) return null
        return y * n + x
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(GlyphMatrixIllustrationColors.matrixBg)
            .onSizeChanged { canvasWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { pos ->
                        cellAt(pos)?.let { index ->
                            val value = if (grid[index] == 1) 0 else 1
                            onPaint(index, value)
                            onPenChanged(value)
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pos ->
                        cellAt(pos)?.let { index ->
                            val value = if (grid[index] == 1) 0 else 1
                            onPaint(index, value)
                            onPenChanged(value)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        cellAt(change.position)?.let { index -> onPaint(index, pen) }
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cw = size.width / n
            val ch = size.height / n
            // Subtle 13x13 grid so every cell is visible and tappable.
            for (i in 1 until n) {
                drawLine(
                    color = Color.White.copy(alpha = 0.10f),
                    start = Offset(i * cw, 0f),
                    end = Offset(i * cw, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.10f),
                    start = Offset(0f, i * ch),
                    end = Offset(size.width, i * ch),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            // Lit pixels: warm-white rounded squares — the litDot treatment of the preview.
            for (y in 0 until n) {
                for (x in 0 until n) {
                    if (grid.getOrNull(y * n + x) == 1) {
                        drawRoundRect(
                            color = GlyphMatrixIllustrationColors.litDot,
                            topLeft = Offset(x * cw + cw * 0.14f, y * ch + ch * 0.14f),
                            size = Size(cw * 0.72f, ch * 0.72f),
                            cornerRadius = CornerRadius(cw * 0.18f, cw * 0.18f),
                        )
                    }
                }
            }
        }
    }
}
