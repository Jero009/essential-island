/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.service

import android.content.Context
import android.os.Build
import com.jero009.essentialisland.data.GlyphCustomGlyph
import com.jero009.essentialisland.data.GlyphCustomGlyphs
import com.jero009.essentialisland.data.GlyphNotificationRule
import com.jero009.essentialisland.data.GlyphNotificationRulesCodec
import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.data.SmartIslandSettingsRepository
import com.jero009.essentialisland.model.GlyphGlyphLibrary
import com.jero009.essentialisland.util.GlyphCapability
import com.jero009.essentialisland.util.GlyphCapabilityResolver
import com.jero009.essentialisland.util.GlyphFlashScheduler
import com.jero009.essentialisland.util.GlyphRuleMatcher
import com.jero009.essentialisland.util.runCatchingLogged
import com.jero009.essentialisland.util.runSuspendCatchingLogged
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Drives the Glyph Matrix for the Essential Notifications rules engine (Phase 2). The ONLY
 * consumer of match events is the notification listener's read-only hook
 * ([onNotificationMatch]); the island pill/cards never depend on this object.
 *
 * Responsibilities (everything decision-shaped lives in the pure classes):
 * - rules cache: the stored rules JSON is re-parsed only when the string changes;
 * - match arbitration: [GlyphFlashScheduler] — latest match wins, no queue;
 * - rendering: a blink ticker at ~2 Hz for the configured flash window (the ONLY animation —
 *   battery rule), then one blank frame and, after the idle window with no new flash,
 *   [GlyphMatrixController.release] → `closeAppMatrix` (matrix fully dark between flashes);
 * - lazy SDK connect: the controller/output exist only after the first match on a supported
 *   device; unsupported devices never construct any SDK object.
 */
object GlyphMatrixCoordinator {

    /** Brightness floor (raw): a flash is never invisible even at brightness 0. */
    private const val MIN_RAW_BRIGHTNESS: Int = 40
    /** The fixed idle window after a flash before the SDK connection is released. */
    private const val GLYPH_IDLE_CLOSE_MS = 10_000L
    private const val MAX_RAW_BRIGHTNESS: Int = 255

    /** The flash blinks as lit/dark/lit/dark — 2 flashes over the window, ~2 Hz at 1.5 s. */
    private const val BLINK_SEGMENTS: Int = 4
    private const val MIN_SEGMENT_MS: Long = 60L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val renderMutex = Mutex()

    @Volatile private var appContext: Context? = null
    private var repository: SmartIslandSettingsRepository? = null
    private var settingsJob: Job? = null

    @Volatile private var settings: SmartIslandSettings = SmartIslandSettings.Default

    private val scheduler = GlyphFlashScheduler(nowMs = { System.currentTimeMillis() })
    @Volatile private var controller: GlyphMatrixController? = null
    @Volatile private var capability: GlyphCapability = GlyphCapability.UNSUPPORTED

    // Rules cache keyed by the stored JSON string (identity compare — settings instances reuse it).
    @Volatile private var rulesJsonSeen: String? = null
    @Volatile private var rules: List<GlyphNotificationRule> = emptyList()

    fun attach(context: Context, existingRepository: SmartIslandSettingsRepository? = null) {
        if (repository != null) return
        val app = context.applicationContext
        appContext = app
        repository = (existingRepository ?: SmartIslandSettingsRepository(app)).also { repo ->
            settingsJob = scope.launch {
                runSuspendCatchingLogged("GlyphMatrix", "settings collect failed") {
                    repo.settings.collect { settings = it }
                }
            }
        }
    }

    /** Testing/diagnostics hook: never called by production code paths. */
    fun detachForTest() {
        settingsJob?.cancel()
        settingsJob = null
        repository = null
        appContext = null
        controller?.release()
        controller = null
        capability = GlyphCapability.UNSUPPORTED
        scheduler.clear()
        rules = emptyList()
        rulesJsonSeen = null
        scope.cancel()
    }

