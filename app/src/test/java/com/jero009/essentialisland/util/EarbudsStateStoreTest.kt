/*
 * Essential Island (2026)
 * Based on SmartIsland © Animesh Gupta — github.com/agupta07505 (GPL-3.0)
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.util

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The earbuds state store backs the expanded Bluetooth card: v1.12.0 froze the expand morph when the
 * ANC/EQ/in-ear read landed a couple of seconds after the card was shown (the arriving rows grew the
 * measured height mid-session). The rules pinned here: the store keeps answered reads per device, a
 * failed read never wipes known state, a PARTIAL read never erases the fields it could not answer,
 * concurrent callers share one in-flight read (the pill-time pre-warm vs. the pre-composed expanded
 * card), and a read landing mid-shown must NOT change the session's row set — that is the
 * expand-with-hidden-ANC-panel regression guard.
 */
class EarbudsStateStoreTest {

    @Before
    fun setUp() {
        EarbudsStateStore.resetForTest()
    }

    private fun put(name: String, ancMode: Int?, eqPreset: Int?, inEarOn: Boolean?) {
        EarbudsStateStore.put(name, EarbudsStateStore.Snapshot(ancMode, eqPreset, inEarOn))
    }

    @Test
    fun storeRoundTripsAndIsolatesDevices() {
        put("Nothing Ear (2)", ancMode = 4, eqPreset = 0, inEarOn = true)
        put("CMF Buds 2", ancMode = 1, eqPreset = 3, inEarOn = false)

        assertEquals(EarbudsStateStore.Snapshot(4, 0, true), EarbudsStateStore.snapshot("Nothing Ear (2)"))
        assertEquals(EarbudsStateStore.Snapshot(1, 3, false), EarbudsStateStore.snapshot("CMF Buds 2"))
        assertNull(EarbudsStateStore.snapshot("Nothing Ear (a)"))
        assertTrue(EarbudsStateStore.isKnown("Nothing Ear (2)"))
        assertFalse(EarbudsStateStore.isKnown("Nothing Ear (a)"))
    }

    @Test
    fun failedRefreshKeepsTheKnownStateAndMarksTheAttempt() {
        put("Nothing Headphone (a)", ancMode = 1, eqPreset = 2, inEarOn = true)

        val result = runBlocking(Dispatchers.Unconfined) {
            EarbudsStateStore.refresh("Nothing Headphone (a)") { null }
        }

        // Nothing answered: the call hands back the kept state instead of wiping it.
        assertEquals(EarbudsStateStore.Snapshot(1, 2, true), result)
        assertEquals(
            EarbudsStateStore.Snapshot(1, 2, true),
            EarbudsStateStore.snapshot("Nothing Headphone (a)")
        ) // a later failed read must not wipe the known state
        assertTrue(EarbudsStateStore.hasBeenAttempted("Nothing Headphone (a)"))
    }

    @Test
    fun refreshStoresOnlyAnsweredReads() {
        val result = runBlocking(Dispatchers.Unconfined) {
            EarbudsStateStore.refresh("Nothing Ear") {
                EarbudsStateStore.Snapshot(ancMode = 7, eqPreset = 5, inEarOn = false)
            }
        }
        assertEquals(EarbudsStateStore.Snapshot(7, 5, false), result)
        assertEquals(EarbudsStateStore.Snapshot(7, 5, false), EarbudsStateStore.snapshot("Nothing Ear"))
    }

    /**
     * The partial-read poisoning guard: the earbuds answer the ANC read but time out on the EQ /
     * in-ear reads (one socket, three sequential commands). The fields the read could not answer
     * must keep their last known values — without this one flaky read blanked the Equalizer and
     * in-ear rows until a full read happened to succeed.
     */
    @Test
    fun partialReadKeepsTheFieldsItCouldNotAnswer() {
        put("Nothing Ear (a)", ancMode = 1, eqPreset = 3, inEarOn = true)

        val result = runBlocking(Dispatchers.Unconfined) {
            EarbudsStateStore.refresh("Nothing Ear (a)") {
                EarbudsStateStore.Snapshot(ancMode = 7, eqPreset = null, inEarOn = null)
            }
        }

        assertEquals(EarbudsStateStore.Snapshot(7, 3, true), result)
        assertEquals(EarbudsStateStore.Snapshot(7, 3, true), EarbudsStateStore.snapshot("Nothing Ear (a)"))
    }

