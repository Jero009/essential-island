/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.ui.expanded

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import com.jero009.essentialisland.data.SmartIslandSettings
import com.jero009.essentialisland.ui.theme.AccentRoles

/** Colours of the expanded island, in two looks. */
@Immutable
class IslandPalette private constructor(val isLight: Boolean, val roles: AccentRoles = AccentRoles.DEFAULTS) {
    /** The island's surface colour in the light look (the dark look draws the pill colour from the settings). */
    val surface: Color = if (isLight) Color(0xFFF1EFF3) else Color.Black

    /** Titles, big numbers, icons on the surface. */
    val text: Color = if (isLight) Color.Black else Color.White

    /** Body text under a title. */
    val textSecondary: Color = if (isLight) Color(0xFF2E2D2F) else Color(0xFFD5DAE0)

    /** Captions, hints, sub labels. */
    val textTertiary: Color = if (isLight) Color(0xFF5D5C5D) else Color(0xFFB7C0CA)

    /** The quietest readable text (units, small labels). */
    val textMuted: Color = if (isLight) Color(0xFF6C6B6D) else Color(0xFF9CA3AF)

    val placeholder: Color = if (isLight) Color(0xFF7B7A7C) else Color(0xFF888888)

    /** A solid button (play, answer) with a glyph on it: white on dark, near-black on light. */
    val inverseFill: Color = if (isLight) Color.Black else Color.White
    val onInverse: Color = if (isLight) Color.White else Color.Black

    /** The pale action chip (reply actions, Telegram style buttons) and its text. */
    val chipFill: Color = if (isLight) Color(0xFFD9D8DB) else Color(0xFFE2E8F0)
    val chipText: Color = Color(0xFF1F2937)

    /** Formerly a cyan accent — now monochrome ink: Nothing keeps icons single-colour (white on dark, black on light). */
    val accentCyan: Color = if (isLight) Color(0xFF0A0A0A) else Color(0xFFFFFFFF)
    /**
     * The call action colours: green accept, red decline — a deliberate, explicit exception to the
     * monochrome pass (Jernej): the same way the colour migration keeps deliberate picks, these
     * tokens keep their hue on both looks. Both pass the 3:1 surface contrast on each look.
     */
    val callAccept: Color = pick(Color(0xFF10B981), Color(0xFF047857))
    val callDecline: Color = pick(Color(0xFFD71921), Color(0xFFB91C1C))
    /**
     * The semantic trio carries the Nothing-spec roles (ui/theme/NothingColorTokens): [danger] is
     * the user's SIGNAL accent (low-battery thresholds, error/destructive — colour as alarm),
     * [success] the positive data encoding, both resolved per look (light look gets the spec's
     * darkened data twins). Each is guarded like a stored colour, so a user pick that would go
     * unreadable on this look's surface draws as ink instead (the standing "no black on black"
     * rule). [warning] has no spec role and stays ink.
     */
    val danger: Color get() = readableCardColor(roles.forLook(isLight).signal)
    val success: Color get() = readableCardColor(roles.forLook(isLight).positive)
    val warning: Color = ink()

    /** The island's ink: white on the dark look, near-black on the light one. */
    private fun ink(): Color = if (isLight) Color(0xFF0A0A0A) else Color.White

    /** How much stronger the island's shadow is: a pale card over a pale page needs more of it to lift off (1.5x on light). */
    val shadowScale: Float = if (isLight) 1.5f else 1f

    /**
     * The card accent a stored per-card colour renders as. Hues are kept, but a stored value unreadably close to this
     * look's surface — a dark pick on the black island, the neutral default on the pale one — draws as ink instead, so
     * a stored colour can never render a card unreadable (v1.22 bug report: Download/VPN/Navigation dark-on-black).
     */
    fun readableCardColor(stored: Long): Color {
        val color = Color(stored)
        return if (contrastRatio(color, surface) < MIN_ACCENT_CONTRAST) accentCyan else color
    }

    /** W3C contrast ratio of two colours (1.0 = identical, 21.0 = black on white). */
    internal fun contrastRatio(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return if (la > lb) la / lb else lb / la
    }

    /** The colour of the scrim over a card's picture backdrop: black on dark, white on light (so the picture is washed, not dimmed). */
    val scrim: Color = if (isLight) Color.White else Color.Black

    /**
     * A soft overlay for buttons, tracks and dividers: white on dark, black on light (a little weaker, as black reads
     * stronger than white).
     */
    fun tint(alpha: Float): Color =
        if (isLight) Color.Black.copy(alpha = (alpha * LIGHT_TINT_SCALE).coerceIn(0f, 1f)) else Color.White.copy(alpha = alpha)

    /** A solid colour that differs per look (a field background, a divider): [dark] is the original value, [light] its light twin. */
    fun pick(dark: Color, light: Color): Color = if (isLight) light else dark

    companion object {
        private const val LIGHT_TINT_SCALE = 0.75f
        /** Below this W3C contrast a stored card accent is unreadable on the surface and renders as ink (3:1 = the WCAG UI-component bar). */
        const val MIN_ACCENT_CONTRAST = 3f
        val Dark = IslandPalette(isLight = false)
        val Light = IslandPalette(isLight = true)
        fun of(light: Boolean, roles: AccentRoles = AccentRoles.DEFAULTS): IslandPalette =
            if (light) IslandPalette(isLight = true, roles = roles) else IslandPalette(isLight = false, roles = roles)
    }
}

/** The palette of the island being drawn; dark unless the overlay says otherwise, so a preview or test keeps the original look. */
val LocalIslandPalette = compositionLocalOf { IslandPalette.Dark }

/** Which look an expanded island has for a [SmartIslandSettings.themeMode] value. "system" is light when the phone is not in dark mode. */
object ExpandedThemeRules {
    fun isLight(mode: String, systemDark: Boolean): Boolean = when (mode) {
        SmartIslandSettings.THEME_LIGHT -> true
        SmartIslandSettings.THEME_SYSTEM -> !systemDark
        else -> false
    }
}

/** The phone's night mode as the overlay service last saw it. */
object SystemNight {
    var isNight: Boolean? by mutableStateOf<Boolean?>(null)
        private set

    fun update(uiMode: Int) {
        isNight = (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
}

@Composable
fun rememberSystemDark(): Boolean {
    val fromConfiguration = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    return SystemNight.isNight ?: fromConfiguration
}

/** The palette for the current setting; the expanded card follows the APP theme and the phone live when it is "system". */
@Composable
fun rememberIslandPalette(settings: SmartIslandSettings): IslandPalette {
    val systemDark = rememberSystemDark()
    val light = ExpandedThemeRules.isLight(settings.themeMode, systemDark)
    val roles = remember(
        settings.accentSignalColor, settings.accentDataColor, settings.accentPositiveColor,
        settings.accentGoalColor, settings.accentErrorColor
    ) { AccentRoles.of(settings) }
    return remember(light, roles) { IslandPalette.of(light, roles) }
}
