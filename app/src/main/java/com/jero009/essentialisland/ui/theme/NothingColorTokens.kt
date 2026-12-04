/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice.
 */

package com.jero009.essentialisland.ui.theme

import com.jero009.essentialisland.data.SmartIslandSettings

/**
 * The Nothing OS design-spec colour roles (docs/tokens.md + the accent framework in the
 * nothing-os-design skill). Roles are fixed; only their values are user-changeable:
 *
 *  - **signal** — colour as alarm: live/recording, needs-decision, over-limit / low-battery
 *    thresholds, error/destructive. Budget 0–2 red elements per screen; never on nav chrome,
 *    primary buttons, tabs, backgrounds or body text.
 *  - **data** — data encoding only, never chrome (N-Yellow #FFC700; N-Blue #002F6C is its
 *    light-look companion preset).
 *  - **positive** — positive data encoding; darkened on the light look (spec: rgb(21,128,61)).
 *  - **goal** — goal data encoding; gold #FFD700, light look #B8860B (spec).
 *  - **error** — optional semantic error hue (print red #C8102E) that may coexist with the signal
 *    red; roles never swap.
 *
 * Tokens, never literals: card composables read these through [SmartIslandSettings] (user-changeable
 * in Settings → Customizations → Accent colours), the ramps derive with [darken] — press darkens
 * ~10–15 % and never lightens (spec).
 */
object NothingSpec {
    /** Signal accent — Nothing red, on-screen canonical (device-measured EXACT). */
    const val SIGNAL_RED = 0xFFD71921

    /** Accent ramp, red (dim / pressed / base) — the spec's cross-confirmed values. */
    const val SIGNAL_RED_DIM = 0xFFAE141B
    const val SIGNAL_RED_PRESSED = 0xFFC5171F

    /** Data encoding — N-Yellow, and its companion N-Blue (light-look friendly preset). */
    const val DATA_YELLOW = 0xFFFFC700
    const val DATA_BLUE = 0xFF002F6C

    /** Accent ramp, yellow (dim / pressed / base). */
    const val DATA_YELLOW_DIM = 0xFFE5B300
    const val DATA_YELLOW_PRESSED = 0xFFF0BB00

    /** Positive data encoding — dark and light look values (spec; the light twin is darkened one
     *  step from the spec's rgb(21,128,61) so it clears the app's 4.5:1 bar on the pale surface). */
    const val POSITIVE_GREEN = 0xFF22C55E
    const val POSITIVE_GREEN_LIGHT = 0xFF127536

    /** Goal data encoding — gold, and its light-look twin (spec). */
    const val GOAL_GOLD = 0xFFFFD700
    const val GOAL_GOLD_LIGHT = 0xFFB8860B

    /** Optional semantic error hue (print red) — separate role, never swapped with the signal red. */
    const val ERROR_RED = 0xFFC8102E

    /** Hex-string defaults the settings persist (JSON / DataStore). */
    const val SIGNAL_DEFAULT_HEX = "#D71921"
    const val DATA_DEFAULT_HEX = "#FFC700"
    const val POSITIVE_DEFAULT_HEX = "#22C55E"
    const val GOAL_DEFAULT_HEX = "#FFD700"
    const val ERROR_DEFAULT_HEX = "#C8102E"

    /** Presets offered by the settings pickers: the Nothing palette first, then the app's own. */
    val PRESETS: List<Pair<Long, String>> = listOf(
        SIGNAL_RED to "Nothing red",
        DATA_YELLOW to "N-Yellow",
        DATA_BLUE to "N-Blue",
        GOAL_GOLD to "Gold",
        POSITIVE_GREEN to "Green",
        ERROR_RED to "Print red"
    )
}

/** How much [darken] removes per step. */
const val DIM_FRACTION = 0.18f
const val PRESSED_FRACTION = 0.12f

/**
 * Multiplies a 0xAARRGGBB colour's RGB by (1 − [fraction]) — dimming/pressing always DARKENS,
 * never lightens (spec). Alpha is kept. Fraction 0.18 on the spec red lands on #AE141B (±1 bit),
 * 0.12 on #C5171F.
 */
fun darken(argb: Long, fraction: Float): Long {
    val clamped = fraction.coerceIn(0f, 1f)
    val keep = (255f * (1f - clamped)).toInt()
    val a = ((argb shr 24) and 0xFF).toInt()
    val r = (((argb shr 16) and 0xFF).toInt() * keep) / 255
    val g = (((argb shr 8) and 0xFF).toInt() * keep) / 255
    val b = ((argb and 0xFF).toInt() * keep) / 255
    return (a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
}

/** The dim/pressed ramp of one accent: base, dimmed, pressed (press = the darkest of the two). */
data class AccentRamp(val base: Long, val dim: Long, val pressed: Long)

fun accentRamp(base: Long): AccentRamp = AccentRamp(
    base = base,
    dim = darken(base, DIM_FRACTION),
    pressed = darken(base, PRESSED_FRACTION)
)

/**
 * The five role values, parsed from the settings' hex strings. Spec values are the defaults, so an
 * unparsable stored value can never lose a role (parse falls back to the spec default).
 */
data class AccentRoles(
    val signal: Long,
    val data: Long,
    val positive: Long,
    val goal: Long,
    val error: Long
) {
    companion object {
        val DEFAULTS = AccentRoles(
            signal = NothingSpec.SIGNAL_RED,
            data = NothingSpec.DATA_YELLOW,
            positive = NothingSpec.POSITIVE_GREEN,
            goal = NothingSpec.GOAL_GOLD,
            error = NothingSpec.ERROR_RED
        )

        /** Reads the roles out of the settings, falling back per-field to the spec defaults. */
        fun of(settings: SmartIslandSettings): AccentRoles = AccentRoles(
            signal = parseHex(settings.accentSignalColor, NothingSpec.SIGNAL_RED),
            data = parseHex(settings.accentDataColor, NothingSpec.DATA_YELLOW),
            positive = parseHex(settings.accentPositiveColor, NothingSpec.POSITIVE_GREEN),
            goal = parseHex(settings.accentGoalColor, NothingSpec.GOAL_GOLD),
            error = parseHex(settings.accentErrorColor, NothingSpec.ERROR_RED)
        )

        /** "#RRGGBB" / "RRGGBB" to 0xFFRRGGBB; anything else falls back to [fallback]. */
        fun parseHex(hex: String?, fallback: Long): Long {
            val clean = hex?.trim()?.removePrefix("#")?.uppercase() ?: return fallback
            if (clean.length != 6 || clean.any { it !in "0123456789ABCDEF" }) return fallback
            return 0xFF000000L or clean.toLong(16)
        }
    }

    /**
     * The values for one look. The data encodings that glare on the pale surface are darkened per
     * the spec's light-mode rule (positive and goal have explicit spec twins; data derives by the
     * same darkening). Signal and error stay red on both looks — danger never fades.
     */
    fun forLook(isLight: Boolean): AccentRoles = if (!isLight) this else copy(
        data = darken(data, 0.45f),
        positive = when (positive) {
            NothingSpec.POSITIVE_GREEN -> NothingSpec.POSITIVE_GREEN_LIGHT
            else -> darken(positive, 0.45f)
        },
        goal = when (goal) {
            NothingSpec.GOAL_GOLD -> NothingSpec.GOAL_GOLD_LIGHT
            else -> darken(goal, 0.45f)
        }
    )
}
