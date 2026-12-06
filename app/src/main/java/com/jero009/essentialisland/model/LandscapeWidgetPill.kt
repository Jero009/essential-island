/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.jero009.essentialisland.model

/** Whether the collapsed pill is on the island in landscape: a card is there (the idle widget pill is gone). */
fun pillOnIsland(hasCards: Boolean, widgetPill: Boolean = false): Boolean = hasCards || widgetPill
