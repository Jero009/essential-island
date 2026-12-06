/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.service

import android.content.ComponentName
import android.content.Context
import com.jero009.essentialisland.util.AppLogRecorder
import com.jero009.essentialisland.util.GlyphCapability
import com.jero009.essentialisland.util.GlyphCapabilityResolver
import com.jero009.essentialisland.util.runCatchingLogged
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphMatrixManager

private const val TAG: String = "GlyphMatrix"

/** The result of one [GlyphMatrixOutput.pushFrame] call, as observed by the controller. */
enum class GlyphPushResult {
    /** Handed to the SDK and sent. */
    PUSHED,
    /** Service not bound yet — stored (single slot, latest wins) and flushed on connect. */
    QUEUED,
    /** Intentionally swallowed: identical to the frame already on the matrix. */
    DEDUPED,
    /** Permanently cannot push: not open / unsupported / SDK call failed. */
    REJECTED,
}

/** Register/push diagnostics, aggregated into the on-device status line in the settings section. */
data class GlyphOutputStatus(
    /** "never" (no bind attempt yet), "ok", or "failed". */
    val registerState: String,
    /** Matrix length reported by the service once known; 0 = unknown. */
    val runtimeMatrixLength: Int,
    /** Last controller-observed push: "—", "ok", "queued", or "dropped". */
    val lastPush: String,
)

object GlyphMatrixStatusFormatter {
    /**
     * The exact on-device string format, e.g. "register=ok matrix=13 push=queued".
     * Unknown runtime length renders as "?".
     */
    fun line(registerState: String, runtimeMatrixLength: Int, lastPush: String): String =
        "register=$registerState matrix=${if (runtimeMatrixLength > 0) runtimeMatrixLength.toString() else "?"} push=$lastPush"
}

/**
 * The ONLY file in the app allowed to import `com.nothing.ketchum` classes. Everything matrix-
 * related flows through this narrow surface:
 * - [GlyphMatrixOutput] hides the SDK behind a plain Kotlin interface; the no-op impl keeps the
 *   app running unchanged on non-Nothing devices and in unit tests.
 * - Only APP-driven APIs are used (`setAppMatrixFrame` / `closeAppMatrix`) — never
 *   `setMatrixFrame`, which conflicts with the user's active Glyph Toys.
 * - Service binding is ASYNC: `init(callback)` returns before `onServiceConnected` runs, so
 *   early frames are QUEUED (single slot, latest wins) and flushed right after `register` —
 *   exactly the official Nothing example's pattern. Nothing is silently dropped.
 * - Every SDK call is guarded and degrades to the no-op behavior; a missing Nothing service
 *   (other OEMs, emulators, pre-33 devices) can never crash-loop the app.
 */
interface GlyphMatrixOutput {
    /** Binds the Nothing service and registers [capability]'s device target. False = not even dispatched. */
    fun connect(capability: GlyphCapability): Boolean

    /** Pushes one brightness grid (size*size, 0..255 per cell). See [GlyphPushResult]. */
    fun pushFrame(grid: IntArray): GlyphPushResult

    /** Stops displaying app content (closeAppMatrix), unbinds, and clears any queued frame. */
    fun release()

    /** Register state + runtime matrix length for diagnostics (lastPush is filled by the controller). */
    fun status(): GlyphOutputStatus
}

/** The degrade path: unsupported device, missing SDK/service, or master switch off. */
class NoopGlyphMatrixOutput : GlyphMatrixOutput {
    override fun connect(capability: GlyphCapability): Boolean = false
    override fun pushFrame(grid: IntArray): GlyphPushResult = GlyphPushResult.REJECTED
    override fun release() {}
    override fun status(): GlyphOutputStatus = GlyphOutputStatus("never", 0, "—")
}

/**
 * Real SDK-backed output. Frames are pushed as raw brightness int arrays via
 * [GlyphMatrixManager.setAppMatrixFrame] (int[] overload — the app-driven path).
 */
class GlyphMatrixSdkOutput(private val context: Context) : GlyphMatrixOutput {

    private var manager: GlyphMatrixManager? = null

    // Written from the service-binder thread (onServiceConnected), read from render coroutines.
    @Volatile private var connected = false
    @Volatile private var pendingFrame: IntArray? = null
    @Volatile private var registerState: String = "never"
    @Volatile private var runtimeLength: Int = 0

    private fun targetFor(capability: GlyphCapability): String? = when (capability.registerTarget) {
        GlyphCapabilityResolver.TARGET_DEVICE_25111P -> Glyph.DEVICE_25111p
        GlyphCapabilityResolver.TARGET_DEVICE_23112 -> Glyph.DEVICE_23112
        else -> null
    }

