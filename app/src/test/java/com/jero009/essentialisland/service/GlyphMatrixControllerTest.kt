/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.service

import com.jero009.essentialisland.util.GlyphCapability
import com.jero009.essentialisland.util.GlyphCapabilityResolver
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The fake mimics the REAL SDK's async connect: `connect` dispatches and returns true, but the
 * service is only "bound" later, when [FakeAsyncOutput.simulateServiceConnected] runs. This is
 * the race the old synchronous fake hid — pushes before the bind must QUEUE, not drop.
 */
private class FakeAsyncOutput : GlyphMatrixOutput {
    var connectResult = true
    var connected = false
    val flushedOnConnect = mutableListOf<IntArray>()
    val pushed = mutableListOf<IntArray>()
    var released = false
    private var pending: IntArray? = null
    private var registerState = "never"
    private var runtimeLength = 0

    override fun connect(capability: GlyphCapability): Boolean = connectResult

    override fun pushFrame(grid: IntArray): GlyphPushResult {
        if (!connected) {
            pending = grid.copyOf()
            return GlyphPushResult.QUEUED
        }
        pushed.add(grid.copyOf())
        return GlyphPushResult.PUSHED
    }

    override fun release() {
        released = true
        pending = null
        connected = false
    }

    override fun status(): GlyphOutputStatus =
        GlyphOutputStatus(registerState, runtimeLength, "—")

    /** The binder-thread moment: register succeeds, the queued frame flushes first. */
    fun simulateServiceConnected() {
        connected = true
        registerState = "ok"
        runtimeLength = 13
        pending?.let { flushedOnConnect.add(it.copyOf()) }
        pending = null
    }

    fun hasPending(): Boolean = pending != null
}

class GlyphMatrixControllerTest {

    @MockK(relaxUnitFun = true)
    lateinit var output: GlyphMatrixOutput

    private val supported = GlyphCapability(
        supported = true,
        matrixSize = 13,
        registerTarget = GlyphCapabilityResolver.TARGET_DEVICE_25111P,
        reason = null,
    )

