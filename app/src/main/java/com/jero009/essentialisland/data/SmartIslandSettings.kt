/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.data

import com.jero009.essentialisland.util.CustomFonts
import com.jero009.essentialisland.util.AnimationSpeed
import com.jero009.essentialisland.util.MergeStyle
import com.jero009.essentialisland.util.GestureSensitivity
import com.jero009.essentialisland.util.HapticStrength
import com.jero009.essentialisland.util.IslandTimings
import org.json.JSONArray
import org.json.JSONObject

data class SmartIslandSettings(
    val enabled: Boolean = false,
    val width: Float = 114f,
    val height: Float = 34f,
    val xOffset: Float = 0f,
    val yOffset: Float = 10f,
    val cornerRadius: Float = 20f,
    val opacity: Float = 1f,
    val pillColor: Long = 0xFF000000L,
    // Monochrome defaults (Jernej, 2026-12): the island carries no colour until it is set explicitly.
    val batteryColor: Long = DEFAULT_CARD_COLOR,
    val notificationDotColor: Long = 0xFFF2F2F2L,
    val musicVisualizerColor: Long = 0xFFE5E5E5L,
    val hotspotColor: Long = DEFAULT_CARD_COLOR,
    val callColor: Long = DEFAULT_CARD_COLOR,
    val liveActivityColor: Long = 0xFFE5E5E5L,
    val transferColor: Long = 0xFFE5E5E5L,
    val navigationColor: Long = DEFAULT_CARD_COLOR,
    val bluetoothColor: Long = DEFAULT_CARD_COLOR,
    val flashlightColor: Long = DEFAULT_CARD_COLOR,
    val screenRecordingColor: Long = DEFAULT_CARD_COLOR,
    val timerColor: Long = 0xFFE5E5E5L,
    val stopwatchColor: Long = 0xFFE5E5E5L,
    val enableAppShortcuts: Boolean = true,
    /** Pinned quick-launch apps, in the order the island grid shows them. */
    val shortcutPackages: List<String> = emptyList(),
    val showRecentApps: Boolean = false,
    /** The Utilities page layout, in the form [com.jero009.essentialisland.model.UtilityLayout] saves it. */
    val utilityLayout: String = "",
    /** The calculator app the Calculator utility opens; blank until it is chosen the first time it is tapped. */
    val utilityCalculatorPackage: String = "",
    /** Open that calculator in a floating window (when the floating window is on in the gesture settings). */
    val utilityCalculatorFloating: Boolean = true,
    val welcomeDialogShown: Boolean = false,
    val showOnLockScreen: Boolean = false,
    /**
     * Live cards (music, navigation, timers, recordings, downloads, live activities) of the app that is in the
     * foreground.
     */
    val showLiveEventsInForeground: Boolean = false,
    val lockScreenPrivacy: String = "AppIconOnly",
    val showNotificationActions: Boolean = true,
    val hideFromNotificationShade: Boolean = true,
    /**
     * Keep a silent "ghost" copy of island-only notifications in the system shade: the panel still
     * shows them, but the system never actively displays them (no heads-up, sound or vibration).
     * When off, suppressing an island-only notification leaves no trace, exactly as before.
     */
    val keepSilentCopyInShade: Boolean = true,
    /**
     * Master switch for the island's call cards (system call notifications and the VoIP path).
     * Default OFF: the phone's own in-call UI handles calls, and the island card interfered with
     * it. When off, calls never produce a card and a live one is removed the moment this flips off.
     */
    val callCardEnabled: Boolean = false,
    /**
     * Glyph Matrix (Nothing Phone (4a) Pro rear 13x13) — the Essential Notifications rules
     * engine. Default OFF: hardware-gated (no-op on non-Nothing devices), lights the phone's
     * back at night, and pushes frames that interact with the user's own toy queue — opting
     * in is a deliberate act (same discipline as [callCardEnabled]). When off, zero SDK calls
     * are made and the island notification pipeline behaves exactly as before.
     */
    val glyphMatrixEnabled: Boolean = false,
    /** 0-100 UI setting, mapped to 40-255 raw brightness with a floor so a flash is never invisible. */
    val glyphBrightness: Int = 60,
    /** How long one rule-glyph flash blinks on the matrix. */
    val glyphFlashSeconds: Float = 1.5f,
    /** How long after the last flash the SDK connection is released (matrix fully dark). */
    /** Serialized rules list — parse via [GlyphNotificationRulesCodec.parseRules]; never throws. */
    val glyphNotificationRulesJson: String = "[]",
    /** Serialized user-drawn glyphs ([GlyphCustomGlyphs.parse]); never throws. */
    val customGlyphsJson: String = "[]",
    /**
     * The Nothing-spec accent roles, user-changeable hex strings ("#RRGGBB"). Defaults are the
     * spec values; parsing falls back per-field (see ui/theme/AccentRoles.parseHex). Signal = red
     * (alarm), data = yellow (data encoding), positive/goal = the data encodings, error = the
     * separate semantic print red.
     */
    val accentSignalColor: String = com.jero009.essentialisland.ui.theme.NothingSpec.SIGNAL_DEFAULT_HEX,
    val accentDataColor: String = com.jero009.essentialisland.ui.theme.NothingSpec.DATA_DEFAULT_HEX,
    val accentPositiveColor: String = com.jero009.essentialisland.ui.theme.NothingSpec.POSITIVE_DEFAULT_HEX,
    val accentGoalColor: String = com.jero009.essentialisland.ui.theme.NothingSpec.GOAL_DEFAULT_HEX,
    val accentErrorColor: String = com.jero009.essentialisland.ui.theme.NothingSpec.ERROR_DEFAULT_HEX,
    val liveActivitiesEnabled: Boolean = true,
    val navigationEnabled: Boolean = true,
    val disabledNotificationPackages: Set<String> = emptySet(),
    // Apps whose notifications stay in the system shade even when Mirror Only is on.
    // Needed for Nothing OS Essential notifications (Glyph): the Glyph stays lit only while
    // the notification exists, so cancelling it kills the Glyph.
    val keepNotificationShadePackages: Set<String> = emptySet(),
    val disabledSoundPackages: Set<String> = emptySet(),
    val disabledEvents: Set<String> = emptySet(),
    val hideWhenIdle: Boolean = false,
    val autoHidePill: Boolean = false,
    val autoHideTimeoutSeconds: Int = 5,
    val showInLandscape: Boolean = true,
    /**
     * With showInLandscape off, the idle pill/cutout stays hidden in landscape, but notification
     * cards still surface: a card arriving in landscape makes the island view visible, and it hides
     * again once no card is left. Off = the pre-toggle behavior (landscape hides everything).
     */
    val showNotificationCardsInLandscape: Boolean = true,
    val autoExpandOnNotification: Boolean = true,
    /** False: nothing opens the island by itself while the phone is locked (cards still show in the pill). */
    val autoExpandOnLockScreen: Boolean = true,
    /**
     * The media (music) card has its own blur and opacity; old saves and backups start from the shared values above.
     */
    val mediaBlurEnabled: Boolean = false,
    val mediaBlurRadius: Float = 24f,
    val mediaOpacity: Float = 1f,
    val deviceType: String = "AUTO",
    val allowNetworkChecks: Boolean = true,
    /** Show an estimated transfer card from device-wide network speed when no app notification exists. */
    val detectTransfersBySpeed: Boolean = true,
    val enableNotificationHistory: Boolean = false,
    val notificationHistoryRetentionHours: Int = 72,
    val showBluetoothBattery: Boolean = true,
    val enableNotificationCooldown: Boolean = false,
    val notificationCooldownDurationMinutes: Int = 3,
    val notificationCooldownThreshold: Int = 3,
    val notificationCooldownExcludedPackages: Set<String> = emptySet(),
    /** Ids of system events (battery, Wi-Fi, VPN, Bluetooth, flashlight) whose pop-ups the anti-spam cooldown may hold back. */
    val notificationCooldownSystemEvents: Set<String> = emptySet(),
    val developerModeEnabled: Boolean = false,
    val recordLogs: Boolean = false,
    /** What starts the Face ID unlock animation's tick: "face_only" (the system's face-unlock success) or "any" (any unlock). */
    val faceUnlockMode: String = "face_only",
    /** How the Face ID unlock animation looks: "square" (opens below the cutout) or "cutout" (stays on the cutout). */
    val faceIdStyle: String = "square_tick",
    /**
     * Whether the Face ID animation also plays when an app's lock prompt (the phone's app lock) scans the face. Read
     * from the system log, so it needs Shizuku.
     */
    val appFaceIdEnabled: Boolean = true,
    /** How the app Face ID animation looks: "square_tick" (expanded), "square" (mix) or "cutout". Independent of [faceIdStyle]. */
    val appFaceIdStyle: String = "square_tick",
    /** Whether a fingerprint unlock plays the fingerprint scan animation (lock screen and app prompts). */
    val fingerprintAnimationEnabled: Boolean = true,
    /** App theme: "system" (follow the phone), "light" or "dark". */
    val themeMode: String = "dark",
    /** App theme: take the colours from the phone's wallpaper (Material You, Android 12+). Off uses [accentColor]. */
    /** App theme: the accent colour (ARGB) the whole palette is built from when Material You is off. */
    val accentColor: Long = DEFAULT_ACCENT_COLOR,
    /** Look of the expanded island: "dark", "light", or "system" (follows the phone's light / dark setting). */
    /** Font of the island's text: one of [VALID_FONTS] ("serif" is the phone's serif font) or a custom font id (`custom:<file name>`). */
    val islandFont: String = FONT_GEIST,
    /** Mix fonts (see model/FontMix.kt): the island text uses up to three fonts, picked by the weight each piece of text asks for. */
    val fontMixEnabled: Boolean = true,
    /** Font for normal weight and lighter text; empty = the island font. A [VALID_FONTS] id or a custom font id. */
    val fontMixLight: String = "",
    /** Font for medium and semi-bold text; empty = the island font. */
    val fontMixRegular: String = "",
    /** Font for bold and heavier text; empty = the island font. */
    val fontMixMedium: String = "",
    val enableNotchMode: Boolean = false,
    /** Manual camera cutout area, for phones where the hardware detection fails. Used by the expanded island's close target. */
    val cameraCutoutManual: Boolean = false,
    /** Manual cutout centre, dp from the screen centre. */
    val cameraCutoutX: Float = 0f,
    /** Manual cutout top edge, dp from the top of the screen. */
    val cameraCutoutY: Float = 12f,
    val cameraCutoutWidth: Float = 40f,
    val cameraCutoutHeight: Float = 24f,
    val enableSwipeActions: Boolean = true,
    val swipeUpAction: String = "DismissCurrent",
    val swipeHoldUpAction: String = "DismissAll",
    val swipeLeftAction: String = "NextEvent",
    val swipeRightAction: String = "PreviousEvent",
    val swipeHorizontalCollapsedAction: String = "NextPrevious",
    val enablePillSwipeActions: Boolean = true,
    val pillSwipeUpAction: String = "DismissCurrent",
    val pillSwipeLeftAction: String = "NextEvent",
    val pillSwipeRightAction: String = "PreviousEvent",
    // Long press on the collapsed pill. One real action (hide / show the pill) or "None" to turn it off.
    val longPressAction: String = "TogglePill",
    val circlePosition: String = CIRCLE_POSITION_RIGHT,
    /**
     * Portrait collapsed cutout with content (a card on the pill): true keeps the idle cutout's size; false stretches
     * the pill to [contentPillWidthPercent] of its idle width when a card arrives and shrinks it back when the card
     * is put away.
     */
    val contentPillSameAsIdle: Boolean = false,
    val contentPillWidthPercent: Float = DEFAULT_CONTENT_PILL_PERCENT,
    /**
     * Landscape: the pill with a card on it against the pill that only carries the idle widgets (the landscape
     * width). On by default, so the pill the user tuned keeps its size.
     */
    val contentPillSameAsIdleLandscape: Boolean = true,
    /** Apps that switch the island totally off while they are in the foreground, per orientation (see model/IslandExemption). */
    val islandExemptApps: Set<String> = emptySet(),
    val islandExemptAppsLandscape: Set<String> = emptySet(),
    /** Portrait only: apps that keep the collapsed pill on screen but dead (no content, no popups, no touches) while in the foreground. */
    val islandExemptAppsStatic: Set<String> = emptySet(),
    val contentPillWidthPercentLandscape: Float = DEFAULT_CONTENT_PILL_PERCENT,
    val landscapeWidth: Float = 112f,
    val landscapeHeight: Float = 34f,
    val landscapeXOffset: Float = 0f,
    val landscapeYOffset: Float = 12f,
    val landscapeOpacity: Float = 1f,
    val landscapeCircleSize: Float = 26f,
    /** Landscape idle circle (camera cutout circle) opacity. 0 = invisible (it still takes taps); starts at 0. */
    val landscapeCircleOpacity: Float = 0f,
    val landscapeCircleEdgeInset: Float = 16f,
    val landscapeCircleYOffset: Float = 12f,
    val landscapeCirclePosition: String = LANDSCAPE_POSITION_AUTO,
    // Fine tuning of the idle landscape pill, added on top of the chosen position (camera / left / right / middle).
    val landscapeCircleXAdjust: Float = 0f,
    val landscapeCircleYAdjust: Float = 0f,
    // Where the collapsed landscape pill WITH content sits (camera / left / right / middle).
    // `landscapeXOffset` is the horizontal fine tuning added on top of that position.
    val landscapePillPosition: String = LANDSCAPE_POSITION_MIDDLE,
    val disabledEventsLandscape: Set<String> = emptySet(),
    /** Collapsed island with only static cards falls back to the idle cutout after this long. */
    val idleTimeoutMs: Int = IslandTimings.STATIC_IDLE_TIMEOUT_MS.toInt(),
    /** Low battery, battery saver and fully charged cards leave the island after this long. */
    val batteryWarningMs: Int = IslandTimings.BATTERY_WARNING_CARD_MS.toInt(),
    /** A fresh short event holds the primary cutout this long when a higher-priority card is live. */
    val popupMs: Int = IslandTimings.POPUP_MS.toInt(),
    /** The collapsed secondary round cutout merges into the primary cutout after this long. */
    val secondaryMergeMs: Int = IslandTimings.SECONDARY_IDLE_MS.toInt(),
    /** A download / upload card the app has not updated for this many minutes is dropped. 0 = never. */
    val transferExpiryMinutes: Int = DEFAULT_TRANSFER_EXPIRY_MINUTES,
    val animSpeedPortrait: String = AnimationSpeed.ID_SNAPPY,
    val animSpeedLandscape: String = AnimationSpeed.ID_SNAPPY,
    /** How the secondary round cutout merges into the primary one: "slide" or "bubble". */
    val mergeStyle: String = MergeStyle.ID_SLIDE,
    /** Same choice for landscape. Old backups and old installs start from the shared [mergeStyle] they had. */
    val mergeStyleLandscape: String = MergeStyle.ID_SLIDE,
    /** Keep showing cards while Do Not Disturb hides notifications from the shade. Sound stays muted. */
    val showDuringDnd: Boolean = false,
    val hapticStrength: String = HapticStrength.ID_NORMAL,
    /** Off hides the white pill (and its pull animation) and makes the Floating window swipe action do nothing. */
    val floatingWindowEnabled: Boolean = true,
    /** [com.jero009.essentialisland.model.FloatingWindowMode] id: Android's own freeform, or LMO Freeform. */
    val floatingWindowMode: String = com.jero009.essentialisland.model.FloatingWindowMode.ID_SYSTEM,
    val gestureSensitivity: String = GestureSensitivity.ID_NORMAL,
    // Deny sets: an app in no set gets the default. Sound uses disabledSoundPackages.
    /** Apps whose cards never open into the expanded card. */
    val noExpandPackages: Set<String> = emptySet(),
    /** Apps whose new notifications never open the card by themselves (beats the loud-notification exception). */
    val noAutoExpandPackages: Set<String> = emptySet(),
    /**
     * Apps the user switched auto-expand ON for. An app in neither set is at its default: only its loud (non-silent)
     * notifications open the card by themselves.
     */
    val autoExpandPackages: Set<String> = emptySet(),
    /** System events (event ids) that never open the card by themselves; they still show in the pill. */
    val noAutoExpandEvents: Set<String> = emptySet(),
    /**
     * True: while the phone is locked no event shows in the collapsed pill (calls excepted); the idle cutout stays.
     * Only matters when [showOnLockScreen] is on.
     */
    val hideAllOnLockScreen: Boolean = false,
    /** Event ids whose card (or privacy dot) is kept out of the pill while the phone is locked. */
    val hideOnLockScreenEvents: Set<String> = emptySet(),
    /**
     * Universal switch for app notifications. Off: the notification cards are not shown and the listener ignores the
     * notifications completely (they stay in the system shade). On by default.
     */
    val notificationsEnabled: Boolean = true,
    /** Apps whose cards stay out of the pill while the phone is locked (their notifications are untouched). */
    val hideOnLockScreenPackages: Set<String> = emptySet()
) {
    fun animationSpeed(isLandscape: Boolean): AnimationSpeed =
        AnimationSpeed.fromId(if (isLandscape) animSpeedLandscape else animSpeedPortrait)

    fun mergeStyleKind(): MergeStyle = MergeStyle.fromId(mergeStyle)

    /** Merge animation of the given orientation (the overlay reads [mergeStyle] after `forOrientation` has swapped it). */
    fun mergeStyleKind(landscape: Boolean): MergeStyle =
        MergeStyle.fromId(if (landscape) mergeStyleLandscape else mergeStyle)

    fun isEventEnabled(eventId: String): Boolean = eventId !in disabledEvents && !notificationsSwitchedOff(eventId)

    private fun notificationsSwitchedOff(eventId: String): Boolean =
        !notificationsEnabled && eventId == com.jero009.essentialisland.model.IslandEvent.NOTIFICATION.id

    /**
     * True when the event must stay out of the pill while the phone is locked: the universal lock-screen switch or
     * the event's own. Calls are never hidden (a ringing call has to stay reachable).
     */
    /**
     * True when a card of [packageName] must stay out of the pill while the phone is locked because of the per-app
     * rule. Calls are never hidden, whatever app they come from.
     */
    fun isAppHiddenOnLockScreen(packageName: String, mode: com.jero009.essentialisland.model.IslandMode): Boolean =
        mode != com.jero009.essentialisland.model.IslandMode.IncomingCall && packageName in hideOnLockScreenPackages

    fun isEventHiddenOnLockScreen(eventId: String): Boolean {
        if (eventId == com.jero009.essentialisland.model.IslandEvent.CALL.id) return false
        return hideAllOnLockScreen || eventId in hideOnLockScreenEvents
    }

    fun isEventAutoExpand(eventId: String): Boolean = eventId !in noAutoExpandEvents

    fun isLandscapeEventEnabled(eventId: String): Boolean =
        eventId !in disabledEventsLandscape && !notificationsSwitchedOff(eventId)

    /**
     * True when no profile that can be shown would display the event. The notification listener ignores such events
     * completely and leaves them in the system shade.
     */
    fun isEventDisabledEverywhere(eventId: String): Boolean =
        notificationsSwitchedOff(eventId) ||
            (eventId in disabledEvents && (!showInLandscape || eventId in disabledEventsLandscape))

    /**
     * True when at least one displayable profile has the event switched off. The listener must not pull such a
     * notification out of the system shade, or it would vanish in that orientation.
     */
    fun isEventDisabledSomewhere(eventId: String): Boolean =
        notificationsSwitchedOff(eventId) ||
            eventId in disabledEvents || (showInLandscape && eventId in disabledEventsLandscape)

    fun toJson(appVersion: String = ""): String {
        val root = JSONObject()
        root.put("formatVersion", BACKUP_FORMAT_VERSION)
        root.put("app", "com.jero009.essentialisland")
        if (appVersion.isNotBlank()) {
            root.put("appVersion", appVersion)
        }
        root.put("exportTimestamp", System.currentTimeMillis())

        val settingsObj = JSONObject()
        settingsObj.put("enabled", enabled)
        settingsObj.put("width", width.toDouble())
        settingsObj.put("height", height.toDouble())
        settingsObj.put("xOffset", xOffset.toDouble())
        settingsObj.put("yOffset", yOffset.toDouble())
        settingsObj.put("cornerRadius", cornerRadius.toDouble())
        settingsObj.put("opacity", opacity.toDouble())
        settingsObj.put("pillColor", pillColor)
        settingsObj.put("batteryColor", batteryColor)
        settingsObj.put("notificationDotColor", notificationDotColor)
        settingsObj.put("musicVisualizerColor", musicVisualizerColor)
        settingsObj.put("hotspotColor", hotspotColor)
        settingsObj.put("callColor", callColor)
        settingsObj.put("liveActivityColor", liveActivityColor)
        settingsObj.put("transferColor", transferColor)
        settingsObj.put("navigationColor", navigationColor)
        settingsObj.put("bluetoothColor", bluetoothColor)
        settingsObj.put("flashlightColor", flashlightColor)
        settingsObj.put("screenRecordingColor", screenRecordingColor)
        settingsObj.put("timerColor", timerColor)
        settingsObj.put("stopwatchColor", stopwatchColor)
        settingsObj.put("enableAppShortcuts", enableAppShortcuts)

        val shortcutsArray = JSONArray()
        shortcutPackages.forEach { shortcutsArray.put(it) }
        settingsObj.put("shortcutPackages", shortcutsArray)

        settingsObj.put("showRecentApps", showRecentApps)
        settingsObj.put("utilityLayout", utilityLayout)
        settingsObj.put("utilityCalculatorPackage", utilityCalculatorPackage)
        settingsObj.put("utilityCalculatorFloating", utilityCalculatorFloating)
        settingsObj.put("welcomeDialogShown", welcomeDialogShown)
        settingsObj.put("showOnLockScreen", showOnLockScreen)
        settingsObj.put("showLiveEventsInForeground", showLiveEventsInForeground)
        settingsObj.put("lockScreenPrivacy", lockScreenPrivacy)
        settingsObj.put("showNotificationActions", showNotificationActions)
        settingsObj.put("hideFromNotificationShade", hideFromNotificationShade)
        settingsObj.put("keepSilentCopyInShade", keepSilentCopyInShade)
        settingsObj.put("callCardEnabled", callCardEnabled)
        settingsObj.put("glyphMatrixEnabled", glyphMatrixEnabled)
        settingsObj.put("glyphBrightness", glyphBrightness)
        settingsObj.put("glyphFlashSeconds", glyphFlashSeconds.toDouble())
        settingsObj.put("glyphNotificationRulesJson", glyphNotificationRulesJson)
        settingsObj.put("customGlyphsJson", customGlyphsJson)
        settingsObj.put("accentSignalColor", accentSignalColor)
        settingsObj.put("accentDataColor", accentDataColor)
        settingsObj.put("accentPositiveColor", accentPositiveColor)
        settingsObj.put("accentGoalColor", accentGoalColor)
        settingsObj.put("accentErrorColor", accentErrorColor)
        settingsObj.put("liveActivitiesEnabled", liveActivitiesEnabled)
        settingsObj.put("navigationEnabled", navigationEnabled)

        val disabledNotifArray = JSONArray()
        disabledNotificationPackages.forEach { disabledNotifArray.put(it) }
        settingsObj.put("disabledNotificationPackages", disabledNotifArray)
        val keepShadeArray = JSONArray()
        keepNotificationShadePackages.forEach { keepShadeArray.put(it) }
        settingsObj.put("keepNotificationShadePackages", keepShadeArray)

        val disabledSoundArray = JSONArray()
        disabledSoundPackages.forEach { disabledSoundArray.put(it) }
        settingsObj.put("disabledSoundPackages", disabledSoundArray)

        val disabledEventsArray = JSONArray()
        disabledEvents.forEach { disabledEventsArray.put(it) }
        settingsObj.put("disabledEvents", disabledEventsArray)

        settingsObj.put("hideWhenIdle", hideWhenIdle)
        settingsObj.put("autoHidePill", autoHidePill)
        settingsObj.put("autoHideTimeoutSeconds", autoHideTimeoutSeconds)
        settingsObj.put("showInLandscape", showInLandscape)
        settingsObj.put("showNotificationCardsInLandscape", showNotificationCardsInLandscape)
        settingsObj.put("autoExpandOnNotification", autoExpandOnNotification)
        settingsObj.put("autoExpandOnLockScreen", autoExpandOnLockScreen)
        settingsObj.put("mediaBlurEnabled", mediaBlurEnabled)
        settingsObj.put("mediaBlurRadius", mediaBlurRadius.toDouble())
        settingsObj.put("mediaOpacity", mediaOpacity.toDouble())
        settingsObj.put("deviceType", deviceType)
        settingsObj.put("allowNetworkChecks", allowNetworkChecks)
        settingsObj.put("detectTransfersBySpeed", detectTransfersBySpeed)
        settingsObj.put("enableNotificationHistory", enableNotificationHistory)
        settingsObj.put("notificationHistoryRetentionHours", notificationHistoryRetentionHours)
        settingsObj.put("showBluetoothBattery", showBluetoothBattery)
        settingsObj.put("enableNotificationCooldown", enableNotificationCooldown)
        settingsObj.put("notificationCooldownDurationMinutes", notificationCooldownDurationMinutes)
        settingsObj.put("notificationCooldownThreshold", notificationCooldownThreshold)

        val cooldownExcludedArray = JSONArray()
        notificationCooldownExcludedPackages.forEach { cooldownExcludedArray.put(it) }
        settingsObj.put("notificationCooldownExcludedPackages", cooldownExcludedArray)
        val cooldownSystemEventsArray = JSONArray()
        notificationCooldownSystemEvents.forEach { cooldownSystemEventsArray.put(it) }
        settingsObj.put("notificationCooldownSystemEvents", cooldownSystemEventsArray)

        settingsObj.put("developerModeEnabled", developerModeEnabled)
        settingsObj.put("recordLogs", recordLogs)
        settingsObj.put("faceUnlockMode", faceUnlockMode)
        settingsObj.put("faceIdStyle", faceIdStyle)
        settingsObj.put("appFaceIdEnabled", appFaceIdEnabled)
        settingsObj.put("appFaceIdStyle", appFaceIdStyle)
        settingsObj.put("fingerprintAnimationEnabled", fingerprintAnimationEnabled)
        settingsObj.put("themeMode", themeMode)
        settingsObj.put("accentColor", accentColor)
        settingsObj.put("islandFont", islandFont)
        settingsObj.put("enableNotchMode", enableNotchMode)
        settingsObj.put("cameraCutoutManual", cameraCutoutManual)
        settingsObj.put("cameraCutoutX", cameraCutoutX.toDouble())
        settingsObj.put("cameraCutoutY", cameraCutoutY.toDouble())
        settingsObj.put("cameraCutoutWidth", cameraCutoutWidth.toDouble())
        settingsObj.put("cameraCutoutHeight", cameraCutoutHeight.toDouble())
        settingsObj.put("enableSwipeActions", enableSwipeActions)
        settingsObj.put("swipeUpAction", swipeUpAction)
        settingsObj.put("swipeHoldUpAction", swipeHoldUpAction)
        settingsObj.put("swipeLeftAction", swipeLeftAction)
        settingsObj.put("swipeRightAction", swipeRightAction)
        settingsObj.put("swipeHorizontalCollapsedAction", swipeHorizontalCollapsedAction)
        settingsObj.put("enablePillSwipeActions", enablePillSwipeActions)
        settingsObj.put("pillSwipeUpAction", pillSwipeUpAction)
        settingsObj.put("pillSwipeLeftAction", pillSwipeLeftAction)
        settingsObj.put("pillSwipeRightAction", pillSwipeRightAction)
        settingsObj.put("longPressAction", longPressAction)
        settingsObj.put("circlePosition", circlePosition)
        settingsObj.put("landscapeWidth", landscapeWidth.toDouble())
        settingsObj.put("landscapeHeight", landscapeHeight.toDouble())
        settingsObj.put("landscapeXOffset", landscapeXOffset.toDouble())
        settingsObj.put("landscapeYOffset", landscapeYOffset.toDouble())
        settingsObj.put("landscapeOpacity", landscapeOpacity.toDouble())
        settingsObj.put("landscapeCircleSize", landscapeCircleSize.toDouble())
        settingsObj.put("landscapeCircleOpacity", landscapeCircleOpacity.toDouble())
        settingsObj.put("landscapeCircleEdgeInset", landscapeCircleEdgeInset.toDouble())
        settingsObj.put("landscapeCircleYOffset", landscapeCircleYOffset.toDouble())
        settingsObj.put("landscapeCirclePosition", landscapeCirclePosition)
        settingsObj.put("landscapeCircleXAdjust", landscapeCircleXAdjust.toDouble())
        settingsObj.put("landscapeCircleYAdjust", landscapeCircleYAdjust.toDouble())
        settingsObj.put("landscapePillPosition", landscapePillPosition)

        val disabledEventsLandscapeArray = JSONArray()
        disabledEventsLandscape.forEach { disabledEventsLandscapeArray.put(it) }
        settingsObj.put("disabledEventsLandscape", disabledEventsLandscapeArray)

        settingsObj.put("idleTimeoutMs", idleTimeoutMs)
        settingsObj.put("batteryWarningMs", batteryWarningMs)
        settingsObj.put("popupMs", popupMs)
        settingsObj.put("secondaryMergeMs", secondaryMergeMs)
        settingsObj.put("transferExpiryMinutes", transferExpiryMinutes)
        settingsObj.put("contentPillSameAsIdle", contentPillSameAsIdle)
        settingsObj.put("islandExemptApps", JSONArray().also { a -> islandExemptApps.forEach { a.put(it) } })
        settingsObj.put("islandExemptAppsLandscape", JSONArray().also { a -> islandExemptAppsLandscape.forEach { a.put(it) } })
        settingsObj.put("islandExemptAppsStatic", JSONArray().also { a -> islandExemptAppsStatic.forEach { a.put(it) } })
        settingsObj.put("contentPillSameAsIdleLandscape", contentPillSameAsIdleLandscape)
        settingsObj.put("contentPillWidthPercentLandscape", contentPillWidthPercentLandscape.toDouble())
        settingsObj.put("contentPillWidthPercent", contentPillWidthPercent.toDouble())
        settingsObj.put("fontMixEnabled", fontMixEnabled)
        settingsObj.put("fontMixLight", fontMixLight)
        settingsObj.put("fontMixRegular", fontMixRegular)
        settingsObj.put("fontMixMedium", fontMixMedium)
        settingsObj.put("animSpeedPortrait", animSpeedPortrait)
        settingsObj.put("animSpeedLandscape", animSpeedLandscape)
        settingsObj.put("mergeStyle", mergeStyle)
        settingsObj.put("mergeStyleLandscape", mergeStyleLandscape)
        settingsObj.put("showDuringDnd", showDuringDnd)
        settingsObj.put("hapticStrength", hapticStrength)
        settingsObj.put("gestureSensitivity", gestureSensitivity)
        settingsObj.put("floatingWindowEnabled", floatingWindowEnabled)
        settingsObj.put("floatingWindowMode", floatingWindowMode)

        val noExpandArray = JSONArray()
        noExpandPackages.forEach { noExpandArray.put(it) }
        settingsObj.put("noExpandPackages", noExpandArray)

        val noAutoExpandArray = JSONArray()
        noAutoExpandPackages.forEach { noAutoExpandArray.put(it) }
        settingsObj.put("noAutoExpandPackages", noAutoExpandArray)
        val autoExpandArray = JSONArray()
        autoExpandPackages.forEach { autoExpandArray.put(it) }
        settingsObj.put("autoExpandPackages", autoExpandArray)
        val noAutoExpandEventsArray = JSONArray()
        noAutoExpandEvents.forEach { noAutoExpandEventsArray.put(it) }
        settingsObj.put("noAutoExpandEvents", noAutoExpandEventsArray)
        settingsObj.put("hideAllOnLockScreen", hideAllOnLockScreen)
        val hideOnLockArray = JSONArray()
        hideOnLockScreenEvents.forEach { hideOnLockArray.put(it) }
        settingsObj.put("hideOnLockScreenEvents", hideOnLockArray)
        settingsObj.put("notificationsEnabled", notificationsEnabled)
        val hideOnLockPackagesArray = JSONArray()
        hideOnLockScreenPackages.forEach { hideOnLockPackagesArray.put(it) }
        settingsObj.put("hideOnLockScreenPackages", hideOnLockPackagesArray)

        root.put("settings", settingsObj)
        return root.toString(2)
    }

    data class BackupMetadata(
        val formatVersion: Int,
        val appVersion: String,
        val timestamp: Long,
        val settingsCount: Int
    )

    /**
     * The settings the media (music) card draws with: the shared blur and opacity fields hold the media values, so
     * every existing helper (`cardBackgroundBlur`, `islandSurface`) works unchanged on this copy.
     */


    /** The settings the media (music) card draws with: the media opacity replaces the shared one (the blur is read directly from the media fields). */
    fun forMedia(): SmartIslandSettings = copy(opacity = mediaOpacity)

    fun forCard(media: Boolean): SmartIslandSettings = if (media) forMedia() else this




    companion object {
        const val DEFAULT_ACCENT_COLOR = 0xFFFFC700L

        /** The neutral card colour the monochrome island starts from (light grey, matches the never-coloured cards). */
        const val DEFAULT_CARD_COLOR = 0xFFE5E5E5L

        /**
         * The per-card colours the old design pass shipped as defaults. A stored or backed-up value equal to one of
         * these was almost certainly that old default rather than a deliberate pick, so [migratedCardColor] rewrites
         * it to [DEFAULT_CARD_COLOR]; everything else is a user choice and is kept.
         */
        val LEGACY_CARD_COLORS: Map<String, Long> = mapOf(
            "batteryColor" to 0xFF10B981L,
            "callColor" to 0xFF10B981L,
            "navigationColor" to 0xFF10B981L,
            "bluetoothColor" to 0xFF10B981L,
            "hotspotColor" to 0xFFFFC700L,
            "flashlightColor" to 0xFFFFC700L,
            "screenRecordingColor" to 0xFFD71921L
        )

        /** [stored] with the old design-pass default of [key] replaced by the neutral [DEFAULT_CARD_COLOR]. */
        fun migratedCardColor(key: String, stored: Long): Long =
            if (stored == LEGACY_CARD_COLORS[key]) DEFAULT_CARD_COLOR else stored

        // The expanded-island look keys off themeMode; these are its honest (single) home.
        const val THEME_DARK = "dark"
        const val THEME_LIGHT = "light"
        const val THEME_SYSTEM = "system"
        val VALID_THEME_MODES = setOf(THEME_DARK, THEME_LIGHT, THEME_SYSTEM)
        const val FONT_SYSTEM = "system"
        const val FONT_SERIF = "serif"
        const val FONT_MONOSPACE = "monospace"
        const val FONT_LORA = "lora"
        const val FONT_INTER_DISPLAY = "inter_display"
        const val FONT_POPPINS = "poppins"
        const val FONT_GEIST = "geist"
        const val FONT_GEIST_MONO = "geist_mono"
        const val FONT_DOTO = "doto"
        /** The fonts that ship with the app. A font the user added has the id `custom:<file name>` (see [CustomFonts]). */
        val VALID_FONTS = setOf(
            FONT_SYSTEM, FONT_SERIF, FONT_MONOSPACE, FONT_LORA, FONT_INTER_DISPLAY, FONT_POPPINS,
            FONT_GEIST, FONT_GEIST_MONO, FONT_DOTO
        )

        /** True for a built-in font id or a well-formed custom font id. Whether the file exists is checked when the font is drawn. */
        fun isValidFont(id: String): Boolean = id in VALID_FONTS || CustomFonts.fileNameOf(id) != null

        const val CIRCLE_POSITION_RIGHT = "right"
        const val CIRCLE_POSITION_LEFT = "left"

        const val LANDSCAPE_POSITION_AUTO = "auto"
        const val LANDSCAPE_POSITION_LEFT = "left"
        const val LANDSCAPE_POSITION_RIGHT = "right"
        const val LANDSCAPE_POSITION_MIDDLE = "middle"

        const val MIN_CIRCLE_SIZE = 16f
        const val MAX_CIRCLE_SIZE = 56f
        const val MIN_CIRCLE_EDGE_INSET = 0f
        const val MAX_CIRCLE_EDGE_INSET = 120f
        const val MAX_LANDSCAPE_Y_OFFSET = 240f
        const val MAX_LANDSCAPE_X_OFFSET = 700f

        val Default = SmartIslandSettings()

        const val BACKUP_FORMAT_VERSION = 1

        const val MIN_CONTENT_PILL_PERCENT = 100f
        const val MAX_CONTENT_PILL_PERCENT = 250f
        const val DEFAULT_CONTENT_PILL_PERCENT = 110f
        const val MIN_WIDTH = 76f
        const val MAX_WIDTH = 180f
        const val MIN_HEIGHT = 24f
        const val MAX_HEIGHT = 60f
        const val MIN_CUTOUT_WIDTH = 12f
        const val MAX_CUTOUT_WIDTH = 120f
        const val MIN_CUTOUT_HEIGHT = 12f
        const val MAX_CUTOUT_HEIGHT = 60f
        const val MIN_X_OFFSET = -140f
        const val MAX_X_OFFSET = 140f
        const val MIN_Y_OFFSET = 0f
        const val MAX_Y_OFFSET = 80f
        const val MIN_CORNER_RADIUS = 8f
        const val MAX_CORNER_RADIUS = 40f
        const val MIN_OPACITY = 0.2f
        /** Glyph Matrix flash/idle clamps (see the glyphMatrix* fields). */
        const val MIN_GLYPH_FLASH_SECONDS = 0.5f
        const val MAX_GLYPH_FLASH_SECONDS = 5f
        const val MIN_GLYPH_IDLE_CLOSE_SECONDS = 5
        const val MAX_GLYPH_IDLE_CLOSE_SECONDS = 120
        /** The landscape idle circle may go all the way to invisible; every other opacity keeps [MIN_OPACITY]. */
        const val MIN_CIRCLE_OPACITY = 0f
        const val MIN_EXPANDED_BLUR = 4f
        const val MAX_EXPANDED_BLUR = 60f
        const val MAX_OPACITY = 1f

        const val MIN_IDLE_TIMEOUT_MS = 1_000
        // The slider's last stop (one 500 ms step past 30 s) means "never": the idle timeout is off.
        const val MAX_IDLE_TIMEOUT_MS = 30_500
        const val IDLE_TIMEOUT_NEVER_MS = MAX_IDLE_TIMEOUT_MS
        const val MIN_BATTERY_WARNING_MS = 1_000
        const val MAX_BATTERY_WARNING_MS = 15_000
        const val MIN_POPUP_MS = 500
        const val MAX_POPUP_MS = 6_000
        const val MIN_SECONDARY_MERGE_MS = 500
        const val MAX_SECONDARY_MERGE_MS = 10_000
        const val MAX_TRANSFER_EXPIRY_MINUTES = 120
        const val DEFAULT_TRANSFER_EXPIRY_MINUTES = 15

        fun parseBackupMetadata(jsonString: String): BackupMetadata? {
            return runCatching {
                val root = JSONObject(jsonString)
                val formatVersion = root.optInt("formatVersion", 1)
                val appVersion = root.optString("appVersion", "Unknown")
                val timestamp = root.optLong("exportTimestamp", System.currentTimeMillis())
                val settingsObj = root.optJSONObject("settings") ?: root
                BackupMetadata(
                    formatVersion = formatVersion,
                    appVersion = appVersion,
                    timestamp = timestamp,
                    settingsCount = settingsObj.length()
                )
            }.getOrNull()
        }

        fun fromJson(jsonString: String): SmartIslandSettings {
            val root = JSONObject(jsonString)
            val obj = root.optJSONObject("settings") ?: root
            val defaults = Default

            fun safeFloat(key: String, default: Float, min: Float, max: Float): Float {
                val raw = if (obj.has(key)) obj.optDouble(key, default.toDouble()).toFloat() else default
                return if (raw.isFinite()) raw.coerceIn(min, max) else default
            }

            // A merge style id: unknown or missing values fall back to [fallback].
            fun mergeId(key: String, fallback: String): String =
                obj.optString(key, fallback).takeIf { it in MergeStyle.VALID_IDS } ?: fallback

            fun safeColor(key: String, default: Long): Long {
                return if (obj.has(key)) {
                    val color = obj.optLong(key, default)
                    if (color != 0L) color else default
                } else default
            }

            /** A "#RRGGBB" accent-role string; a missing or unparsable value keeps the spec default. */
            fun safeColorHex(key: String, default: String): String {
                val raw = obj.optString(key, default)
                return com.jero009.essentialisland.ui.theme.AccentRoles.parseHex(raw, -1L)
                    .let { if (it == -1L) default else "#" + java.lang.Long.toHexString(it and 0xFFFFFFL).uppercase().padStart(6, '0') }
            }

            fun safeStringSet(key: String, default: Set<String>, maxItems: Int = Int.MAX_VALUE): Set<String> {
                val arr = obj.optJSONArray(key) ?: return default
                val result = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val pkg = arr.optString(i, "").trim()
                    if (pkg.isNotBlank() && pkg.length <= 255) {
                        result.add(pkg)
                        if (result.size >= maxItems) break
                    }
                }
                return result
            }

            return SmartIslandSettings(
                enabled = obj.optBoolean("enabled", defaults.enabled),
                width = safeFloat("width", defaults.width, MIN_WIDTH, MAX_WIDTH),
                height = safeFloat("height", defaults.height, MIN_HEIGHT, MAX_HEIGHT),
                xOffset = safeFloat("xOffset", defaults.xOffset, MIN_X_OFFSET, MAX_X_OFFSET),
                yOffset = safeFloat("yOffset", defaults.yOffset, MIN_Y_OFFSET, MAX_Y_OFFSET),
                cornerRadius = safeFloat("cornerRadius", defaults.cornerRadius, MIN_CORNER_RADIUS, MAX_CORNER_RADIUS),
                opacity = safeFloat("opacity", defaults.opacity, MIN_OPACITY, MAX_OPACITY),
                pillColor = safeColor("pillColor", defaults.pillColor),
                batteryColor = migratedCardColor("batteryColor", safeColor("batteryColor", defaults.batteryColor)),
                notificationDotColor = safeColor("notificationDotColor", defaults.notificationDotColor),
                musicVisualizerColor = safeColor("musicVisualizerColor", defaults.musicVisualizerColor),
                hotspotColor = migratedCardColor("hotspotColor", safeColor("hotspotColor", defaults.hotspotColor)),
                callColor = migratedCardColor("callColor", safeColor("callColor", defaults.callColor)),
                liveActivityColor = safeColor("liveActivityColor", defaults.liveActivityColor),
                transferColor = safeColor("transferColor", defaults.transferColor),
                navigationColor = migratedCardColor("navigationColor", safeColor("navigationColor", defaults.navigationColor)),
                bluetoothColor = migratedCardColor("bluetoothColor", safeColor("bluetoothColor", defaults.bluetoothColor)),
                flashlightColor = migratedCardColor("flashlightColor", safeColor("flashlightColor", defaults.flashlightColor)),
                screenRecordingColor = migratedCardColor("screenRecordingColor", safeColor("screenRecordingColor", defaults.screenRecordingColor)),
                timerColor = safeColor("timerColor", defaults.timerColor),
                stopwatchColor = safeColor("stopwatchColor", defaults.stopwatchColor),
                enableAppShortcuts = obj.optBoolean("enableAppShortcuts", defaults.enableAppShortcuts),
                shortcutPackages = obj.optJSONArray("shortcutPackages")?.let { arr ->
                    PinnedApps.normalize((0 until arr.length()).map { arr.optString(it, "") })
                } ?: defaults.shortcutPackages,
                showRecentApps = obj.optBoolean("showRecentApps", defaults.showRecentApps),
                utilityLayout = com.jero009.essentialisland.model.UtilityLayout.encode(
                    com.jero009.essentialisland.model.UtilityLayout.decode(obj.optString("utilityLayout", defaults.utilityLayout))
                ),
                utilityCalculatorPackage = obj.optString("utilityCalculatorPackage", defaults.utilityCalculatorPackage).take(255),
                utilityCalculatorFloating = obj.optBoolean("utilityCalculatorFloating", defaults.utilityCalculatorFloating),
                welcomeDialogShown = obj.optBoolean("welcomeDialogShown", defaults.welcomeDialogShown),
                showOnLockScreen = obj.optBoolean("showOnLockScreen", defaults.showOnLockScreen),
                showLiveEventsInForeground = obj.optBoolean("showLiveEventsInForeground", defaults.showLiveEventsInForeground),
                lockScreenPrivacy = obj.optString("lockScreenPrivacy", defaults.lockScreenPrivacy).let {
                    if (it == "AppIconOnly" || it == "FullContent") it else defaults.lockScreenPrivacy
                },
                showNotificationActions = obj.optBoolean("showNotificationActions", defaults.showNotificationActions),
                hideFromNotificationShade = obj.optBoolean("hideFromNotificationShade", defaults.hideFromNotificationShade),
                keepSilentCopyInShade = obj.optBoolean("keepSilentCopyInShade", defaults.keepSilentCopyInShade),
                callCardEnabled = obj.optBoolean("callCardEnabled", defaults.callCardEnabled),
                glyphMatrixEnabled = obj.optBoolean("glyphMatrixEnabled", defaults.glyphMatrixEnabled),
                glyphBrightness = obj.optInt("glyphBrightness", defaults.glyphBrightness).coerceIn(0, 100),
                glyphFlashSeconds = safeFloat("glyphFlashSeconds", defaults.glyphFlashSeconds, MIN_GLYPH_FLASH_SECONDS, MAX_GLYPH_FLASH_SECONDS),
                glyphNotificationRulesJson = obj.optString("glyphNotificationRulesJson", defaults.glyphNotificationRulesJson),
                customGlyphsJson = obj.optString("customGlyphsJson", defaults.customGlyphsJson),
                accentSignalColor = safeColorHex("accentSignalColor", defaults.accentSignalColor),
                accentDataColor = safeColorHex("accentDataColor", defaults.accentDataColor),
                accentPositiveColor = safeColorHex("accentPositiveColor", defaults.accentPositiveColor),
                accentGoalColor = safeColorHex("accentGoalColor", defaults.accentGoalColor),
                accentErrorColor = safeColorHex("accentErrorColor", defaults.accentErrorColor),
                liveActivitiesEnabled = obj.optBoolean("liveActivitiesEnabled", defaults.liveActivitiesEnabled),
                navigationEnabled = obj.optBoolean("navigationEnabled", defaults.navigationEnabled),
                disabledNotificationPackages = safeStringSet("disabledNotificationPackages", defaults.disabledNotificationPackages),
                keepNotificationShadePackages = safeStringSet("keepNotificationShadePackages", defaults.keepNotificationShadePackages),
                disabledSoundPackages = safeStringSet("disabledSoundPackages", defaults.disabledSoundPackages),
                disabledEvents = safeStringSet("disabledEvents", defaults.disabledEvents),
                hideWhenIdle = obj.optBoolean("hideWhenIdle", defaults.hideWhenIdle),
                autoHidePill = obj.optBoolean("autoHidePill", defaults.autoHidePill),
                autoHideTimeoutSeconds = obj.optInt("autoHideTimeoutSeconds", defaults.autoHideTimeoutSeconds).coerceIn(1, 120),
                showInLandscape = obj.optBoolean("showInLandscape", defaults.showInLandscape),
                showNotificationCardsInLandscape = obj.optBoolean("showNotificationCardsInLandscape", defaults.showNotificationCardsInLandscape),
                autoExpandOnNotification = obj.optBoolean("autoExpandOnNotification", defaults.autoExpandOnNotification),
                autoExpandOnLockScreen = obj.optBoolean("autoExpandOnLockScreen", defaults.autoExpandOnLockScreen),
                // Old backups have no media keys: the media card starts from the shared blur and opacity.


                mediaBlurEnabled = obj.optBoolean("mediaBlurEnabled", defaults.mediaBlurEnabled),
                mediaBlurRadius = safeFloat("mediaBlurRadius", defaults.mediaBlurRadius, MIN_EXPANDED_BLUR, MAX_EXPANDED_BLUR),
                mediaOpacity = safeFloat(
                    "mediaOpacity",
                    safeFloat("opacity", defaults.mediaOpacity, MIN_OPACITY, MAX_OPACITY),
                    MIN_OPACITY, MAX_OPACITY
                ),
                deviceType = obj.optString("deviceType", defaults.deviceType),
                allowNetworkChecks = obj.optBoolean("allowNetworkChecks", defaults.allowNetworkChecks),
                detectTransfersBySpeed = obj.optBoolean("detectTransfersBySpeed", defaults.detectTransfersBySpeed),
                enableNotificationHistory = obj.optBoolean("enableNotificationHistory", defaults.enableNotificationHistory),
                notificationHistoryRetentionHours = obj.optInt("notificationHistoryRetentionHours", defaults.notificationHistoryRetentionHours).coerceIn(1, 720),
                showBluetoothBattery = obj.optBoolean("showBluetoothBattery", defaults.showBluetoothBattery),
                enableNotificationCooldown = obj.optBoolean("enableNotificationCooldown", defaults.enableNotificationCooldown),
                notificationCooldownDurationMinutes = obj.optInt("notificationCooldownDurationMinutes", defaults.notificationCooldownDurationMinutes).coerceIn(1, 60),
                notificationCooldownThreshold = obj.optInt("notificationCooldownThreshold", defaults.notificationCooldownThreshold).coerceIn(2, 20),
                notificationCooldownExcludedPackages = safeStringSet("notificationCooldownExcludedPackages", defaults.notificationCooldownExcludedPackages),
                notificationCooldownSystemEvents = safeStringSet("notificationCooldownSystemEvents", defaults.notificationCooldownSystemEvents),
                developerModeEnabled = obj.optBoolean("developerModeEnabled", defaults.developerModeEnabled),
                recordLogs = obj.optBoolean("recordLogs", defaults.recordLogs),
                faceUnlockMode = obj.optString("faceUnlockMode", defaults.faceUnlockMode).takeIf { it in setOf("face_only", "any", "fingerprint_only") } ?: defaults.faceUnlockMode,
                faceIdStyle = obj.optString("faceIdStyle", defaults.faceIdStyle).takeIf { it in setOf("square", "cutout", "square_tick") } ?: defaults.faceIdStyle,
                appFaceIdEnabled = obj.optBoolean("appFaceIdEnabled", defaults.appFaceIdEnabled),
                appFaceIdStyle = obj.optString("appFaceIdStyle", defaults.appFaceIdStyle).takeIf { it in setOf("square", "cutout", "square_tick") } ?: defaults.appFaceIdStyle,
                fingerprintAnimationEnabled = obj.optBoolean("fingerprintAnimationEnabled", defaults.fingerprintAnimationEnabled),
                themeMode = obj.optString("themeMode", defaults.themeMode).takeIf { it in VALID_THEME_MODES } ?: defaults.themeMode,
                accentColor = safeColor("accentColor", defaults.accentColor),
                islandFont = obj.optString("islandFont", defaults.islandFont).takeIf { isValidFont(it) } ?: defaults.islandFont,
                enableNotchMode = obj.optBoolean("enableNotchMode", defaults.enableNotchMode),
                cameraCutoutManual = obj.optBoolean("cameraCutoutManual", defaults.cameraCutoutManual),
                cameraCutoutX = safeFloat("cameraCutoutX", defaults.cameraCutoutX, MIN_X_OFFSET, MAX_X_OFFSET),
                cameraCutoutY = safeFloat("cameraCutoutY", defaults.cameraCutoutY, MIN_Y_OFFSET, MAX_Y_OFFSET),
                cameraCutoutWidth = safeFloat("cameraCutoutWidth", defaults.cameraCutoutWidth, MIN_CUTOUT_WIDTH, MAX_CUTOUT_WIDTH),
                cameraCutoutHeight = safeFloat("cameraCutoutHeight", defaults.cameraCutoutHeight, MIN_CUTOUT_HEIGHT, MAX_CUTOUT_HEIGHT),
                enableSwipeActions = obj.optBoolean("enableSwipeActions", defaults.enableSwipeActions),
                swipeUpAction = obj.optString("swipeUpAction", defaults.swipeUpAction),
                swipeHoldUpAction = obj.optString("swipeHoldUpAction", defaults.swipeHoldUpAction),
                swipeLeftAction = obj.optString("swipeLeftAction", defaults.swipeLeftAction),
                swipeRightAction = obj.optString("swipeRightAction", defaults.swipeRightAction),
                swipeHorizontalCollapsedAction = obj.optString("swipeHorizontalCollapsedAction", defaults.swipeHorizontalCollapsedAction),
                enablePillSwipeActions = obj.optBoolean("enablePillSwipeActions", defaults.enablePillSwipeActions),
                pillSwipeUpAction = obj.optString("pillSwipeUpAction", defaults.pillSwipeUpAction),
                pillSwipeLeftAction = obj.optString("pillSwipeLeftAction", defaults.pillSwipeLeftAction),
                pillSwipeRightAction = obj.optString("pillSwipeRightAction", defaults.pillSwipeRightAction),
                longPressAction = obj.optString("longPressAction", defaults.longPressAction),
                circlePosition = obj.optString("circlePosition", defaults.circlePosition).let {
                    if (it == CIRCLE_POSITION_LEFT || it == CIRCLE_POSITION_RIGHT) it else defaults.circlePosition
                },
                landscapeWidth = safeFloat("landscapeWidth", defaults.landscapeWidth, MIN_WIDTH, MAX_WIDTH),
                landscapeHeight = safeFloat("landscapeHeight", defaults.landscapeHeight, MIN_HEIGHT, MAX_HEIGHT),
                landscapeXOffset = safeFloat("landscapeXOffset", defaults.landscapeXOffset, -MAX_LANDSCAPE_X_OFFSET, MAX_LANDSCAPE_X_OFFSET),
                landscapeYOffset = safeFloat("landscapeYOffset", defaults.landscapeYOffset, MIN_Y_OFFSET, MAX_LANDSCAPE_Y_OFFSET),
                landscapeOpacity = safeFloat("landscapeOpacity", defaults.landscapeOpacity, MIN_OPACITY, MAX_OPACITY),
                landscapeCircleSize = safeFloat("landscapeCircleSize", defaults.landscapeCircleSize, MIN_CIRCLE_SIZE, MAX_CIRCLE_SIZE),
                landscapeCircleOpacity = safeFloat("landscapeCircleOpacity", defaults.landscapeCircleOpacity, MIN_CIRCLE_OPACITY, MAX_OPACITY),
                landscapeCircleEdgeInset = safeFloat("landscapeCircleEdgeInset", defaults.landscapeCircleEdgeInset, MIN_CIRCLE_EDGE_INSET, MAX_CIRCLE_EDGE_INSET),
                landscapeCircleYOffset = safeFloat("landscapeCircleYOffset", defaults.landscapeCircleYOffset, MIN_Y_OFFSET, MAX_LANDSCAPE_Y_OFFSET),
                landscapeCirclePosition = obj.optString("landscapeCirclePosition", defaults.landscapeCirclePosition).let {
                    if (it == LANDSCAPE_POSITION_AUTO || it == LANDSCAPE_POSITION_LEFT ||
                        it == LANDSCAPE_POSITION_RIGHT || it == LANDSCAPE_POSITION_MIDDLE) it else defaults.landscapeCirclePosition
                },
                landscapeCircleXAdjust = safeFloat("landscapeCircleXAdjust", defaults.landscapeCircleXAdjust, -MAX_LANDSCAPE_X_OFFSET, MAX_LANDSCAPE_X_OFFSET),
                landscapeCircleYAdjust = safeFloat("landscapeCircleYAdjust", defaults.landscapeCircleYAdjust, -MAX_LANDSCAPE_Y_OFFSET, MAX_LANDSCAPE_Y_OFFSET),
                landscapePillPosition = obj.optString("landscapePillPosition", defaults.landscapePillPosition).let {
                    if (it == LANDSCAPE_POSITION_AUTO || it == LANDSCAPE_POSITION_LEFT ||
                        it == LANDSCAPE_POSITION_RIGHT || it == LANDSCAPE_POSITION_MIDDLE) it else defaults.landscapePillPosition
                },
                disabledEventsLandscape = safeStringSet("disabledEventsLandscape", defaults.disabledEventsLandscape),
                idleTimeoutMs = obj.optInt("idleTimeoutMs", defaults.idleTimeoutMs)
                    .coerceIn(MIN_IDLE_TIMEOUT_MS, MAX_IDLE_TIMEOUT_MS),
                batteryWarningMs = obj.optInt("batteryWarningMs", defaults.batteryWarningMs)
                    .coerceIn(MIN_BATTERY_WARNING_MS, MAX_BATTERY_WARNING_MS),
                popupMs = obj.optInt("popupMs", defaults.popupMs)
                    .coerceIn(MIN_POPUP_MS, MAX_POPUP_MS),
                transferExpiryMinutes = obj.optInt("transferExpiryMinutes", defaults.transferExpiryMinutes)
                    .coerceIn(0, MAX_TRANSFER_EXPIRY_MINUTES),
                contentPillSameAsIdle = obj.optBoolean("contentPillSameAsIdle", defaults.contentPillSameAsIdle),
                islandExemptApps = safeStringSet("islandExemptApps", defaults.islandExemptApps),
                islandExemptAppsLandscape = safeStringSet("islandExemptAppsLandscape", defaults.islandExemptAppsLandscape),
                islandExemptAppsStatic = safeStringSet("islandExemptAppsStatic", defaults.islandExemptAppsStatic),
                contentPillSameAsIdleLandscape = obj.optBoolean("contentPillSameAsIdleLandscape", defaults.contentPillSameAsIdleLandscape),
                contentPillWidthPercentLandscape = safeFloat(
                    "contentPillWidthPercentLandscape", defaults.contentPillWidthPercentLandscape,
                    MIN_CONTENT_PILL_PERCENT, MAX_CONTENT_PILL_PERCENT
                ),
                contentPillWidthPercent = safeFloat(
                    "contentPillWidthPercent", defaults.contentPillWidthPercent, MIN_CONTENT_PILL_PERCENT, MAX_CONTENT_PILL_PERCENT
                ),
                fontMixEnabled = obj.optBoolean("fontMixEnabled", defaults.fontMixEnabled),
                fontMixLight = obj.optString("fontMixLight", defaults.fontMixLight)
                    .takeIf { it.isEmpty() || isValidFont(it) } ?: defaults.fontMixLight,
                fontMixRegular = obj.optString("fontMixRegular", defaults.fontMixRegular)
                    .takeIf { it.isEmpty() || isValidFont(it) } ?: defaults.fontMixRegular,
                fontMixMedium = obj.optString("fontMixMedium", defaults.fontMixMedium)
                    .takeIf { it.isEmpty() || isValidFont(it) } ?: defaults.fontMixMedium,
                secondaryMergeMs = obj.optInt("secondaryMergeMs", defaults.secondaryMergeMs)
                    .coerceIn(MIN_SECONDARY_MERGE_MS, MAX_SECONDARY_MERGE_MS),
                animSpeedPortrait = obj.optString("animSpeedPortrait", defaults.animSpeedPortrait)
                    .takeIf { it in AnimationSpeed.VALID_IDS } ?: defaults.animSpeedPortrait,
                animSpeedLandscape = obj.optString("animSpeedLandscape", defaults.animSpeedLandscape)
                    .takeIf { it in AnimationSpeed.VALID_IDS } ?: defaults.animSpeedLandscape,
                mergeStyle = mergeId("mergeStyle", defaults.mergeStyle),
                // An old backup has one shared choice: landscape starts from it.
                mergeStyleLandscape = mergeId("mergeStyleLandscape", mergeId("mergeStyle", defaults.mergeStyleLandscape)),
                showDuringDnd = obj.optBoolean("showDuringDnd", defaults.showDuringDnd),
                hapticStrength = obj.optString("hapticStrength", defaults.hapticStrength)
                    .takeIf { it in HapticStrength.VALID_IDS } ?: defaults.hapticStrength,
                gestureSensitivity = obj.optString("gestureSensitivity", defaults.gestureSensitivity)
                    .takeIf { it in GestureSensitivity.VALID_IDS } ?: defaults.gestureSensitivity,
                floatingWindowEnabled = obj.optBoolean("floatingWindowEnabled", defaults.floatingWindowEnabled),
                floatingWindowMode = obj.optString("floatingWindowMode", defaults.floatingWindowMode)
                    .takeIf { it in com.jero009.essentialisland.model.FloatingWindowMode.VALID_IDS } ?: defaults.floatingWindowMode,
                noExpandPackages = safeStringSet("noExpandPackages", defaults.noExpandPackages),
                noAutoExpandPackages = safeStringSet("noAutoExpandPackages", defaults.noAutoExpandPackages),
                // An app in both sets is off: the explicit "off" wins.
                autoExpandPackages = safeStringSet("autoExpandPackages", defaults.autoExpandPackages)
                    - safeStringSet("noAutoExpandPackages", defaults.noAutoExpandPackages),
                noAutoExpandEvents = safeStringSet("noAutoExpandEvents", defaults.noAutoExpandEvents)
                    .filterTo(HashSet()) { id -> com.jero009.essentialisland.model.IslandEvent.entries.any { it.id == id } },
                hideAllOnLockScreen = obj.optBoolean("hideAllOnLockScreen", defaults.hideAllOnLockScreen),
                hideOnLockScreenEvents = safeStringSet("hideOnLockScreenEvents", defaults.hideOnLockScreenEvents)
                    .filterTo(HashSet()) { id -> com.jero009.essentialisland.model.IslandEvent.entries.any { it.id == id } },
                notificationsEnabled = obj.optBoolean("notificationsEnabled", defaults.notificationsEnabled),
                hideOnLockScreenPackages = safeStringSet("hideOnLockScreenPackages", defaults.hideOnLockScreenPackages)
                    .filterTo(HashSet()) { it.isNotBlank() && it.length <= 255 }
            )
        }
    }
}
