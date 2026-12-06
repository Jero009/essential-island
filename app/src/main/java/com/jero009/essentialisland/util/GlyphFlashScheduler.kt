/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

import com.jero009.essentialisland.data.GlyphNotificationRule
import com.jero009.essentialisland.model.GlyphGlyphLibrary

/**
 * Pure decision for the Glyph Matrix notification rules engine: which flash (if any) is on the
 * matrix right now. Exactly the plan's semantics —
 * - LATEST MATCH WINS: a match during an active flash replaces it, restarting its blink window.
 * - NO QUEUE: a burst of matches never lines up flashes; only the newest is rendered.
 * - A flash lives for the configured duration, then the matrix is idle (the coordinator handles
 *   the blink ticking, the lazy SDK connect and the closeAppMatrix idle policy — never this).
 */
class GlyphFlashScheduler(private val nowMs: () -> Long = { 0L }) {

    /** Identity token so the render loop can detect it was replaced by a newer match. */
    data class Flash(
        val ruleId: String,
        val glyphId: String,
        val startMs: Long,
        val endMs: Long,
        val sequence: Long,
    )

    private var current: Flash? = null
    private var sequence: Long = 0L

    /** Per-rule last flash START (ms), for the user-configured per-rule cooldown. */
    private val lastFlashStartMsByRule = HashMap<String, Long>()

    /**
     * Records a match as the active flash; returns null when the duration is degenerate OR the
     * rule is inside its cooldown window (its previous flash started less than
     * [GlyphNotificationRule.cooldownSeconds] ago — the match is dropped without disturbing an
     * already-running flash from another rule).
     */
    fun onMatch(rule: GlyphNotificationRule, flashSeconds: Float): Flash? {
        val durationMs = (flashSeconds * 1000f).toLong()
        if (durationMs <= 0L) return null
        val cooldownMs = rule.cooldownSeconds.coerceIn(0, 3600) * 1000L
        val start = nowMs()
        if (cooldownMs > 0L) {
            val lastStart = lastFlashStartMsByRule[rule.id]
            if (lastStart != null && start - lastStart < cooldownMs) return null
        }
        sequence += 1L
        lastFlashStartMsByRule[rule.id] = start
        return Flash(
            ruleId = rule.id,
            glyphId = GlyphGlyphLibrary.safeGlyphId(rule.glyphId),
            startMs = start,
            endMs = start + durationMs,
            sequence = sequence,
        ).also { current = it }
    }

    /** The flash to render at [atMs]; null when the active flash has run out its window. */
    fun active(atMs: Long = nowMs()): Flash? = current?.takeIf { atMs < it.endMs }

    /** The newest recorded flash even after expiry — the render loop's identity check. */
    fun currentFlash(): Flash? = current

    /** Drops the active flash (master switch off, coordinator teardown). */
    fun clear() {
        current = null
        lastFlashStartMsByRule.clear()
    }
}
