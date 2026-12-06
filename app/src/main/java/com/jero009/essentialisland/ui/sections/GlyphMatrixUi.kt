/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.jero009.essentialisland.data.GlyphCustomGlyph
import com.jero009.essentialisland.data.GlyphCustomGlyphs
import com.jero009.essentialisland.data.GlyphNotificationRule
import com.jero009.essentialisland.data.GlyphNotificationRulesCodec
import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.data.SmartIslandSettingsRepository
import com.jero009.essentialisland.model.GlyphGlyphLibrary
import com.jero009.essentialisland.ui.components.GlyphMatrixPreview
import com.jero009.essentialisland.ui.components.GlyphMatrixPreviewColors
import kotlinx.coroutines.launch

/**
 * Cross-screen session for the Glyph rules UI replica: the rule being edited and its DRAFT live
 * here so they survive navigating rule editor → glyph picker → back (Compose `remember` would
 * reset when the editor leaves composition). Cleared on save / discard / delete.
 *
 * The detail host is single-slot (onNavigateTo REPLACES the screen; onBack resets to the tab
 * root), so the glyph flow keeps its own return stack: each glyph screen pushes its origin and
 * its confirm/back pops exactly one destination instead of falling to the tab root.
 */
internal object GlyphMatrixUiSession {
    var editingRuleId: String? by mutableStateOf(null)
    var draft: GlyphNotificationRule? by mutableStateOf(null)
    /** Set by the picker's confirm check; the editor applies it when it re-enters composition. */
    var pickerResultGlyphId: String? by mutableStateOf(null)
    /** Raw custom-glyph id being drawn/edited in the draw screen (null = new glyph). */
    var editingCustomGlyphId: String? by mutableStateOf(null)
    /** Return stack for the glyph flow (rule list → editor → picker → draw). */
    var returnStack: List<com.jero009.essentialisland.ui.FeatureDetailSection> by mutableStateOf(emptyList())

    fun pushReturn(section: com.jero009.essentialisland.ui.FeatureDetailSection) {
        returnStack = returnStack + section
    }

    /** Pops the origin to return to; null when the flow had no origin (fall back to onBack). */
    fun popReturn(): com.jero009.essentialisland.ui.FeatureDetailSection? {
        val top = returnStack.lastOrNull()
        if (top != null) returnStack = returnStack.dropLast(1)
        return top
    }

    fun clear() {
        editingRuleId = null
        draft = null
        returnStack = emptyList()
    }
}

/** Shared rules-list state: parsed once per settings change, persisted through the repository. */
class GlyphRulesState(
    val rules: List<GlyphNotificationRule>,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val repository: SmartIslandSettingsRepository,
) {
    val update: (List<GlyphNotificationRule>) -> Unit = { updated ->
        scope.launch {
            repository.setGlyphNotificationRulesJson(GlyphNotificationRulesCodec.rulesToJsonString(updated))
        }
    }

    fun upsert(rule: GlyphNotificationRule) {
        update(if (rules.any { it.id == rule.id }) rules.map { if (it.id == rule.id) rule else it } else rules + rule)
    }

    fun delete(ruleId: String) {
        update(rules.filterNot { it.id == ruleId })
    }
}

@Composable
fun rememberGlyphRulesState(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
): GlyphRulesState {
    val scope = rememberCoroutineScope()
    val rules = com.jero009.essentialisland.ui.sections.rememberGlyphRules(settings)
    return GlyphRulesState(rules, scope, repository)
}

@Composable
private fun rememberGlyphRules(settings: SmartIslandSettings): List<GlyphNotificationRule> {
    var rules by androidx.compose.runtime.remember(settings.glyphNotificationRulesJson) {
        mutableStateOf(GlyphNotificationRulesCodec.parseRules(settings.glyphNotificationRulesJson))
    }
    return rules
}

/** Shared user-drawn-glyph state: parsed per settings change, persisted via the repository. */
class GlyphCustomGlyphsState(
    val customs: List<GlyphCustomGlyph>,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val repository: SmartIslandSettingsRepository,
) {
    fun upsert(glyph: GlyphCustomGlyph) {
        val updated = if (customs.any { it.id == glyph.id }) {
            customs.map { if (it.id == glyph.id) glyph else it }
        } else {
            customs + glyph
        }
        scope.launch { repository.setCustomGlyphsJson(GlyphCustomGlyphs.listToJsonString(updated)) }
    }

    fun delete(rawId: String) {
        scope.launch {
            repository.setCustomGlyphsJson(GlyphCustomGlyphs.listToJsonString(customs.filterNot { it.id == rawId }))
        }
    }
}

