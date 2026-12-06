/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.data

import com.jero009.essentialisland.model.GlyphGlyphLibrary
import org.json.JSONArray
import org.json.JSONObject

/**
 * One "Essential Notifications" Glyph Matrix rule: when an arriving notification matches the
 * criteria (per-app package, contact, keyword — see [GlyphRuleMatcher]), the rule's chosen
 * pixel glyph flashes on the matrix. Pure model + JSON codec following the SmartIslandSettings
 * blob pattern (org.json only, `opt*` accessors with clamps and defaults, corrupt input never
 * throws — it degrades to an empty list). The serialized form lives as one JSON string field
 * (`glyphNotificationRulesJson`) inside [SmartIslandSettings].
 */
data class GlyphNotificationRule(
    val id: String,
    val enabled: Boolean = true,
    val name: String = "",
    val matchPackages: List<String> = emptyList(),
    val matchContacts: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val glyphId: String = GlyphGlyphLibrary.DEFAULT_GLYPH_ID,
    val priority: Int = DEFAULT_PRIORITY,
    val cooldownSeconds: Int = DEFAULT_COOLDOWN_SECONDS,
) {
    companion object {
        const val DEFAULT_PRIORITY: Int = 50
        const val DEFAULT_COOLDOWN_SECONDS: Int = 5

        const val MAX_RULES: Int = 50
        const val MAX_PACKAGES: Int = 30
        const val MAX_CONTACTS: Int = 30
        const val MAX_KEYWORDS: Int = 20
        const val MAX_NAME_LENGTH: Int = 60
        const val MAX_CRITERION_LENGTH: Int = 255

        /** Stable per-rule id: timestamp+counter is unique within a process lifetime. */
        fun newId(nowMs: Long = System.currentTimeMillis()): String = "g$nowMs-${nextIdCounter++}"

        private var nextIdCounter: Int = 0
    }
}

object GlyphNotificationRulesCodec {

    private const val KEY_ID = "id"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_NAME = "name"
    private const val KEY_PACKAGES = "matchPackages"
    private const val KEY_CONTACTS = "matchContacts"
    private const val KEY_KEYWORDS = "keywords"
    private const val KEY_GLYPH = "glyphId"
    private const val KEY_PRIORITY = "priority"
    private const val KEY_COOLDOWN = "cooldownSeconds"

    /** Sanitized list-string criterion: trimmed, length-capped, non-blank. */
    private fun safeCriterion(raw: String): String? =
        raw.trim().take(GlyphNotificationRule.MAX_CRITERION_LENGTH).ifBlank { null }

    private fun safeCriterionList(arr: JSONArray?, maxItems: Int): List<String> {
        if (arr == null) return emptyList()
        val result = ArrayList<String>(minOf(arr.length(), maxItems))
        for (i in 0 until arr.length()) {
            if (result.size >= maxItems) break
            safeCriterion(arr.optString(i, ""))?.let { result.add(it) }
        }
        return result
    }

    fun ruleToJson(rule: GlyphNotificationRule): JSONObject {
        val obj = JSONObject()
        obj.put(KEY_ID, rule.id.take(GlyphNotificationRule.MAX_CRITERION_LENGTH))
        obj.put(KEY_ENABLED, rule.enabled)
        obj.put(KEY_NAME, rule.name.take(GlyphNotificationRule.MAX_NAME_LENGTH))
        obj.put(KEY_PACKAGES, JSONArray(rule.matchPackages.take(GlyphNotificationRule.MAX_PACKAGES)))
        obj.put(KEY_CONTACTS, JSONArray(rule.matchContacts.take(GlyphNotificationRule.MAX_CONTACTS)))
        obj.put(KEY_KEYWORDS, JSONArray(rule.keywords.take(GlyphNotificationRule.MAX_KEYWORDS)))
        // Unknown glyph ids are repaired at parse time, but also guard the write side.
        obj.put(KEY_GLYPH, GlyphGlyphLibrary.safeGlyphId(rule.glyphId))
        obj.put(KEY_PRIORITY, rule.priority.coerceIn(0, 100))
        obj.put(KEY_COOLDOWN, rule.cooldownSeconds.coerceIn(0, 3600))
        return obj
    }

    fun ruleFromJson(obj: JSONObject, fallbackId: String): GlyphNotificationRule? {
        // A rule without any usable id is dropped, not defaulted — ids must stay stable.
        val id = obj.optString(KEY_ID, fallbackId).ifBlank { return null }
        return GlyphNotificationRule(
            id = id,
            enabled = obj.optBoolean(KEY_ENABLED, true),
            name = obj.optString(KEY_NAME, "").take(GlyphNotificationRule.MAX_NAME_LENGTH),
            matchPackages = safeCriterionList(obj.optJSONArray(KEY_PACKAGES), GlyphNotificationRule.MAX_PACKAGES),
            matchContacts = safeCriterionList(obj.optJSONArray(KEY_CONTACTS), GlyphNotificationRule.MAX_CONTACTS),
            keywords = safeCriterionList(obj.optJSONArray(KEY_KEYWORDS), GlyphNotificationRule.MAX_KEYWORDS),
            glyphId = GlyphGlyphLibrary.safeGlyphId(obj.optString(KEY_GLYPH, GlyphGlyphLibrary.DEFAULT_GLYPH_ID)),
            priority = obj.optInt(KEY_PRIORITY, GlyphNotificationRule.DEFAULT_PRIORITY).coerceIn(0, 100),
            cooldownSeconds = obj.optInt(KEY_COOLDOWN, GlyphNotificationRule.DEFAULT_COOLDOWN_SECONDS)
                .coerceIn(0, 3600),
        )
    }

    /** Serializes [rules]; caps the list at [GlyphNotificationRule.MAX_RULES]. */
    fun rulesToJsonString(rules: List<GlyphNotificationRule>): String {
        val arr = JSONArray()
        rules.take(GlyphNotificationRule.MAX_RULES).forEach { arr.put(ruleToJson(it)) }
        return arr.toString()
    }

    /**
     * Parses the stored JSON string. ANY problem — null/blank input, corrupt JSON, wrong shape,
     * a single broken rule — degrades gracefully: whole-array failure yields an empty list,
     * per-rule failure skips that rule, and every field is clamped/defaults-safed. Never throws.
     */
    fun parseRules(json: String?): List<GlyphNotificationRule> {
        if (json.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val result = ArrayList<GlyphNotificationRule>(minOf(arr.length(), GlyphNotificationRule.MAX_RULES))
        for (i in 0 until arr.length()) {
            if (result.size >= GlyphNotificationRule.MAX_RULES) break
            val obj = arr.optJSONObject(i) ?: continue
            runCatching { ruleFromJson(obj, fallbackId = "recovered-$i") }.getOrNull()?.let { result.add(it) }
        }
        return result
    }
}