    /**
     * THE FIRST-LOAD FIX, store side: the connection monitor pre-warms the store at pill time and the
     * pre-composed expanded card reads at the same moment. The second caller must await the in-flight
     * read's result (and run the reader only once) — returning the stale cold snapshot instantly is
     * what left the first load blank with nothing to re-render it.
     */
    @Test
    fun concurrentRefreshesShareTheInFlightRead() = runBlocking {
        val readStarted = CompletableDeferred<Unit>()
        val releaseRead = CompletableDeferred<Unit>()
        var readerRuns = 0

        val first = launch(Dispatchers.Unconfined) {
            EarbudsStateStore.refresh("Nothing Ear (a)") {
                readerRuns++
                readStarted.complete(Unit)
                releaseRead.await()
                EarbudsStateStore.Snapshot(ancMode = 1, eqPreset = 2, inEarOn = true)
            }
        }
        readStarted.await()

        // Second caller while the first read is still running: no reader of its own, same result.
        val second = async(Dispatchers.Unconfined) {
            EarbudsStateStore.refresh("Nothing Ear (a)") {
                throw AssertionError("the in-flight read must be shared, not re-run")
            }
        }
        releaseRead.complete(Unit)

        assertEquals(EarbudsStateStore.Snapshot(1, 2, true), second.await())
        first.join()
        assertEquals(1, readerRuns)
    }

    /**
     * THE REGRESSION GUARD: a read landing while the card is shown updates the values of rows the
     * session already shows (in place, no row-set change), and a row the session does not show
     * stays off until the next expansion — rows appearing mid-shown grow the card under the
     * expanded shell and freeze the expand morph (v1.12.0).
     */
    @Test
    fun readWhileShownUpdatesValuesOnlyNeverTheRowSet() {
        val ancOnly = EarbudsStateStore.Snapshot(ancMode = 1, eqPreset = null, inEarOn = null)
        val fullPanel = EarbudsStateStore.Snapshot(ancMode = 4, eqPreset = 0, inEarOn = true)

        // The session shows only the ANC panel: the EQ / in-ear rows must NOT appear mid-shown…
        val partial = EarbudsStateStore.rowsVisibleWhileShown(ancOnly, fullPanel)
        assertEquals(EarbudsStateStore.Snapshot(4, null, null), partial)

        // …while every shown row takes the read's fresh value.
        val updated = EarbudsStateStore.rowsVisibleWhileShown(fullPanel, fullPanel.copy(ancMode = 7))
        assertEquals(EarbudsStateStore.Snapshot(7, 0, true), updated)

        // A failed read while shown keeps the current rows.
        assertEquals(fullPanel, EarbudsStateStore.rowsVisibleWhileShown(fullPanel, null))

        // A session that shows nothing (blank first load) adopts nothing mid-shown.
        val blank = EarbudsStateStore.rowsVisibleWhileShown(EarbudsStateStore.Snapshot(null, null, null), fullPanel)
        assertEquals(EarbudsStateStore.Snapshot(null, null, null), blank)
        assertNull(EarbudsStateStore.rowsVisibleWhileShown(null, fullPanel))
    }

    /** The remembered MAC address is what lets reads bypass the broken Android-17 device lookups. */
    @Test
    fun deviceAddressIsRememberedAndIsolatedPerDevice() {
        EarbudsStateStore.rememberDeviceAddress("Nothing Headphone (a)", "2C:BE:EE:72:E4:AA")
        assertEquals("2C:BE:EE:72:E4:AA", EarbudsStateStore.addressOf("Nothing Headphone (a)"))
        assertNull(EarbudsStateStore.addressOf("CMF Buds 2"))

        // A blank address is not remembered (it would break getRemoteDevice).
        EarbudsStateStore.rememberDeviceAddress("CMF Buds 2", "")
        assertNull(EarbudsStateStore.addressOf("CMF Buds 2"))
    }
}