    private val gridA = intArrayOf(255, 0, 255, 0)
    private val gridB = intArrayOf(0, 255, 0, 255)

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
    }

    // ── Contract ────────────────────────────────────────────────────────────────────────

    @Test
    fun unsupportedCapabilityNeverTouchesTheOutput() {
        val controller = GlyphMatrixController(FakeAsyncOutput())
        assertFalse(controller.connect(GlyphCapability.UNSUPPORTED))
        assertEquals(GlyphPushResult.REJECTED, controller.pushFrame(gridA))
        controller.release()
    }

    @Test
    fun notOpenControllerRejectsPushes() {
        val controller = GlyphMatrixController(FakeAsyncOutput())
        assertEquals(GlyphPushResult.REJECTED, controller.pushFrame(gridA))
    }

    @Test
    fun failedConnectRejectsPushesWithoutDelegating() {
        val fake = FakeAsyncOutput().apply { connectResult = false }
        val controller = GlyphMatrixController(fake)
        assertFalse(controller.connect(supported))
        assertEquals(GlyphPushResult.REJECTED, controller.pushFrame(gridA))
        assertFalse(fake.hasPending())
    }

    @Test
    fun noopOutputSwallowsEverythingWithoutThrowing() {
        val noop = NoopGlyphMatrixOutput()
        assertFalse(noop.connect(GlyphCapability.UNSUPPORTED))
        assertEquals(GlyphPushResult.REJECTED, noop.pushFrame(gridA))
        noop.release()
        assertEquals("never", noop.status().registerState)
        // The controller built on it behaves the same, end to end.
        val controller = GlyphMatrixController(noop)
        assertFalse(controller.connect(supported))
        assertEquals(GlyphPushResult.REJECTED, controller.pushFrame(gridA))
    }

    // ── The async-bind race (the real-device root cause) ────────────────────────────────

    @Test
    fun pushBeforeServiceConnectIsQueuedNotDropped() {
        val fake = FakeAsyncOutput()
        val controller = GlyphMatrixController(fake)
        assertTrue(controller.connect(supported))
        assertEquals(GlyphPushResult.QUEUED, controller.pushFrame(gridA))
        assertTrue(fake.hasPending())
        assertEquals("queued", controller.status().lastPush)
    }

    @Test
    fun queuedLatestWinsFlushesOnConnectAndLaterPushesPassThrough() {
        val fake = FakeAsyncOutput()
        val controller = GlyphMatrixController(fake)
        controller.connect(supported)

        // (a) before bind: queued, never dropped.
        assertEquals(GlyphPushResult.QUEUED, controller.pushFrame(gridA))
        // (b) single slot, latest wins: gridB replaces gridA.
        assertEquals(GlyphPushResult.QUEUED, controller.pushFrame(gridB))
        // (c) the bind lands: exactly ONE frame flushes — the latest (gridB).
        fake.simulateServiceConnected()
        assertEquals(1, fake.flushedOnConnect.size)
        assertTrue(fake.flushedOnConnect[0].contentEquals(gridB))
        // (d) after connect, pushes go straight through (the flush bypasses the controller,
        // so only the direct gridA lands in `pushed`).
        assertEquals(GlyphPushResult.PUSHED, controller.pushFrame(gridA))
        assertEquals(1, fake.pushed.size)
        assertTrue(fake.pushed[0].contentEquals(gridA))
        assertEquals("ok", controller.status().lastPush)
    }

    @Test
    fun releaseClearsThePendingFrame() {
        val fake = FakeAsyncOutput()
        val controller = GlyphMatrixController(fake)
        controller.connect(supported)
        assertEquals(GlyphPushResult.QUEUED, controller.pushFrame(gridA))
        controller.release()
        assertTrue(fake.released)
        assertFalse(fake.hasPending())
        // A late bind after release must NOT flush a frame for a closed controller.
        fake.simulateServiceConnected()
        assertTrue(fake.flushedOnConnect.isEmpty())
    }

    @Test
    fun identicalConsecutiveFramesAreDedupedOnceConnected() {
        val fake = FakeAsyncOutput()
        val controller = GlyphMatrixController(fake)
        controller.connect(supported)
        fake.simulateServiceConnected()
        assertEquals(GlyphPushResult.PUSHED, controller.pushFrame(gridA))
        assertEquals(GlyphPushResult.DEDUPED, controller.pushFrame(gridA.copyOf()))
        assertEquals(GlyphPushResult.PUSHED, controller.pushFrame(gridB))
        assertEquals(1, fake.pushed.count { it.contentEquals(gridA) })
        assertEquals(1, fake.pushed.count { it.contentEquals(gridB) })
    }

    @Test
    fun reconnectResetsTheDeduper() {
        val fake = FakeAsyncOutput()
        val controller = GlyphMatrixController(fake)
        controller.connect(supported)
        fake.simulateServiceConnected()
        controller.pushFrame(gridA)
        controller.release()
        controller.connect(supported)
        fake.simulateServiceConnected()
        assertEquals(GlyphPushResult.PUSHED, controller.pushFrame(gridA))
    }

    // ── Diagnostics status ──────────────────────────────────────────────────────────────

    @Test
    fun statusTracksRegisterLengthAndLastPush() {
        val fake = FakeAsyncOutput()
        val controller = GlyphMatrixController(fake)
        controller.connect(supported)
        // Before the bind: register never attempted, runtime length unknown.
        assertEquals("never", controller.status().registerState)
        assertEquals(0, controller.status().runtimeMatrixLength)
        // Pre-connect push: queued, recorded as such.
        assertEquals(GlyphPushResult.QUEUED, controller.pushFrame(gridB))
        assertEquals("queued", controller.status().lastPush)
        // The bind lands: register state and runtime length become known.
        fake.simulateServiceConnected()
        assertEquals("ok", controller.status().registerState)
        assertEquals(13, controller.status().runtimeMatrixLength)
    }

    @Test
    fun statusFormatterProducesTheOnDeviceLine() {
        assertEquals(
            "register=ok matrix=13 push=queued",
            GlyphMatrixStatusFormatter.line("ok", 13, "queued"),
        )
        assertEquals(
            "register=never matrix=? push=—",
            GlyphMatrixStatusFormatter.line("never", 0, "—"),
        )
        assertEquals(
            "register=failed matrix=13 push=dropped",
            GlyphMatrixStatusFormatter.line("failed", 13, "dropped"),
        )
    }

    @Test
    fun deduperSuppressesOnlyIdenticalGrids() {
        val deduper = GlyphFrameDeduper()
        assertTrue(deduper.shouldPush(gridA))
        assertFalse(deduper.shouldPush(gridA.copyOf()))
        assertTrue(deduper.shouldPush(gridB))
        deduper.reset()
        assertTrue(deduper.shouldPush(gridB))
    }

    @Test
    fun capabilityTargetsMapToTheRegisteredDeviceConstants() {
        // The 4a Pro is the primary target; the resolver must keep handing its exact constant name.
        assertEquals("DEVICE_25111p", GlyphCapabilityResolver.TARGET_DEVICE_25111P)
        assertEquals("DEVICE_23112", GlyphCapabilityResolver.TARGET_DEVICE_23112)
    }
}
