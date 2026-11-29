/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

/**
 * Which battery alert a broadcast announces. The two the island knows: Battery Saver turning on,
 * and the battery crossing the low threshold while discharging.
 */
enum class BatteryAlertKind { SAVER_ON, LOW_BATTERY }

/**
 * One island card per discharge episode.
 *
 * The battery-saver / low-battery card must pop up once when the threshold is first crossed, and
 * then stay quiet: the system keeps re-announcing the same state while the level keeps dropping, and
 * a card popup on every 1 % step is noise. The latch re-arms only when the condition truly resets —
 * a charge session starts, the level recovers above the low threshold, or Battery Saver turns off.
 */
class BatteryAlertLatch(
    private val lowThresholdPct: Int = DEFAULT_LOW_THRESHOLD_PCT
) {
    private var saverLatched = false
    private var lowLatched = false

    /**
     * The decision for one alert. Charging always quiets the alert and re-arms both latches;
     * [BatteryAlertKind.LOW_BATTERY] re-arms once the level recovers above the threshold;
     * [BatteryAlertKind.SAVER_ON] re-arms once power saving turns off again.
     *
     * @param batteryPct current level, 0..100 (only read for the low-battery kind)
     * @param isCharging a charger is connected right now
     * @param isPowerSaveOn Battery Saver is on right now (only read for the saver kind)
     * @return true only for the first crossing of this episode
     */
    fun shouldAnnounce(
        kind: BatteryAlertKind,
        batteryPct: Int,
        isCharging: Boolean,
        isPowerSaveOn: Boolean
    ): Boolean {
        if (isCharging) {
            reset()
            return false
        }
        return when (kind) {
            BatteryAlertKind.SAVER_ON -> {
                if (!isPowerSaveOn) {
                    saverLatched = false
                    false
                } else if (saverLatched) {
                    false
                } else {
                    saverLatched = true
                    true
                }
            }
            BatteryAlertKind.LOW_BATTERY -> {
                if (batteryPct > lowThresholdPct) {
                    lowLatched = false
                    false
                } else if (lowLatched) {
                    false
                } else {
                    lowLatched = true
                    true
                }
            }
        }
    }

    /** Re-arms both alerts (a charge session began, or the episode was reset). */
    fun reset() {
        saverLatched = false
        lowLatched = false
    }

    companion object {
        const val DEFAULT_LOW_THRESHOLD_PCT = 20
    }
}
