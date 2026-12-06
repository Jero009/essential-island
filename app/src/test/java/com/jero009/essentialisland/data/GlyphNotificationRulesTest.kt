/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.data

import com.jero009.essentialisland.model.GlyphGlyphLibrary
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphNotificationRulesTest {

    private fun rule(
        id: String = "r1",
        enabled: Boolean = true,
        name: String = "WhatsApp",
        packages: List<String> = listOf("com.whatsapp"),
        contacts: List<String> = emptyList(),
        keywords: List<String> = emptyList(),
        glyphId: String = "bell",
        priority: Int = 50,
        cooldown: Int = 5,
    ) = GlyphNotificationRule(
        id = id, enabled = enabled, name = name, matchPackages = packages,
        matchContacts = contacts, keywords = keywords, glyphId = glyphId,
        priority = priority, cooldownSeconds = cooldown,
    )

    @Test
    fun roundTripPreservesEveryField() {
        val original = listOf(rule())
        val json = GlyphNotificationRulesCodec.rulesToJsonString(original)
        val parsed = GlyphNotificationRulesCodec.parseRules(json)
        assertEquals(1, parsed.size)
        assertEquals(original[0], parsed[0])
    }

    @Test
    fun corruptJsonYieldsEmptyListNeverThrows() {
        assertTrue(GlyphNotificationRulesCodec.parseRules(null).isEmpty())
        assertTrue(GlyphNotificationRulesCodec.parseRules("").isEmpty())
        assertTrue(GlyphNotificationRulesCodec.parseRules("   ").isEmpty())
        assertTrue(GlyphNotificationRulesCodec.parseRules("not json at all {").isEmpty())
        assertTrue(GlyphNotificationRulesCodec.parseRules("{\"id\": 1}").isEmpty()) // object, not array
        assertTrue(GlyphNotificationRulesCodec.parseRules("[1, 2, 3]").isEmpty()) // no rule objects
    }

    @Test
    fun aSingleBrokenRuleIsSkippedAndTheRestParse() {
        val json = """[
            {"id": "", "name": "broken-no-id"},
            {"id": "ok", "name": "works"},
            "just a string"
        ]"""
        val parsed = GlyphNotificationRulesCodec.parseRules(json)
        assertEquals(1, parsed.size)
        assertEquals("ok", parsed[0].id)
        assertEquals("works", parsed[0].name)
    }

    @Test
    fun clampingCoercesPriorityCooldownAndCriteria() {
        val json = """[{
            "id": "clampy",
            "name": "${"x".repeat(500)}",
            "priority": 999,
            "cooldownSeconds": -5,
            "matchPackages": ["   ", "${"p".repeat(500)}"],
            "keywords": ["kw1", "", "${"k".repeat(500)}"]
        }]"""
        val parsed = GlyphNotificationRulesCodec.parseRules(json)
        assertEquals(1, parsed.size)
        val r = parsed[0]
        assertEquals(100, r.priority)
        assertEquals(0, r.cooldownSeconds)
        assertEquals(GlyphNotificationRule.MAX_NAME_LENGTH, r.name.length)
        assertEquals(1, r.matchPackages.size) // blank dropped, long one capped
        assertEquals(GlyphNotificationRule.MAX_CRITERION_LENGTH, r.matchPackages[0].length)
        assertEquals(2, r.keywords.size)
        assertEquals(GlyphNotificationRule.MAX_CRITERION_LENGTH, r.keywords[1].length)
    }

    @Test
    fun unknownGlyphIdFallsBackToThePulseGlyphOnParseAndWrite() {
        val parsed = GlyphNotificationRulesCodec.parseRules("""[{"id":"a","glyphId":"dragon"}]""")
        assertEquals(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, parsed[0].glyphId)
        val roundTripped = GlyphNotificationRulesCodec.parseRules(
            GlyphNotificationRulesCodec.rulesToJsonString(listOf(rule(glyphId = "nope"))),
        )
        assertEquals(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, roundTripped[0].glyphId)
    }

    @Test
    fun missingFieldsGetSaneDefaults() {
        val parsed = GlyphNotificationRulesCodec.parseRules("""[{"id":"minimal"}]""")
        assertEquals(1, parsed.size)
        assertTrue(parsed[0].enabled)
        assertEquals(GlyphNotificationRule.DEFAULT_PRIORITY, parsed[0].priority)
        assertEquals(GlyphNotificationRule.DEFAULT_COOLDOWN_SECONDS, parsed[0].cooldownSeconds)
        assertEquals(GlyphGlyphLibrary.DEFAULT_GLYPH_ID, parsed[0].glyphId)
    }

    @Test
    fun ruleCountIsCappedAtMaxRules() {
        val many = (1 until GlyphNotificationRule.MAX_RULES + 10).map { rule(id = "r$it") }
        val json = GlyphNotificationRulesCodec.rulesToJsonString(many)
        val arr = JSONArray(json)
        assertEquals(GlyphNotificationRule.MAX_RULES, arr.length())
        assertEquals(GlyphNotificationRule.MAX_RULES, GlyphNotificationRulesCodec.parseRules(json).size)
    }

    @Test
    fun disabledRuleSurvivesTheRoundTrip() {
        val parsed = GlyphNotificationRulesCodec.parseRules(
            GlyphNotificationRulesCodec.rulesToJsonString(listOf(rule(enabled = false))),
        )
        assertFalse(parsed[0].enabled)
    }

    @Test
    fun newIdsAreUniqueWithinAProcess() {
        val a = GlyphNotificationRule.newId(nowMs = 1000L)
        val b = GlyphNotificationRule.newId(nowMs = 1000L)
        assertTrue(a != b)
        assertTrue(a.isNotBlank())
    }

    @Test
    fun aCustomGlyphIdRoundTripsThroughTheRulesJson() {
        val rule = GlyphNotificationRule(id = "r1", glyphId = "custom:abc123")
        val json = GlyphNotificationRulesCodec.rulesToJsonString(listOf(rule))
        val parsed = GlyphNotificationRulesCodec.parseRules(json)
        assertEquals(1, parsed.size)
        assertEquals("custom:abc123", parsed[0].glyphId)
    }
}