@Composable
fun rememberCustomGlyphsState(
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
): GlyphCustomGlyphsState {
    val scope = rememberCoroutineScope()
    val customs = rememberGlyphCustoms(settings)
    return GlyphCustomGlyphsState(customs, scope, repository)
}

@Composable
internal fun rememberGlyphCustoms(settings: SmartIslandSettings): List<GlyphCustomGlyph> {
    var customs by androidx.compose.runtime.remember(settings.customGlyphsJson) {
        mutableStateOf(GlyphCustomGlyphs.parse(settings.customGlyphsJson))
    }
    return customs
}

/** The stored 13x13 0/1 grid for a rule glyph id when it references a custom glyph, else null. */
@Composable
fun rememberCustomGrid(glyphId: String, customs: List<GlyphCustomGlyph>): IntArray? {
    return androidx.compose.runtime.remember(glyphId, customs) {
        GlyphCustomGlyphs.resolveLitGrid(glyphId, customs, GlyphCustomGlyph.GRID_SIZE, 255)
    }
}

/** Fixed colors of the "Glyph Matrix displays" phone-back illustration, testable like the preview. */
object GlyphMatrixIllustrationColors {
    val phoneBack = Color(0xFF2E2C2A)
    val matrixBg = Color(0xFF121110)
    val litDot = Color(0xFFF5F1E6)
    val cameraDot = Color(0xFF4A4846)
    /** Angled phone-back surface, camera bump ring/inner, used by the editor preview. */
    val phoneSurface = Color(0xFF262421)
    val bumpOuter = Color(0xFF33312E)
    val bumpInner = Color(0xFF232120)
    val bedRing = Color(0xFF191817)
}

/** The section header labels ("Tools", "Triggers", …) — grey, small, bold. */
@Composable
fun GlyphSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 4.dp),
    )
}

/** The short vertical connector line between the stacked Apps/Contacts/Keywords cards. */
@Composable
fun GlyphConnectorLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 2.dp, height = 24.dp)
                .clip(RoundedCornerShape(1.dp))
                // Look-adaptive ink at the reference's visible-but-quiet grey; look-fixed
                // outlineVariant is near-invisible on the dark look. 35% clears the readability
                // floor on BOTH looks.
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)),
        )
    }
}

/** Circular glyph preview (the matrix grid clipped to a circle, as in the rule cards). */
@Composable
fun GlyphGlyphCircle(
    glyphId: String,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    customGrid: IntArray? = null,
) {
    val isCustom = GlyphCustomGlyphs.isCustomGlyphId(glyphId)
    // Built-in grid remembered per id; a custom id renders the saved grid; a deleted custom
    // glyph renders an EMPTY circle (silent policy, visible to the user).
    val builtInGrid = if (!isCustom) {
        androidx.compose.runtime.remember(glyphId) {
            GlyphGlyphLibrary.render(glyphId, matrixSize = 13)
        }
    } else {
        null
    }
    val grid = customGrid ?: builtInGrid ?: IntArray(GlyphCustomGlyph.GRID_SIZE * GlyphCustomGlyph.GRID_SIZE)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(GlyphMatrixPreviewColors.panel),
        contentAlignment = Alignment.Center,
    ) {
        // fillMaxSize (NOT fillMaxWidth): the preview's Canvas uses matchParentSize and needs a
        // DEFINITE size — fillMaxWidth alone leaves height unconstrained and collapses to 0dp,
        // painting nothing (the "empty chip" bug).
        GlyphMatrixPreview(
            grid = grid,
            matrixSize = 13,
            modifier = Modifier
                .fillMaxSize()
                .padding(size / 10),
        )
    }
}

/** A contact-initial circular chip (letter on a WHITE circle, per screenshot 2). */
@Composable
fun GlyphLetterChip(letter: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(GlyphMatrixPreviewColors.chipBg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = GlyphMatrixPreviewColors.chipLetter,
        )
    }
}

/** A generic coming-later feature card for the Tools/Triggers columns (honest disabled controls). */
@Composable
fun GlyphComingLaterCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    toggleChecked: Boolean? = null,
) {
    // Disabled (unimplemented) content sits at the standing ~0.4 dim, never full ink.
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp)
            .alpha(0.4f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // weight(1f): the title must wrap within the remaining width, never run under the
            // switch (real bug: "Always-on Glyph To…" was clipped by the toggle).
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (toggleChecked != null) {
                com.jero009.essentialisland.ui.glass.Switch(
                    checked = toggleChecked,
                    onCheckedChange = null,
                    enabled = false,
                )
            }
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Coming later",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
