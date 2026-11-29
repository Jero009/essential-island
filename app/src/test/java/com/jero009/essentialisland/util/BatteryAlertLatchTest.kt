/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryAlertLatchTest {

    @Test
    fun firstLowBatteryCrossingShowsTheCard() {
        val latch = BatteryAlertLatch()
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 20, isCharging = false, isPowerSaveOn = false))
    }

    @Test
    fun subsequentPercentDropsDoNotRePop() {
        val latch = BatteryAlertLatch()
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 15, isCharging = false, isPowerSaveOn = false))
        // The system re-announces the same state on every 1% step; none of those may pop the card again.
        for (pct in 14 downTo 1) {
            assertFalse("no card at $pct%", latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, pct, isCharging = false, isPowerSaveOn = false))
        }
    }

    @Test
    fun chargingQuietsAndRearmsTheLowCard() {
        val latch = BatteryAlertLatch()
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 15, isCharging = false, isPowerSaveOn = false))
        // While charging no battery warning card shows, whatever the broadcast says.
        assertFalse(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 15, isCharging = true, isPowerSaveOn = false))
        // After the charge session a new discharge episode pops the card again — once.
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 14, isCharging = false, isPowerSaveOn = false))
        assertFalse(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 13, isCharging = false, isPowerSaveOn = false))
    }

    @Test
    fun manualResetRearms() {
        val latch = BatteryAlertLatch()
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 15, isCharging = false, isPowerSaveOn = false))
        latch.reset()
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 15, isCharging = false, isPowerSaveOn = false))
    }

    @Test
    fun recoveringAboveTheThresholdRearms() {
        val latch = BatteryAlertLatch()
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 19, isCharging = false, isPowerSaveOn = false))
        // The level climbs back above the threshold (a BATTERY_OKAY style recovery without a charger).
        assertFalse(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 21, isCharging = false, isPowerSaveOn = false))
        // Dropping below again is a new crossing and pops the card once more.
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 20, isCharging = false, isPowerSaveOn = false))
        assertFalse(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 19, isCharging = false, isPowerSaveOn = false))
    }

    @Test
    fun saverPopsOncePerSaverSession() {
        val latch = BatteryAlertLatch()
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.SAVER_ON, 20, isCharging = false, isPowerSaveOn = true))
        // Every percent that follows while saver stays on must not re-pop the card.
        for (pct in 19 downTo 5) {
            assertFalse("no saver card at $pct%", latch.shouldAnnounce(BatteryAlertKind.SAVER_ON, pct, isCharging = false, isPowerSaveOn = true))
        }
        // Saver off: the condition is gone, so the next session re-arms.
        assertFalse(latch.shouldAnnounce(BatteryAlertKind.SAVER_ON, 18, isCharging = false, isPowerSaveOn = false))
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.SAVER_ON, 18, isCharging = false, isPowerSaveOn = true))
    }

    @Test
    fun saverCardIsQuietWhileCharging() {
        val latch = BatteryAlertLatch()
        assertFalse(latch.shouldAnnounce(BatteryAlertKind.SAVER_ON, 20, isCharging = true, isPowerSaveOn = true))
        // The charge reset both latches, so the next discharge announces again.
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.SAVER_ON, 20, isCharging = false, isPowerSaveOn = true))
    }

    @Test
    fun lowAndSaverLatchesAreIndependent() {
        val latch = BatteryAlertLatch()
        // Saver turns on while the level is still high: only the saver latch holds.
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.SAVER_ON, 60, isCharging = false, isPowerSaveOn = true))
        // The saver card does not re-pop...
        assertFalse(latch.shouldAnnounce(BatteryAlertKind.SAVER_ON, 59, isCharging = false, isPowerSaveOn = true))
        // ...and the low-battery card still shows on its own first crossing.
        assertTrue(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 20, isCharging = false, isPowerSaveOn = true))
        assertFalse(latch.shouldAnnounce(BatteryAlertKind.LOW_BATTERY, 19, isCharging = false, isPowerSaveOn = true))
    }
}
