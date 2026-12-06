/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

import com.jero009.essentialisland.data.GlyphNotificationRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GlyphRuleMatcherTest {

    private fun rule(
        id: String = "r",
        enabled: Boolean = true,
        priority: Int = 50,
        packages: List<String> = emptyList(),
        contacts: List<String> = emptyList(),
        keywords: List<String> = emptyList(),
    ) = GlyphNotificationRule(
        id = id, enabled = enabled, priority = priority,
        matchPackages = packages, matchContacts = contacts, keywords = keywords,
    )

    private fun match(rules: List<GlyphNotificationRule>, pkg: String = "com.app", title: String = "", text: String = "", contacts: Set<String> = emptySet()) =
        GlyphRuleMatcher.match(rules, pkg, title, text, contacts)

    @Test
    fun fullyEmptyRuleMatchesNothing() {
        // The foot-gun guard: a blank rule must never flash the matrix on every notification.
        assertNull(match(listOf(rule()), pkg = "com.whatsapp", title = "anything"))
    }

    @Test
    fun emptyDimensionIsAWildcardWhenOthersAreSpecified() {
        val r = rule(keywords = listOf("invoice"))
        assertEquals(r, match(listOf(r), pkg = "com.anything", text = "Your invoice is ready"))
        // Same rule does not fire without the keyword.
        assertNull(match(listOf(r), pkg = "com.anything", text = "Hello"))
    }

    @Test
    fun packageCriterionMatchesExactly() {
        val r = rule(packages = listOf("com.whatsapp"))
        assertEquals(r, match(listOf(r), pkg = "com.whatsapp"))
        assertNull(match(listOf(r), pkg = "com.whatsapp.pro"))
        assertNull(match(listOf(r), pkg = "com.telegram"))
    }

    @Test
    fun keywordMatchesTitleOrTextCaseInsensitively() {
        val r = rule(keywords = listOf("BREAKING"))
        assertEquals(r, match(listOf(r), title = "Breaking news"))
        assertEquals(r, match(listOf(r), text = "some BREAKING update"))
        assertNull(match(listOf(r), title = "calm news", text = "nothing here"))
    }

    @Test
    fun contactCriterionMatchesDeviceContactsAndSenderTitle() {
        val viaContacts = rule(contacts = listOf("mama"))
        assertEquals(viaContacts, match(listOf(viaContacts), contacts = setOf("Mama Bear")))
        val viaTitle = rule(contacts = listOf("mama"))
        assertEquals(viaTitle, match(listOf(viaTitle), title = "Mama"))
        assertNull(match(listOf(rule(contacts = listOf("papa"))), contacts = setOf("Mama Bear")))
    }

    @Test
    fun dimensionsCombineWithAnd() {
        val r = rule(packages = listOf("com.work"), keywords = listOf("oncall"))
        assertEquals(r, match(listOf(r), pkg = "com.work", text = "oncall alert"))
        assertNull("right app, wrong keyword", match(listOf(r), pkg = "com.work", text = "hello"))
        assertNull("right keyword, wrong app", match(listOf(r), pkg = "com.home", text = "oncall alert"))
    }

    @Test
    fun disabledRulesNeverMatch() {
        assertNull(match(listOf(rule(enabled = false, packages = listOf("com.whatsapp"))), pkg = "com.whatsapp"))
    }

    @Test
    fun highestPriorityWinsAndTiesKeepFirstInList() {
        val first = rule(id = "first", priority = 50, packages = listOf("com.a"))
        val second = rule(id = "second", priority = 50, packages = listOf("com.a"))
        assertEquals("first", match(listOf(first, second), pkg = "com.a")!!.id)
        // A tie is the only case where list order decides: the earliest rule in the list wins.
        assertEquals("second", match(listOf(second, first), pkg = "com.a")!!.id)
        val high = rule(id = "high", priority = 90, packages = listOf("com.a"))
        val low = rule(id = "low", priority = 10, packages = listOf("com.a"))
        assertEquals("high", match(listOf(low, high), pkg = "com.a")!!.id)
        assertEquals("high", match(listOf(high, low), pkg = "com.a")!!.id)
    }

    @Test
    fun lowerPriorityPackageRuleBeatsHigherPriorityKeywordRuleOnlyByItsOwnPriority() {
        val keywordHigh = rule(id = "kw", priority = 80, keywords = listOf("urgent"))
        val packageLow = rule(id = "pkg", priority = 20, packages = listOf("com.a"))
        assertEquals("kw", match(listOf(packageLow, keywordHigh), pkg = "com.a", text = "urgent")!!.id)
        assertEquals("pkg", match(listOf(packageLow, keywordHigh), pkg = "com.a", text = "quiet")!!.id)
    }

    @Test
    fun emptyRulesMatchNothing() {
        assertNull(match(emptyList(), pkg = "com.whatsapp", title = "hi"))
    }
}
