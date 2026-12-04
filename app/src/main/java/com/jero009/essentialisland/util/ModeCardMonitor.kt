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
    private val dndDecider = ModeCardDecider()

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
            while (isActive) {
                runCatchingLogged(TAG, "mode-card poll failed") { tick() }
                delay(POLL_MS)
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
        dndDecider.reset()
        repository.removeNotification(KEY_VIBRATION)
        repository.removeNotification(KEY_DND)
    }

    /** Reads both modes and reconciles the two cards. */
    internal fun tick() {
        val settings = settingsProvider()
        // DataStore has not delivered the real settings yet (async load): deciding anything now
        // would act on the unloaded default. The next tick decides (BluetoothConnectionMonitor's rule).
        if (settings == null || settings == SmartIslandSettings.Default) return
        reconcileVibration(readRingerMode(), settings)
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
        private const val POLL_MS = 5_000L

        /** The vibration mode card's repository key — a state card, exempt from idle put-aways. */
        const val KEY_VIBRATION = "system_vibration"

        /** The Do Not Disturb mode card's repository key — a state card, exempt from idle put-aways. */
        const val KEY_DND = "system_dnd"
    }
}
