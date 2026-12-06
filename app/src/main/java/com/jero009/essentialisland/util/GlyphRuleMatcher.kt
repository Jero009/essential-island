/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

import com.jero009.essentialisland.data.GlyphNotificationRule

/**
 * Pure decision: which Glyph Matrix notification rule (if any) matches an arriving
 * notification. Called from the listener's classification path (Phase 2); the island
 * notification pipeline itself is never altered by a match.
 *
 * Matching semantics:
 * - A dimension with an EMPTY criteria list is a wildcard for that dimension, but ONLY when at
 *   least one other dimension is specified — a fully-empty rule matches nothing (foot-gun guard:
 *   an accidental blank rule must not flash the matrix on every notification).
 * - Package criteria match the notification's package exactly; contact and keyword criteria are
 *   case-insensitive substrings of the sender title / message text.
 * - Among enabled matching rules the highest [GlyphNotificationRule.priority] wins; ties keep
 *   the first-in-list (user) order.
 */
object GlyphRuleMatcher {

    fun match(
        rules: List<GlyphNotificationRule>,
        packageName: String,
        title: String,
        text: String,
        contactsOnDevice: Set<String>,
    ): GlyphNotificationRule? {
        val normalizedTitle = title.lowercase()
        val normalizedText = text.lowercase()
        val matchedContacts = contactsOnDevice.map { it.lowercase() }.toSet()

        var best: GlyphNotificationRule? = null
        for (rule in rules) {
            if (!rule.enabled) continue
            if (!matchesRule(rule, packageName, normalizedTitle, normalizedText, matchedContacts)) continue
            if (best == null || rule.priority > best.priority) best = rule
        }
        return best
    }

    private fun matchesRule(
        rule: GlyphNotificationRule,
        packageName: String,
        normalizedTitle: String,
        normalizedText: String,
        matchedContacts: Set<String>,
    ): Boolean {
        val hasPackages = rule.matchPackages.isNotEmpty()
        val hasContacts = rule.matchContacts.isNotEmpty()
        val hasKeywords = rule.keywords.isNotEmpty()
        if (!hasPackages && !hasContacts && !hasKeywords) return false

        val packageOk = !hasPackages || rule.matchPackages.any { it == packageName }
        val contactOk = !hasContacts || rule.matchContacts.any { criterion ->
            matchedContacts.any { contact -> contact.contains(criterion.lowercase()) } ||
                normalizedTitle.contains(criterion.lowercase())
        }
        val keywordOk = !hasKeywords || rule.keywords.any { keyword ->
            normalizedTitle.contains(keyword.lowercase()) || normalizedText.contains(keyword.lowercase())
        }
        return packageOk && contactOk && keywordOk
    }
}
