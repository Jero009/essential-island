/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.model

/**
 * Pure builders for the Glyph rules UI (replica of Nothing's own Glyph rules screens):
 *
 * - [GlyphRuleSummary.build] — the grey per-rule summary line, e.g.
 *   "From Ožbi šušel and 2 more in Snapchat and other 1 apps". No criteria → the
 *   "From All Contacts in any app" fallback (the disabled-Calendar-rule shape).
 *   Takes DISPLAY LABELS; resolving package names to labels is the UI's job.
 *
 * - [GlyphRuleChips.contactInitials] — the single-letter circular chips in the rule preview
 *   row ("O", "O", "C" / "N" / "U", "K").
 */
object GlyphRuleSummary {

    const val ALL_CONTACTS: String = "All Contacts"
    const val ANY_APP: String = "any app"

    /**
     * @param contacts display names as stored on the rule (may be empty = wildcard)
     * @param appLabels resolved display labels of the rule's packages (may be empty = wildcard)
     */
    fun build(contacts: List<String>, appLabels: List<String>): String {
        val contactsPart = when {
            contacts.isEmpty() -> ALL_CONTACTS
            contacts.size == 1 -> contacts.first()
            else -> "${contacts.first()} and ${contacts.size - 1} more"
        }
        val appsPart = when {
            appLabels.isEmpty() -> ANY_APP
            appLabels.size == 1 -> appLabels.first()
            else -> "${appLabels.first()} and other ${appLabels.size - 1} apps"
        }
        return "From $contactsPart in $appsPart"
    }
}

object GlyphRuleChips {

    /**
     * The uppercase first-letter initials for the contact chips; blank/blank-first-letter names
     * render a neutral "?" chip instead of an empty circle. Length-preserving (one chip per name).
     */
    fun initials(names: List<String>): List<String> = names.map { name ->
        name.trim().firstOrNull { it.isLetter() }?.uppercaseChar()?.toString() ?: "?"
    }
}