    override fun connect(capability: GlyphCapability): Boolean {
        if (!capability.supported) return false
        val target = targetFor(capability) ?: return false
        return runCatchingLogged(TAG, "GlyphMatrix connect") {
            val gm = manager ?: GlyphMatrixManager.getInstance(context.applicationContext).also { manager = it }
            gm.init(object : GlyphMatrixManager.Callback {
                override fun onServiceConnected(componentName: ComponentName) {
                    // The service is NOW bound — register here and flush anything queued before
                    // this moment (the official Nothing example pushes its first frame in here).
                    val registered = runCatchingLogged(TAG, "GlyphMatrix register") {
                        gm.register(target)
                        runtimeLength = Common.getDeviceMatrixLength()
                        registerState = "ok"
                        AppLogRecorder.i(
                            TAG,
                            "GlyphMatrix register ok (target=$target, matrix=$runtimeLength)",
                        )
                        true
                    }
                    if (registered != null) {
                        connected = true
                        AppLogRecorder.i(TAG, "GlyphMatrix service connected (target=$target)")
                        pendingFrame?.let { pending ->
                            val flushed = runCatchingLogged(TAG, "GlyphMatrix flush pending frame") {
                                gm.setAppMatrixFrame(pending)
                                true
                            }
                            pendingFrame = null
                            if (flushed != null) {
                                AppLogRecorder.i(TAG, "GlyphMatrix flushed queued frame on connect")
                            }
                        }
                    } else {
                        registerState = "failed"
                        AppLogRecorder.e(TAG, "GlyphMatrix register failed")
                    }
                }

                override fun onServiceDisconnected(componentName: ComponentName) {
                    // Keep pendingFrame: the next bind flushes it.
                    connected = false
                }
            })
            true
        } != null
    }

    override fun pushFrame(grid: IntArray): GlyphPushResult {
        val gm = manager ?: return GlyphPushResult.REJECTED
        if (!connected) {
            // The bind is in flight — retain the LATEST frame and report it as queued, never drop.
            pendingFrame = grid.copyOf()
            return GlyphPushResult.QUEUED
        }
        return runCatchingLogged(TAG, "GlyphMatrix pushFrame") {
            gm.setAppMatrixFrame(grid)
            GlyphPushResult.PUSHED
        } ?: GlyphPushResult.REJECTED
    }

    override fun release() {
        pendingFrame = null
        connected = false
        val gm = manager ?: return
        runCatchingLogged(TAG, "GlyphMatrix release") {
            gm.closeAppMatrix()
            gm.unInit()
            true
        }
        manager = null
    }

    override fun status(): GlyphOutputStatus = GlyphOutputStatus(
        registerState = registerState,
        runtimeMatrixLength = runtimeLength,
        lastPush = "—",
    )
}

/**
 * Pure: suppresses identical consecutive frames so the SDK never receives a no-op write while a
 * blink ticker re-renders an unchanged frame. [reset] clears the memory on connect/release.
 */
class GlyphFrameDeduper {
    private var last: IntArray? = null

    fun shouldPush(grid: IntArray): Boolean {
        val previous = last
        if (previous != null && previous.contentEquals(grid)) return false
        last = grid.copyOf()
        return true
    }

    fun reset() {
        last = null
    }
}

/**
 * The gate every matrix write goes through. Unsupported device → never constructed with a real
 * output; every push deduped; release always safe. Phase 2's coordinator is the only caller.
 * Tracks the last push outcome for the on-device diagnostics status line.
 */
class GlyphMatrixController(private val output: GlyphMatrixOutput) {

    private val deduper = GlyphFrameDeduper()
    @Volatile private var open = false
    @Volatile private var lastPush: String = "—"

    fun connect(capability: GlyphCapability): Boolean {
        if (!capability.supported) return false
        open = output.connect(capability)
        deduper.reset()
        return open
    }

    fun pushFrame(grid: IntArray): GlyphPushResult {
        if (!open) {
            lastPush = "dropped"
            return GlyphPushResult.REJECTED
        }
        if (!deduper.shouldPush(grid)) return GlyphPushResult.DEDUPED
        val result = output.pushFrame(grid)
        lastPush = when (result) {
            GlyphPushResult.PUSHED -> "ok"
            GlyphPushResult.QUEUED -> "queued"
            GlyphPushResult.REJECTED -> "dropped"
            GlyphPushResult.DEDUPED -> lastPush // intentional swallow, outcome unchanged
        }
        return result
    }

    fun release() {
        if (!open) return
        open = false
        deduper.reset()
        lastPush = "—"
        output.release()
    }

    /** Register/push diagnostics with the controller's own last-push outcome merged in. */
    fun status(): GlyphOutputStatus {
        val outputStatus = output.status()
        return GlyphOutputStatus(
            registerState = outputStatus.registerState,
            runtimeMatrixLength = outputStatus.runtimeMatrixLength,
            lastPush = lastPush,
        )
    }
}
