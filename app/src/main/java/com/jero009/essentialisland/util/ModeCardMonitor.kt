/*
 * Essential Island (2026)
 * Based on SmartIsland © Animesh Gupta — github.com/agupta07505 (GPL-3.0)
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.util

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.nfc.NfcAdapter
import android.os.Build
import com.jero009.essentialisland.data.INotificationRepository
import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.model.DndModes
import com.jero009.essentialisland.model.IslandEvent
import com.jero009.essentialisland.model.IslandMode
import com.jero009.essentialisland.model.IslandNotification
import com.jero009.essentialisland.model.ModeStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns the "system_vibration" and "system_dnd" mode cards. Vibration is the ringer mode
 * (AudioManager.RINGER_MODE_CHANGED broadcast); Do Not Disturb is the interruption filter
 * (NotificationManager's INTERRUPTION_FILTER_CHANGED / NOTIFICATION_POLICY_CHANGED broadcasts,
 * the same pair the DND idle widget listens to). No permission is needed for either.
 *
 * Both are MODE cards, like the Bluetooth state card: shown while the mode is on, removed when it
 * ends, never auto-expanded and never expandable ([ModeCardRules.mayExpand] keeps them collapsed).
 * They follow the device-state card rules everywhere else too — the pill shows them, the hidden
 * landscape island is never woken by them (LandscapeSurfacing only wakes for notifications and
 * calls). A slow poll backs the broadcasts up (a mode switching between two DND filters keeps the
 * same interruption filter, and the process may start with the mode already on).
 *
 * Every decision is [ModeCardRules]/[ModeCardDecider], pure and unit tested.
 */
