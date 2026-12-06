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
import android.graphics.Bitmap
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphMatrixFrame
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphMatrixObject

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
    @Volatile private var lastSdkPush: String = "—"

    // One reusable ARGB bitmap per output, allocated at first push/flush (never per frame at 2 Hz).
    private var bitmap: Bitmap? = null
    private var bitmapSize: Int = 0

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
                            pendingFrame = null
                            val flushed = pushGrid(gm, pending)
                            lastSdkPush = if (flushed) "ok" else "dropped"
                            if (flushed) {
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

    /**
     * The PROVEN working push path (per the reference GlyphRenderer on the real 4a Pro): the SDK
     * IGNORES raw grayscale arrays from setAppMatrixFrame(int[]) — frames must be SDK-ENCODED.
     * Convert the grayscale grid (already scaled 0..255 by the coordinator) to an ARGB_8888
     * bitmap, wrap it in a GlyphMatrixObject (brightness 255 — the grid carries the levels),
     * put it on a GlyphMatrixFrame and push frame.render(). Blank grids go through the same
     * path (a black bitmap leaves the matrix dark).
     */
    private fun pushGrid(gm: GlyphMatrixManager, grid: IntArray): Boolean {
        val n = if (runtimeLength > 0) runtimeLength else kotlin.math.sqrt(grid.size.toFloat()).toInt().coerceAtLeast(1)
        if (grid.size != n * n) {
            AppLogRecorder.e(TAG, "GlyphMatrix frame size ${grid.size} != matrix $n×$n — dropped")
            return false
        }
        val bmp = bitmap?.takeIf { it.width == n && it.height == n }
            ?: Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888).also { bitmap = it; bitmapSize = n }
        val argb = IntArray(n * n)
        for (i in grid.indices) {
            val v = grid[i].coerceIn(0, 255)
            argb[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        bmp.setPixels(argb, 0, n, 0, 0, n, n)
        val obj = GlyphMatrixObject.Builder()
            .setImageSource(bmp)
            .setPosition(0, 0)
            .setScale(100)
            .setOrientation(0)
            .setBrightness(255)
            .build()
        val frame = GlyphMatrixFrame.Builder().addTop(obj).build(context)
        gm.setAppMatrixFrame(frame.render())
        return true
    }

    override fun pushFrame(grid: IntArray): GlyphPushResult {
        val gm = manager ?: return GlyphPushResult.REJECTED
        if (!connected) {
            // The bind is in flight — retain the LATEST frame and report it as queued, never drop.
            pendingFrame = grid.copyOf()
            return GlyphPushResult.QUEUED
        }
        return runCatchingLogged(TAG, "GlyphMatrix pushFrame") {
            if (pushGrid(gm, grid)) GlyphPushResult.PUSHED else GlyphPushResult.REJECTED
        } ?: GlyphPushResult.REJECTED
    }

    override fun release() {
        pendingFrame = null
        connected = false
        bitmap = null
        bitmapSize = 0
        lastSdkPush = "—"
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
        lastPush = lastSdkPush,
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

    /** Register/push diagnostics with the controller's own last-push outcome merged in. The
     *  connect-flush path pushes BESIDE the controller, so an SDK-side "ok" surfaces when this
     *  controller has not observed a push itself (that gap hid the raw-array bug). */
    fun status(): GlyphOutputStatus {
        val outputStatus = output.status()
        val lastPush = if (lastPush == "—") outputStatus.lastPush else lastPush
        return GlyphOutputStatus(
            registerState = outputStatus.registerState,
            runtimeMatrixLength = outputStatus.runtimeMatrixLength,
            lastPush = lastPush,
        )
    }
}