    /**
     * Called from the listener hook AFTER classification, for classified-Notification posts only
     * (music/voip/timer etc. never reach here — consistent with the history recorder skip), and
     * only when the master switch is on (the caller checks first; this double-checks for free).
     */
    fun onNotificationMatch(packageName: String, title: String, text: String) {
        // HARD GUARD: this is called from the notification pipeline — a glyph bug must never
        // propagate into (or slow down) the listener. Everything is best-effort.
        runCatchingLogged("GlyphMatrix", "onNotificationMatch failed") {
            onNotificationMatchInternal(packageName, title, text)
        }
    }

    private fun onNotificationMatchInternal(packageName: String, title: String, text: String) {
        val current = settings
        if (!current.glyphMatrixEnabled) return

        val json = current.glyphNotificationRulesJson
        if (rulesJsonSeen !== json) {
            rules = GlyphNotificationRulesCodec.parseRules(json)
            rulesJsonSeen = json
        }

        // No contact source is wired into the listener yet, so contact criteria fall back to
        // sender-title contains (documented in the settings section copy).
        val matched = GlyphRuleMatcher.match(rules, packageName, title, text, contactsOnDevice = emptySet())
            ?: return

        val flash = scheduler.onMatch(matched, current.glyphFlashSeconds) ?: return
        scope.launch { renderFlash(flash) }
    }

    /** The capability shown by the settings banner; same detection the controller uses. */
    fun currentCapability(): GlyphCapability {
        ensureCapability()
        return capability
    }

    /**
     * The on-device diagnostics status line shown in the Glyph Matrix settings section, e.g.
     * "register=ok matrix=13 push=queued". Cheap and thread-safe: plain volatile reads.
     */
    fun statusLine(): String {
        ensureCapability()
        val s = controller?.status()
        return GlyphMatrixStatusFormatter.line(
            registerState = s?.registerState ?: "never",
            runtimeMatrixLength = s?.runtimeMatrixLength ?: 0,
            lastPush = s?.lastPush ?: "—",
        )
    }

    /**
     * "Test matrix": flashes an ALL-ON full-brightness frame for the configured flash duration,
     * then the usual blank + idle close. Ignores the user brightness floor on purpose — the point
     * is to verify every LED physically lights. Master switch off → no-op (same gate as flashes).
     */
    fun flashTestFrame() {
        val current = settings
        if (!current.glyphMatrixEnabled) return
        scope.launch {
            renderOneShotFrame(current, GlyphGlyphLibrary.renderTestAllOn(capability.matrixSize))
        }
    }

    /**
     * Manual test flash for an ARBITRARY grid (draw screen "Test flash", rule editor "Test"):
     * renders [grid] (13×13 0/1 from the editor, scaled to the device matrix) at the USER
     * brightness for the configured flash duration, then blank + idle close. BYPASSES rules and
     * cooldown entirely — it is a manual test, gated only by the master switch.
     */
    fun flashGlyphPreview(grid: IntArray) {
        val current = settings
        if (!current.glyphMatrixEnabled) return
        scope.launch {
            ensureCapability()
            val size = capability.matrixSize
            val rawBrightness = MIN_RAW_BRIGHTNESS +
                current.glyphBrightness.coerceIn(0, 100) * (MAX_RAW_BRIGHTNESS - MIN_RAW_BRIGHTNESS) / 100
            val scaled = GlyphCustomGlyphs.scaleGrid(grid, GlyphCustomGlyph.GRID_SIZE, size, rawBrightness)
            renderOneShotFrame(current, scaled)
        }
    }

    /** One lit frame for the flash window, then blank + idle close. Shared by test flashes. */
    private suspend fun renderOneShotFrame(current: SmartIslandSettings, lit: IntArray) {
        val activeController = renderMutex.withLock {
            ensureController() ?: return
        }
        activeController.pushFrame(lit)
        delay((current.glyphFlashSeconds * 1000f).toLong().coerceAtLeast(500L))
        activeController.pushFrame(IntArray(lit.size))
        delay(GLYPH_IDLE_CLOSE_MS)
        renderMutex.withLock {
            if (scheduler.currentFlash() == null) {
                controller?.release()
                controller = null
            }
        }
    }

