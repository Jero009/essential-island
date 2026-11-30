/*
 * Essential Island (2026)
 * Based on SmartIsland © Animesh Gupta — github.com/agupta07505 (GPL-3.0)
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.util

import android.bluetooth.BluetoothManager
import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/** Log tag for the earbuds state store. */
private const val TAG = "EarbudsState"

/**
 * Remembers the last-read earbuds state (ANC mode, EQ preset, in-ear switch) per device so the expanded
 * card composes at its final height from the first frame. v1.12.0 froze the expand morph when the
 * RFCOMM read landed a couple of seconds AFTER the card was shown: the arriving rows grew the measured
 * height mid-shown and the shell never picked the new target up. The state is therefore read when the
 * connection card appears (see [BluetoothConnectionMonitor]) and the expanded card — which is
 * PRE-COMPOSED while the island is collapsed (IslandCardHost's PrewarmedCard) — follows the store
 * while it is not drawn, so whatever the pre-warm learns lands before the first visible frame. Once
 * the card is on screen only the values of rows already shown update ([rowsVisibleWhileShown]); a row
 * the session does not show appears on the next expansion, never mid-shown.
 */
object EarbudsStateStore {

    data class Snapshot(val ancMode: Int?, val eqPreset: Int?, val inEarOn: Boolean?)

    private val snapshots = MutableStateFlow<Map<String, Snapshot>>(emptyMap())
    val states: StateFlow<Map<String, Snapshot>> = snapshots

    /** One shared read per device: concurrent callers await the same result instead of racing it. */
    private val inFlightReads = java.util.concurrent.ConcurrentHashMap<String, CompletableDeferred<Snapshot?>>()

    private val attempted = java.util.Collections.synchronizedSet(HashSet<String>())

    /** MAC address per device name, remembered by the connection monitor (BluetoothManager device
     *  lookups return nothing on Android 17 / Nothing OS, so the address is the reliable way in). */
    private val addresses = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** Remembers [address] for [name] so reads can open the device directly. */
    fun rememberDeviceAddress(name: String, address: String) {
        if (address.isNotBlank()) addresses[name] = address
    }

    fun addressOf(name: String): String? = addresses[name]

    /** True once a read was attempted for [name] this process (answered or not) — pre-warm fires once. */
    fun hasBeenAttempted(name: String): Boolean = attempted.contains(name)

    private fun markAttempted(name: String) {
        attempted.add(name)
    }

    /** The stored state for [name], or null when this device has never answered a read. */
    fun snapshot(name: String): Snapshot? = snapshots.value[name]

    fun isKnown(name: String): Boolean = snapshot(name) != null

    fun put(name: String, snapshot: Snapshot?) {
        if (snapshot == null) return
        snapshots.value = snapshots.value + (name to snapshot)
    }

    /**
     * Runs [reader] (the blocking RFCOMM read) and stores the result. A read that does not answer
     * leaves the store untouched: a device that answered once keeps its state instead of losing it
     * to a later failed read. An answer that is only PARTIAL (e.g. the ANC read replied but the EQ
     * / in-ear reads timed out) merges field by field ([mergeKnown]) so one flaky reply never
     * erases the Equalizer / in-ear values a later expansion composes from. A second caller for
     * the same device while a read is still in flight (the pill-time pre-warm vs. the pre-composed
     * expanded card, typically) awaits THAT read's result — the old behaviour of returning the
     * stale snapshot instantly is what made the first load render blank and stay blank. Every
     * attempt and outcome is logged always-on — the ANC panel's visibility depends on this read,
     * so a silent failure here is undiagnosable.
     */
    suspend fun refresh(name: String, reader: suspend () -> Snapshot?): Snapshot? {
        markAttempted(name)
        inFlightReads[name]?.let { running ->
            return runCatching { running.await() }.getOrDefault(snapshot(name))
        }
        val deferred = CompletableDeferred<Snapshot?>()
        inFlightReads[name] = deferred
        try {
            val read = reader()
            val result = if (read == null) {
                AppLogRecorder.recordCritical("W", TAG, "earbuds state read failed: $name — keeping the previous state")
                snapshot(name)
            } else {
                val merged = mergeKnown(snapshot(name), read)
                put(name, merged)
                AppLogRecorder.recordCritical(
                    "I", TAG,
                    "earbuds state read: $name — anc=${merged.ancMode} eq=${merged.eqPreset} inEar=${merged.inEarOn}"
                )
                merged
            }
            deferred.complete(result)
            return result
        } catch (t: Throwable) {
            // Never leave awaiters hanging on a crashed reader: hand them the kept state.
            deferred.complete(snapshot(name))
            throw t
        } finally {
            inFlightReads.remove(name, deferred)
        }
    }

