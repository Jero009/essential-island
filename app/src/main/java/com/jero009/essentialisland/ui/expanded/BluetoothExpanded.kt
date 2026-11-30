/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.expanded

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.VpnKeyOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import com.jero009.essentialisland.ui.IslandText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jero009.essentialisland.R
import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.model.IslandNotification
import com.jero009.essentialisland.ui.components.BatteryGlyphBar
import com.jero009.essentialisland.ui.components.BatteryGlyphStripRules
import com.jero009.essentialisland.ui.components.DeviceBatteryLevel
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.jero009.essentialisland.util.EarbudsStateStore
import com.jero009.essentialisland.util.NothingAnc
import com.jero009.essentialisland.util.NothingAncClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BluetoothExpanded(
    notification: IslandNotification?,
    bottomPadding: Dp,
    onCollapse: () -> Unit,
    settings: SmartIslandSettings = SmartIslandSettings.Default
) {
    val deviceName = notification?.title?.ifBlank { null } ?: "Bluetooth Device"
    val statusText = notification?.text?.ifBlank { null } ?: "Connected"

    val batteryLevel = remember(notification?.text, notification?.progress) {
        DeviceBatteryLevel.resolve(notification?.progress ?: 0, notification?.progressMax ?: 0, notification?.text)
    }

    // Wi-Fi / VPN "disconnected" reuse this card with a warning accent, a red or amber status dot and no battery chip.
    val lost = isConnectionLost(notification?.category)
    val accent = connectivityAccent(notification?.category, LocalIslandPalette.current.text)
    val batteryColor = if ((batteryLevel ?: 100) <= 20) LocalIslandPalette.current.danger else LocalIslandPalette.current.text

    // ANC on/off (Nothing / CMF audio only): reads the live mode over the vendor RFCOMM channel on open,
    // toggles ANC <-> Off on tap. Hidden entirely for unsupported devices.
    val ancSupported = (notification?.category == "bt_earbuds" || notification?.category == "bt_headphones") &&
        NothingAnc.isSupportedDevice(deviceName)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Rows appearing while the card is on screen grow the measured height under the expanded shell and
    // freeze the expand morph (v1.12.0 regression), so the visible row set locks at the first shown frame.
    // This composable is PRE-COMPOSED while the island is collapsed (IslandCardHost's PrewarmedCard
    // measures it before the tap), so while it is NOT drawn it follows the earbuds-state store: whatever
    // the pill-time pre-warm read (BluetoothConnectionMonitor) learns lands in the session before the
    // first visible frame — the first load is complete. The old one-shot read raced that pre-warm
    // (EarbudsStateStore.refresh returned the stale cold snapshot to the second caller) and left the
    // session blank forever, because nothing re-read after the data arrived.
    val storedAtCompose = remember(deviceName) { EarbudsStateStore.snapshot(deviceName) }
    var ancMode by remember(deviceName) { mutableStateOf(storedAtCompose?.ancMode) }
    var ancBusy by remember { mutableStateOf(false) }
    var eqPreset by remember(deviceName) { mutableStateOf(storedAtCompose?.eqPreset) }
    var eqBusy by remember { mutableStateOf(false) }
    var inEarOn by remember(deviceName) { mutableStateOf(storedAtCompose?.inEarOn) }
    var inEarBusy by remember { mutableStateOf(false) }
    val cardShown = com.jero009.essentialisland.ui.LocalCardShown.current

    // One RFCOMM session answers every initial read: opening two sockets to the same earbuds at once is flaky.
    LaunchedEffect(deviceName, ancSupported, cardShown) {
        if (!ancSupported) return@LaunchedEffect
        if (cardShown) {
            // The card is on screen: re-read the live state (the firmware may have changed since the
            // card appeared) and update the SHOWN rows' values in place. Rows the session does not
            // show stay off until the next expansion — never a mid-shown layout change.
            val read = EarbudsStateStore.refreshFromDevice(context, deviceName) ?: return@LaunchedEffect
            val session = EarbudsStateStore.rowsVisibleWhileShown(
                EarbudsStateStore.Snapshot(ancMode, eqPreset, inEarOn),
                read
            ) ?: return@LaunchedEffect
            ancMode = session.ancMode
            eqPreset = session.eqPreset
            inEarOn = session.inEarOn
        } else {
            // Not drawn (pre-composed for its height, or a neighbour probe's throw-away copy): follow
            // the store so the first frame the user sees carries every row. An unplaced card draws
            // nothing, so adopting state here changes no live layout.
            EarbudsStateStore.states.collect { states ->
                states[deviceName]?.let { snap ->
                    ancMode = snap.ancMode
                    eqPreset = snap.eqPreset
                    inEarOn = snap.inEarOn
                }
            }
        }
    }

    /**
     * Writes one ANC mode (1-3 levels, 4 adaptive, 5 off, 7 transparency) and then re-reads the live
     * state: the firmware acks writes it sometimes ignores, so the panel shows reality, never the
     * requested value. Null reply (socket or read failed) keeps the previous state.
     */
    fun applyAnc(target: Int) {
        if (ancBusy) return
        scope.launch {
            ancBusy = true
            val newMode = withContext(Dispatchers.IO) {
                val device = NothingAnc.findConnectedDevice(context, deviceName) ?: return@withContext null
                val client = NothingAncClient(device)
                try {
                    if (!client.connect()) return@withContext null
                    if (!client.writeAnc(target)) return@withContext null
                    client.readAnc()?.let { NothingAnc.modeFromPayload(it, 0x401E) } ?: target
                } finally {
                    client.close()
                }
            }
            if (newMode != null) {
                ancMode = newMode
                EarbudsStateStore.put(deviceName, EarbudsStateStore.Snapshot(ancMode, eqPreset, inEarOn))
            }
            ancBusy = false
        }
    }

    /** The panel is the only ANC surface: hidden until the device answers the mode read (same rule as EQ). */
    val ancPanelLive = ancSupported && ancMode != null

    fun cycleEq() {
        if (eqBusy) return
        val current = eqPreset ?: return
        val target = NothingAnc.nextEqPreset(deviceName, current)
        val cmf = NothingAnc.isCmfDevice(deviceName)
        scope.launch {
            eqBusy = true
            val updated = withContext(Dispatchers.IO) {
                val device = NothingAnc.findConnectedDevice(context, deviceName) ?: return@withContext null
                val client = NothingAncClient(device)
                try {
                    if (!client.connect() || !client.writeEqPreset(target, cmf)) return@withContext null
                    // Show what the earbuds actually switched to: firmware acks writes it then ignores
                    // (spatial audio excludes non-flat presets).
                    client.readEqPreset(cmf)?.let { NothingAnc.presetFromPayload(it) } ?: target
                } finally {
                    client.close()
                }
            }
            if (updated != null) {
                eqPreset = updated
                EarbudsStateStore.put(deviceName, EarbudsStateStore.Snapshot(ancMode, eqPreset, inEarOn))
            }
            eqBusy = false
        }
    }

    fun toggleInEar() {
        if (inEarBusy) return
        val target = !(inEarOn ?: return)
        scope.launch {
            inEarBusy = true
            val updated = withContext(Dispatchers.IO) {
                val device = NothingAnc.findConnectedDevice(context, deviceName) ?: return@withContext null
                val client = NothingAncClient(device)
                try {
                    if (!client.connect() || !client.writeInEar(target)) return@withContext null
                    client.readInEar()?.let { NothingAnc.inEarFromPayload(it) } ?: target
                } finally {
                    client.close()
                }
            }
            if (updated != null) {
                inEarOn = updated
                EarbudsStateStore.put(deviceName, EarbudsStateStore.Snapshot(ancMode, eqPreset, inEarOn))
            }
            inEarBusy = false
        }
    }

    val eqLabel = when {
        eqBusy -> "…"
        else -> eqPreset?.let { NothingAnc.eqLabel(deviceName, it) } ?: "EQ"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = bottomPadding)
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, top = 14.dp, end = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            // The shared expanded-card icon grammar: a 44 dp neutral circle, glyph carries the semantics.
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LocalIslandPalette.current.tint(0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = connectivityLeadingIcon(notification?.category),
                    contentDescription = "Connection",
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column {
                Text(
                    text = deviceName,
                    color = LocalIslandPalette.current.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (lost) accent else LocalIslandPalette.current.success)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (settings.showBluetoothBattery && batteryLevel != null && !lost) "Connected" else statusText,
                            color = if (lost) accent else LocalIslandPalette.current.success,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (!lost && settings.showBluetoothBattery && batteryLevel != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(batteryColor.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            // The device's battery as the same segmented glyph strip the phone's
                            // battery uses, at chip size: leading-edge fill, red while the device
                            // is low. No level reported: the chip is not composed at all.
                            BatteryGlyphBar(
                                progress = (batteryLevel / 100f).coerceIn(0f, 1f),
                                isLow = BatteryGlyphStripRules.isLow(batteryLevel.toFloat()),
                                isLight = LocalIslandPalette.current.isLight,
                                width = 18.dp,
                                height = 4.dp
                            )
                            Text(
                                text = "$batteryLevel%",
                                color = batteryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Wi-Fi and VPN events reuse this card. Wi-Fi has no picture on the right; VPN shows a globe; only Bluetooth has earbuds.
        when (notification?.category) {
            // Wi-Fi: signal arcs that count 1 - 2 - 3 - 2 and round again; lost: the same glyph slashed, standing still.
            "wifi" -> {
                Spacer(Modifier.width(8.dp))
                WifiSignalBox(accent = LocalIslandPalette.current.text)
                return@Row
            }
            "wifi_disconnected" -> {
                Spacer(Modifier.width(8.dp))
                WifiSignalBox(accent = accent, lost = true)
                return@Row
            }
            "vpn" -> {
                Spacer(Modifier.width(8.dp))
                VpnGlobeBox(accent = LocalIslandPalette.current.text)
                return@Row
            }
            // Disconnected VPN: the same globe with a slash through it, in red.
            "vpn_disconnected" -> {
                Spacer(Modifier.width(8.dp))
                VpnGlobeBox(accent = accent, slashed = true)
                return@Row
            }
            // USB and wired headphones: one icon tile on the right, red when unplugged.
            "usb_connected", "usb_disconnected", "headphones_connected", "headphones_disconnected" -> {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    SlashableIcon(
                        imageVector = connectivityIcon(notification?.category),
                        tint = accent,
                        slashed = isUnpluggedWired(notification?.category),
                        modifier = Modifier.size(24.dp)
                    )
                }
                return@Row
            }
        }
        Spacer(Modifier.width(8.dp))

        if (settings.showBluetoothBattery && batteryLevel != null) {
            var showBatterySide by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(3000L)
                    showBatterySide = !showBatterySide
                }
            }

            AnimatedContent(
                targetState = showBatterySide,
                transitionSpec = {
                    (fadeIn(animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f)) +
                            scaleIn(initialScale = 0.8f, animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f)))
                        .togetherWith(
                            fadeOut(animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f)) +
                                    scaleOut(targetScale = 0.8f, animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f))
                        )
                },
                label = "BluetoothExpandedSwitch"
            ) { isBatteryState ->
                if (isBatteryState) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(batteryColor.copy(alpha = 0.12f))
                            .border(1.dp, batteryColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            BatteryGlyphBar(
                                progress = (batteryLevel / 100f).coerceIn(0f, 1f),
                                isLow = BatteryGlyphStripRules.isLow(batteryLevel.toFloat()),
                                isLight = LocalIslandPalette.current.isLight,
                                width = 20.dp,
                                height = 4.dp
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "$batteryLevel%",
                                color = batteryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(LocalIslandPalette.current.tint(0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (notification?.category == "bt_earbuds") com.jero009.essentialisland.ui.EarbudsGlyph else Icons.Rounded.Headphones,
                            contentDescription = "Earbuds",
                            tint = LocalIslandPalette.current.text,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        } else {
            Image(
                painter = painterResource(id = R.drawable.ic_bluetooth_device),
                contentDescription = "Bluetooth Device Image",
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
    }

        // Noise Cancellation panel (Nothing X layout): title + live state line, three mode circles, and the
        // level segments while an ANC mode is active. Hidden until the device answers the ANC mode read.
        if (ancPanelLive) {
            val ancActive = NothingAnc.isAncActive(ancMode)
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp)
            ) {
                Text(
                    text = "Noise Cancellation",
                    color = LocalIslandPalette.current.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (ancBusy) "…" else NothingAnc.ancStateLabel(ancMode) ?: "…",
                    color = LocalIslandPalette.current.text.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    NothingAnc.ancModes.forEach { (value, label) ->
                        val selected = ancMode == value
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) LocalIslandPalette.current.text
                                        else LocalIslandPalette.current.tint(0.12f)
                                    )
                                    .clickable { applyAnc(value) },
                                contentAlignment = Alignment.Center
                            ) {
                                AncModeGlyph(
                                    mode = value,
                                    tint = if (selected) LocalIslandPalette.current.surface
                                    else LocalIslandPalette.current.text,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = label,
                                color = LocalIslandPalette.current.text.copy(alpha = if (selected) 1f else 0.5f),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (ancActive) {
                    Spacer(Modifier.height(18.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        NothingAnc.ancLevels.forEach { (value, label) ->
                            val selected = ancMode == value
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(
                                            if (selected) LocalIslandPalette.current.text
                                            else LocalIslandPalette.current.tint(0.12f)
                                        )
                                        .clickable { applyAnc(value) }
                                )
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    text = label,
                                    color = LocalIslandPalette.current.text.copy(alpha = if (selected) 1f else 0.5f),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // EQ row: the chip cycles through the family's presets; shown once the earbuds answered the preset read.
        if (eqPreset != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Equalizer",
                    color = LocalIslandPalette.current.text.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LocalIslandPalette.current.tint(0.12f))
                        .clickable { cycleEq() }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = eqLabel,
                        color = LocalIslandPalette.current.text.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // In-ear detection row: on/off chip inverted while on. Hidden when the model reports no such feature.
        if (inEarOn != null) {
            val inEarActive = inEarOn == true
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "In-ear detection",
                    color = LocalIslandPalette.current.text.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (inEarActive) LocalIslandPalette.current.text else LocalIslandPalette.current.tint(0.12f))
                        .clickable { toggleInEar() }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (inEarBusy) "…" else if (inEarActive) "On" else "Off",
                        color = if (inEarActive) Color(0xFF111111) else LocalIslandPalette.current.text.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** Icon for the Bluetooth-style island card; Wi-Fi and VPN events reuse this card with a category. */
internal fun connectivityIcon(category: String?): androidx.compose.ui.graphics.vector.ImageVector = when (category) {
    "wifi" -> Icons.Rounded.Wifi
    "vpn" -> Icons.Rounded.VpnKey
    "wifi_disconnected" -> Icons.Rounded.WifiOff
    "vpn_disconnected" -> Icons.Rounded.VpnKeyOff
    "usb_connected" -> Icons.Rounded.Usb
    "usb_disconnected" -> Icons.Rounded.Usb
    "headphones_connected" -> Icons.Rounded.Headphones
    "headphones_disconnected" -> Icons.Rounded.Headphones
    "bt_earbuds" -> com.jero009.essentialisland.ui.EarbudsGlyph
    "bt_headphones" -> Icons.Rounded.Headphones
    "vibration" -> Icons.Rounded.Vibration
    "dnd" -> Icons.Rounded.DoNotDisturbOn
    else -> Icons.Rounded.BluetoothConnected
}

/**
 * Icon for the left glyph (the circle): a lost Wi-Fi keeps the plain Wi-Fi icon there, in red; the slash is on the
 * right-hand glyph. Everything else uses [connectivityIcon].
 */
internal fun connectivityLeadingIcon(category: String?): androidx.compose.ui.graphics.vector.ImageVector =
    if (category == "wifi_disconnected") Icons.Rounded.Wifi else connectivityIcon(category)

internal fun isConnectionLost(category: String?): Boolean =
    category == "wifi_disconnected" || category == "vpn_disconnected" ||
        category == "usb_disconnected" || category == "headphones_disconnected"

/** True for the USB and wired headphone cards, which reuse this card with a plain icon. */
internal fun isWiredCategory(category: String?): Boolean =
    category == "usb_connected" || category == "usb_disconnected" ||
        category == "headphones_connected" || category == "headphones_disconnected"

/**
 * The colour of a Wi-Fi / VPN / Bluetooth card: the Bluetooth colour from the settings for the connected cards, full-
 * strength red (the same red the Bluetooth card uses for a low battery) for a lost Wi-Fi or VPN.
 */
internal fun connectivityAccent(category: String?, ink: Color): Color = when (category) {
    // Nothing: every connectivity accent collapses to ink — only a lost connection keeps red.
    "usb_connected", "usb_disconnected" -> ink
    "headphones_connected", "headphones_disconnected" -> ink
    else -> if (isConnectionLost(category)) CONNECTION_LOST_RED else ink
}

/** USB and headphones are drawn as the plain icon with a slash through it when unplugged. */
internal fun isUnpluggedWired(category: String?): Boolean =
    category == "usb_disconnected" || category == "headphones_disconnected"

/** An icon with an optional slash from top left to bottom right, with a thin dark gap either side (same look as the VPN globe). */
@androidx.compose.runtime.Composable
internal fun SlashableIcon(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    slashed: Boolean,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(imageVector = imageVector, contentDescription = contentDescription, tint = tint, modifier = Modifier.fillMaxSize())
        if (slashed) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val from = androidx.compose.ui.geometry.Offset(size.width * 0.19f, size.height * 0.19f)
                val to = androidx.compose.ui.geometry.Offset(size.width * 0.81f, size.height * 0.81f)
                drawLine(Color.Black.copy(alpha = 0.55f), from, to, strokeWidth = size.width * 0.19f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(tint, from, to, strokeWidth = size.width * 0.085f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
    }
}

internal val CONNECTION_LOST_RED = Color(0xFFD71921)

/**
 * The three Nothing X ANC mode glyphs, drawn on canvas so they match the reference exactly:
 * Noise Cancellation = ring + centre dot, Transparency = dotted ring + centre dot,
 * Off = ring with a top-right gap cut by a diagonal slash.
 */
@androidx.compose.runtime.Composable
internal fun AncModeGlyph(mode: Int, tint: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val stroke = size.width * 0.08f
        val radius = size.minDimension / 2f - stroke
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        when (mode) {
            NothingAnc.MODE_TRANSPARENCY -> {
                // Dotted ring: small dots around the circle, plus the centre dot.
                val dots = 9
                val dotRadius = stroke / 1.6f
                repeat(dots) { index ->
                    val angle = Math.toRadians((index * 360.0 / dots) - 90.0)
                    val position = center + androidx.compose.ui.geometry.Offset(
                        (radius * kotlin.math.cos(angle)).toFloat(),
                        (radius * kotlin.math.sin(angle)).toFloat()
                    )
                    drawCircle(tint, radius = dotRadius, center = position)
                }
                drawCircle(tint, radius = stroke * 1.4f, center = center)
            }
            NothingAnc.MODE_OFF -> {
                // Ring with a gap where the slash crosses it, then the diagonal slash.
                val gapStart = -80f
                drawArc(
                    color = tint,
                    startAngle = gapStart + 46f,
                    sweepAngle = 360f - 46f,
                    useCenter = false,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
                val inset = radius * 0.52f
                drawLine(
                    tint,
                    androidx.compose.ui.geometry.Offset(center.x + inset, center.y - inset),
                    androidx.compose.ui.geometry.Offset(center.x - inset, center.y + inset),
                    strokeWidth = stroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
            else -> {
                // Noise Cancellation: plain ring with a centre dot.
                drawCircle(
                    tint,
                    radius = radius,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
                drawCircle(tint, radius = stroke * 1.4f, center = center)
            }
        }
    }
}
