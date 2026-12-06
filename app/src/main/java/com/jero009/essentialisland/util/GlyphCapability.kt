/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

/**
 * Whether this device can drive the Nothing Glyph Matrix, and with which parameters.
 * Pure value + resolver so the decision is unit-testable; the Android half (reading
 * [android.os.Build], checking the ketchum service exists) feeds [GlyphCapabilityResolver.resolve]
 * from [com.jero009.essentialisland.service.GlyphMatrixController].
 *
 * Jernej's device is the Phone (4a) Pro (13×13, no Glyph Touch) — that is the primary target.
 * Support is gated ONLY on manufacturer + system version (+ service reachability): model
 * strings pick the register target (Phone (3) vs everything else) but NEVER gate support —
 * model whitelisting bricked the feature on the real 4a Pro, whose Build.MODEL lacks "25111".
 */
data class GlyphCapability(
    val supported: Boolean,
    val matrixSize: Int,
    /** The Glyph constant NAME to register, e.g. "DEVICE_25111p"; null when unsupported. */
    val registerTarget: String?,
    /** Why the device is unsupported (stable diagnostics string); null when supported. */
    val reason: String?,
) {
    companion object {
        /** Fallback grid size — the 4a Pro's 13, so every consumer stays 4a-Pro-first. */
        const val FALLBACK_MATRIX_SIZE: Int = 13

        val UNSUPPORTED: GlyphCapability =
            GlyphCapability(false, FALLBACK_MATRIX_SIZE, null, "unsupported")
    }
}

object GlyphCapabilityResolver {
    /** App-driven frames (setAppMatrixFrame) require this phone system version or later. */
    const val MIN_SYSTEM_VERSION: Long = 20250801L

    const val TARGET_DEVICE_25111P: String = "DEVICE_25111p" // Phone (4a) Pro, 13x13, no Glyph Touch
    const val TARGET_DEVICE_23112: String = "DEVICE_23112" // Phone (3), 25x25

    private const val MANUFACTURER_NOTHING: String = "nothing"

    /**
     * The ONLY model fragment worth special-casing: the Phone (3) register target. Every other
     * Nothing device — including the Phone (4a) Pro, whose Build.MODEL does NOT contain "25111"
     * (learned on the real device) — defaults to the 4a-Pro-first target. Model strings are
     * never a support gate; they only pick the register target.
     */
    private const val PHONE3_MODEL_FRAGMENT: String = "23112"

    /**
     * Best-effort extraction of the phone system version ("20250801"-style build date) from the
     * OS version strings. Nothing OS build ids lead with the build date; the first candidate
     * with an 8+ digit leading run wins. 0L means "could not be determined" — the resolver
     * reports that as [REASON_SYSTEM_VERSION_UNKNOWN] rather than guessing.
     */
    fun systemVersionOf(vararg candidates: String?): Long {
        for (candidate in candidates) {
            val digits = candidate?.trim()?.takeWhile { it.isDigit() }.orEmpty()
            if (digits.length >= 8) return digits.toLong()
        }
        return 0L
    }

    const val REASON_SYSTEM_VERSION_UNKNOWN: String = "system_version_unknown"

    /**
     * @param manufacturer [android.os.Build.MANUFACTURER]
     * @param deviceModel [android.os.Build.MODEL]
     * @param systemVersion the phone system version (a "20250801"-style build date)
     * @param sdkPresent whether the ketchum Glyph service is reachable at all
     */
    fun resolve(
        manufacturer: String?,
        deviceModel: String?,
        systemVersion: Long,
        sdkPresent: Boolean,
    ): GlyphCapability {
        val isNothing = !manufacturer.isNullOrBlank() && manufacturer.trim().equals(MANUFACTURER_NOTHING, ignoreCase = true)
        if (!isNothing) return GlyphCapability(false, GlyphCapability.FALLBACK_MATRIX_SIZE, null, "not_nothing_device")

        // Register target only — never a support gate (the real 4a Pro's Build.MODEL does not
        // contain "25111"; model whitelisting bricked the feature on the primary device).
        val (matrixSize, target) = if (!deviceModel.isNullOrBlank() && deviceModel.contains(PHONE3_MODEL_FRAGMENT, ignoreCase = true)) {
            25 to TARGET_DEVICE_23112
        } else {
            13 to TARGET_DEVICE_25111P
        }

        if (!sdkPresent) {
            return GlyphCapability(false, matrixSize, null, "glyph_service_unavailable")
        }
        if (systemVersion == 0L) {
            return GlyphCapability(false, matrixSize, null, REASON_SYSTEM_VERSION_UNKNOWN)
        }
        if (systemVersion < MIN_SYSTEM_VERSION) {
            return GlyphCapability(false, matrixSize, null, "system_version_too_old")
        }
        return GlyphCapability(true, matrixSize, target, null)
    }
}