    /**
     * The one-shot read of all three values over the vendor RFCOMM channel; null when nothing answered.
     * The device is resolved by its remembered MAC address first — BluetoothManager's connected-device
     * lookups return nothing on Android 17 / Nothing OS (the v1.11.5 finding), so the address — which the
     * connection monitor remembered from the audio route — is the reliable way in.
     */
    suspend fun readFromDevice(context: Context, name: String): Snapshot? = withContext(Dispatchers.IO) {
        val adapter = runCatching {
            (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        }.getOrNull()
        val device = addressOf(name)?.let { address ->
            runCatching { adapter?.getRemoteDevice(address) }.getOrNull()
        } ?: NothingAnc.findConnectedDevice(context, name) ?: run {
            AppLogRecorder.recordCritical(
                "W", TAG,
                "earbuds read: no device resolved for $name (address=${addressOf(name) ?: "none"}, adapter=${if (adapter == null) "missing" else "present"})"
            )
            return@withContext null
        }
        val client = NothingAncClient(device)
        try {
            if (!client.connect()) {
                AppLogRecorder.recordCritical("W", TAG, "earbuds read: RFCOMM connect failed for $name")
                return@withContext null
            }
            val cmf = NothingAnc.isCmfDevice(name)
            Snapshot(
                ancMode = client.readAnc()?.let { NothingAnc.modeFromPayload(it, 0x401E) },
                eqPreset = client.readEqPreset(cmf)?.let { NothingAnc.presetFromPayload(it) },
                inEarOn = client.readInEar()?.let { NothingAnc.inEarFromPayload(it) }
            )
        } finally {
            client.close()
        }
    }

    /** Convenience used by callers that read straight from the device. */
    suspend fun refreshFromDevice(context: Context, name: String): Snapshot? =
        refresh(name) { readFromDevice(context, name) }

    /**
     * A read's fields overwrite the last known state field by field: a field the read could not
     * answer (null — the command timed out, or the model reports no such feature) keeps the
     * previously known value instead of erasing it. Without this, one partially-answered read
     * (ANC replied, EQ / in-ear timed out) blanked the Equalizer and in-ear rows for every
     * expansion until a full read happened to succeed.
     */
    fun mergeKnown(previous: Snapshot?, read: Snapshot): Snapshot = Snapshot(
        ancMode = read.ancMode ?: previous?.ancMode,
        eqPreset = read.eqPreset ?: previous?.eqPreset,
        inEarOn = read.inEarOn ?: previous?.inEarOn
    )

    /**
     * The session's values after a read landed while the card is shown: the values of rows the
     * session already shows update in place (values change, not the row set — the measured height
     * class holds), and a row the session does not show stays off until the next expansion
     * composes it from the store. Rows appearing mid-shown grow the measured height under the
     * expanded shell and freeze the expand morph (the v1.12.0 regression) — this is that guard.
     */
    fun rowsVisibleWhileShown(shown: Snapshot?, read: Snapshot?): Snapshot? {
        if (shown == null) return null
        return Snapshot(
            ancMode = if (shown.ancMode != null) read?.ancMode ?: shown.ancMode else null,
            eqPreset = if (shown.eqPreset != null) read?.eqPreset ?: shown.eqPreset else null,
            inEarOn = if (shown.inEarOn != null) read?.inEarOn ?: shown.inEarOn else null
        )
    }

    /** Test isolation only: clears every stored device state and attempt marker. */
    internal fun resetForTest() {
        snapshots.value = emptyMap()
        attempted.clear()
        addresses.clear()
        inFlightReads.clear()
    }
}