    private fun ensureCapability(): GlyphCapability {
        val existing = capability
        if (existing !== GlyphCapability.UNSUPPORTED || appContext == null) return existing
        capability = GlyphCapabilityResolver.resolve(
            manufacturer = Build.MANUFACTURER,
            deviceModel = Build.MODEL,
            systemVersion = GlyphCapabilityResolver.systemVersionOf(Build.VERSION.INCREMENTAL, Build.DISPLAY),
            sdkPresent = true,
        )
        return capability
    }

    private fun ensureController(): GlyphMatrixController? {
        val cap = ensureCapability()
        if (!cap.supported) return null
        controller?.let { return it }
        val context = appContext ?: return null
        val created = GlyphMatrixController(GlyphMatrixSdkOutput(context))
        if (!created.connect(cap)) return null
        controller = created
        return created
    }

    // Custom-glyph cache keyed by the stored JSON string (identity compare, like the rules cache).
    @Volatile private var customsJsonSeen: String? = null
    @Volatile private var customs: List<com.jero009.essentialisland.data.GlyphCustomGlyph> = emptyList()

    private fun cachedCustoms(current: SmartIslandSettings): List<com.jero009.essentialisland.data.GlyphCustomGlyph> {
        val json = current.customGlyphsJson
        if (customsJsonSeen !== json) {
            customs = GlyphCustomGlyphs.parse(json)
            customsJsonSeen = json
        }
        return customs
    }

    /**
     * Resolution for a rule glyph id: custom:<id> looks up the stored grid (missing/deleted
     * custom glyph → NULL, the flash is skipped silently — same policy as unmatched
     * notifications); built-in ids render via the pure library. Library stays pure: resolution
     * happens here, at the coordinator.
     */
    private fun renderLitGrid(glyphId: String, size: Int, rawBrightness: Int): IntArray? {
        val current = settings
        val customLit = GlyphCustomGlyphs.resolveLitGrid(glyphId, cachedCustoms(current), size, rawBrightness)
        if (GlyphCustomGlyphs.isCustomGlyphId(glyphId)) return customLit
        return GlyphGlyphLibrary.render(glyphId, size, rawBrightness)
    }

    private suspend fun renderFlash(flash: GlyphFlashScheduler.Flash) {
        val activeController = renderMutex.withLock {
            // A newer match may have taken over while this loop waited on the mutex.
            if (scheduler.currentFlash()?.sequence != flash.sequence) return
            ensureController() ?: return
        }
        val size = capability.matrixSize
        val rawBrightness = MIN_RAW_BRIGHTNESS +
            settings.glyphBrightness.coerceIn(0, 100) * (MAX_RAW_BRIGHTNESS - MIN_RAW_BRIGHTNESS) / 100
        val lit = renderLitGrid(flash.glyphId, size, rawBrightness) ?: return // deleted custom glyph → silent
        val blank = IntArray(size * size)
        val segmentMs = ((flash.endMs - flash.startMs) / BLINK_SEGMENTS).coerceAtLeast(MIN_SEGMENT_MS)

        val frames = listOf(lit, blank, lit, blank)
        for (frame in frames) {
            if (scheduler.currentFlash()?.sequence != flash.sequence) return
            activeController.pushFrame(frame)
            delay(segmentMs)
        }

        // Idle policy: the matrix goes dark now; the SDK connection is released once the idle
        // window passes with no new flash (zero burn-in risk, zero wakeups between flashes).
        activeController.pushFrame(blank)
        delay(GLYPH_IDLE_CLOSE_MS)
        if (scheduler.active(System.currentTimeMillis()) == null) {
            renderMutex.withLock {
                if (scheduler.currentFlash() == null) {
                    controller?.release()
                    controller = null
                }
            }
        }
    }
}