class ModeCardMonitor(
    private val context: Context,
    private val scope: CoroutineScope,
    private val repository: INotificationRepository,
    private val settingsProvider: () -> SmartIslandSettings
) {
    private var job: Job? = null
    private var receiver: BroadcastReceiver? = null
    private var ringerObserver: android.database.ContentObserver? = null

    // Vibration removes INSTANTLY when the ringer leaves VIBRATE (ringer-mode broadcast / observer
    // / poll all tick at once, so no settle window is needed); DND keeps the coalescing settle.
    private val vibrationDecider = ModeCardDecider(instantOff = true)
    private val muteDecider = ModeCardDecider(instantOff = true)
    private val dndDecider = ModeCardDecider()
    private val nfcDecider = ModeCardDecider(instantOff = true)

    fun start() {
        if (job != null) return
        val monitorReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                runCatchingLogged(TAG, "mode-card broadcast failed") { tick() }
            }
        }
        val filter = IntentFilter().apply {
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_CHANGED)
            addAction(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
        }
        runCatchingLogged(TAG, "register mode-card receiver failed") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(monitorReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(monitorReceiver, filter)
            }
            receiver = monitorReceiver
        }
        // Several OEM skins (Nothing OS included) drop or delay RINGER_MODE_CHANGED for third-party
        // receivers, which left the vibration card on screen until the next poll corrected it. The
        // ringer mode is also persisted in Settings.Global (mode_ringer), whose observer fires at
        // once on every skin — tick from there too (v1.22 bug report: card did not flip to OFF).
        runCatchingLogged(TAG, "register mode-card observer failed") {
            ringerObserver = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    runCatchingLogged(TAG, "mode-card observer tick failed") { tick() }
                }
            }
            context.contentResolver.registerContentObserver(
                android.provider.Settings.Global.getUriFor("mode_ringer"),
                false,
                ringerObserver!!
            )
        }
        job = scope.launch {
            var round = 0
            while (isActive) {
                // NFC gets the fast 1 s poll (its state change does not broadcast reliably to
                // third-party apps); the ringer/DND modes keep the 5 s cadence — their broadcasts
                // (and the ringer ContentObserver) already make them instant.
                val modeTick = round % NFC_POLL_EVERY == 0
                runCatchingLogged(TAG, "mode-card poll failed") {
                    val settings = settingsProvider()
                    if (settings == null || settings == SmartIslandSettings.Default) return@runCatchingLogged
                    reconcileNfc(readNfcEnabled(), settings)
                    if (modeTick) {
                        reconcileVibration(readRingerMode(), settings)
                        reconcileMute(readRingerMode(), settings)
                        reconcileDnd(readDndMode(), settings)
                    }
                }
                round++
                delay(NFC_POLL_MS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        receiver?.let { r -> runCatchingLogged(TAG, "unregister mode-card receiver failed") { context.unregisterReceiver(r) } }
        receiver = null
        ringerObserver?.let { o -> runCatchingLogged(TAG, "unregister mode-card observer failed") { context.contentResolver.unregisterContentObserver(o) } }
        ringerObserver = null
        vibrationDecider.reset()
        muteDecider.reset()
        dndDecider.reset()
        nfcDecider.reset()
        repository.removeNotification(KEY_VIBRATION)
        repository.removeNotification(KEY_MUTE)
        repository.removeNotification(KEY_DND)
        repository.removeNotification(KEY_NFC)
    }

    /** Broadcast/observer tick: reconciles every card (the broadcast tells us which, the read confirms). */
    internal fun tick() {
        tickModes()
        val settings = settingsProvider()
        if (settings == null || settings == SmartIslandSettings.Default) return
        reconcileNfc(readNfcEnabled(), settings)
    }

    /** Reconciles the ringer/DND cards (the 5 s mode cadence; NFC polls on its own faster one). */
    private fun tickModes() {
        val settings = settingsProvider()
        // DataStore has not delivered the real settings yet (async load): deciding anything now
        // would act on the unloaded default. The next tick decides (BluetoothConnectionMonitor's rule).
        if (settings == null || settings == SmartIslandSettings.Default) return
        reconcileVibration(readRingerMode(), settings)
        reconcileMute(readRingerMode(), settings)
        reconcileDnd(readDndMode(), settings)
    }

    private fun readRingerMode(): Int =
        (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.ringerMode
            ?: ModeCardRules.RINGER_NORMAL

    private fun readDndMode(): ModeStatus =
        runCatching { DndModeReader.read(context) }.getOrDefault(ModeStatus.Off)

    private fun reconcileVibration(ringerMode: Int, settings: SmartIslandSettings) {
        val active = ModeCardRules.vibrationActive(ringerMode)
        val cardShown = repository.notifications.value.any { it.key == KEY_VIBRATION }
        if (!settings.enabled || !settings.isEventEnabled(IslandEvent.VIBRATION.id)) {
            // The event is switched off (island or its own toggle): no card, whatever the ringer says.
            vibrationDecider.reset()
            if (cardShown) repository.removeNotification(KEY_VIBRATION)
            return
        }
        when (vibrationDecider.decide(active, cardShown)) {
            ModeCardAction.Post -> postVibrationCard()
            ModeCardAction.Remove -> repository.removeNotification(KEY_VIBRATION)
            ModeCardAction.Keep -> Unit
        }
    }

    private fun reconcileDnd(mode: ModeStatus, settings: SmartIslandSettings) {
        val active = mode.active && ModeCardRules.dndActive(mode.filter)
        val cardShown = repository.notifications.value.any { it.key == KEY_DND }
        if (!settings.enabled || !settings.isEventEnabled(IslandEvent.DND.id)) {
            dndDecider.reset()
            if (cardShown) repository.removeNotification(KEY_DND)
            return
        }
        when (dndDecider.decide(active, cardShown)) {
            ModeCardAction.Post -> postDndCard(mode)
            ModeCardAction.Remove -> repository.removeNotification(KEY_DND)
            ModeCardAction.Keep -> {
                // Still on, but the mode itself may have changed (DND -> Total silence): refresh the card.
                if (active) {
                    val existing = repository.notifications.value.find { it.key == KEY_DND }
                    if (existing != null && existing.title != cardTitleFor(mode)) postDndCard(mode)
                }
            }
        }
    }

    private fun readNfcEnabled(): Boolean =
        runCatching { NfcAdapter.getDefaultAdapter(context)?.isEnabled == true }.getOrDefault(false)

    private fun reconcileNfc(enabled: Boolean, settings: SmartIslandSettings) {
        val active = ModeCardRules.nfcActive(enabled)
        val cardShown = repository.notifications.value.any { it.key == KEY_NFC }
        if (!settings.enabled || !settings.isEventEnabled(IslandEvent.NFC.id)) {
            // The event is switched off (island or its own toggle): no card, whatever the adapter says.
            nfcDecider.reset()
            if (cardShown) repository.removeNotification(KEY_NFC)
            return
        }
        when (nfcDecider.decide(active, cardShown)) {
            ModeCardAction.Post -> postNfcCard()
            ModeCardAction.Remove -> repository.removeNotification(KEY_NFC)
            ModeCardAction.Keep -> Unit
        }
    }

    private fun postNfcCard() {
        repository.postNotification(
            IslandNotification(
                key = KEY_NFC,
                packageName = "com.android.systemui",
                appName = "NFC",
                title = "NFC",
                text = "NFC is on",
                category = ModeCardRules.CATEGORY_NFC,
                mode = IslandMode.Bluetooth,
                timeMillis = System.currentTimeMillis()
            ),
            autoExpand = false
        )
    }

    private fun reconcileMute(ringerMode: Int, settings: SmartIslandSettings) {
        val active = ModeCardRules.muteActive(ringerMode)
        val cardShown = repository.notifications.value.any { it.key == KEY_MUTE }
        if (!settings.enabled || !settings.isEventEnabled(IslandEvent.MUTE.id)) {
            // The event is switched off (island or its own toggle): no card, whatever the ringer says.
            muteDecider.reset()
            if (cardShown) repository.removeNotification(KEY_MUTE)
            return
        }
        when (muteDecider.decide(active, cardShown)) {
            ModeCardAction.Post -> postMuteCard()
            ModeCardAction.Remove -> repository.removeNotification(KEY_MUTE)
            ModeCardAction.Keep -> Unit
        }
    }

    private fun postMuteCard() {
        repository.postNotification(
            IslandNotification(
                key = KEY_MUTE,
                packageName = "com.android.systemui",
                appName = "Sound",
                title = "Mute",
                text = "Silent mode",
                category = ModeCardRules.CATEGORY_MUTE,
                mode = IslandMode.Bluetooth,
                timeMillis = System.currentTimeMillis()
            ),
            autoExpand = false
        )
    }

    private fun postVibrationCard() {
        repository.postNotification(
            IslandNotification(
                key = KEY_VIBRATION,
                packageName = "com.android.systemui",
                appName = "Sound",
                title = "Vibration",
                text = "Vibrate mode",
                category = ModeCardRules.CATEGORY_VIBRATION,
                mode = IslandMode.Bluetooth,
                timeMillis = System.currentTimeMillis()
            ),
            autoExpand = false
        )
    }

    private fun postDndCard(mode: ModeStatus) {
        val title = cardTitleFor(mode)
        repository.postNotification(
            IslandNotification(
                key = KEY_DND,
                packageName = "com.android.systemui",
                appName = "Sound",
                title = title,
                text = DndModes.detail(mode),
                category = ModeCardRules.CATEGORY_DND,
                mode = IslandMode.Bluetooth,
                timeMillis = System.currentTimeMillis()
            ),
            autoExpand = false
        )
    }

    private fun cardTitleFor(mode: ModeStatus): String =
        if (mode.filter == DndModes.FILTER_UNKNOWN) {
            mode.name.ifBlank { "Do Not Disturb" }
        } else {
            ModeCardRules.dndLabel(mode.filter)
        }

    internal companion object {
        private const val TAG = "ModeCardMonitor"
        private const val MODE_POLL_MS = 5_000L

        /** The NFC check runs every tick of the 1 s loop (NFC toggles have no reliable broadcast). */
        private const val NFC_POLL_MS = 1_000L

        /** How many NFC ticks pass before the ringer/DND modes get their (5 s) poll pass. */
        private const val NFC_POLL_EVERY = 5

        /** The vibration mode card's repository key — a state card, exempt from idle put-aways. */
        const val KEY_VIBRATION = "system_vibration"

        /** The Do Not Disturb mode card's repository key — a state card, exempt from idle put-aways. */
        const val KEY_DND = "system_dnd"

        /** The NFC card's repository key — a state card, exempt from idle put-aways. */
        const val KEY_NFC = "system_nfc"

        /** The mute card's repository key — a state card, exempt from idle put-aways. */
        const val KEY_MUTE = "system_mute"
    }
}
