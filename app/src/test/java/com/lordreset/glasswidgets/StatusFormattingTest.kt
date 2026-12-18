package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.GlassesAvailability
import com.lordreset.glasswidgets.data.availabilityLabel
import com.lordreset.glasswidgets.data.batteryLabel
import com.lordreset.glasswidgets.data.capabilityLabel
import com.lordreset.glasswidgets.data.companionLabel
import com.lordreset.glasswidgets.data.installedCompanion
import com.lordreset.glasswidgets.data.isStale
import com.lordreset.glasswidgets.data.relativeAgo
import com.lordreset.glasswidgets.data.paddedSlots
import com.lordreset.glasswidgets.data.statusLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusFormattingTest {
    @Test
    fun `battery label clamps never invents and marks charging`() {
        assertEquals("82%", batteryLabel(82, charging = false))
        assertEquals("82% ⚡", batteryLabel(82, charging = true))
        assertEquals("100%", batteryLabel(150, charging = false))
        assertEquals("0%", batteryLabel(-5, charging = false))
        assertEquals("–", batteryLabel(null, charging = null))
    }

    @Test
    fun `availability labels cover every lifecycle state`() {
        assertEquals("Not connected", availabilityLabel(GlassesAvailability.DISCONNECTED))
        assertEquals("Connected", availabilityLabel(GlassesAvailability.CONNECTED))
        assertEquals("In use", availabilityLabel(GlassesAvailability.IN_USE))
    }

    @Test
    fun `status line adds the device name only when available`() {
        assertEquals("Not connected", statusLine(GlassesAvailability.DISCONNECTED, "Intelligent Eyewear"))
        assertEquals("Connected · Intelligent Eyewear", statusLine(GlassesAvailability.CONNECTED, "Intelligent Eyewear"))
        assertEquals("In use", statusLine(GlassesAvailability.IN_USE, null))
    }

    @Test
    fun `padded slots pad and truncate`() {
        assertEquals(listOf("a", "b", null), paddedSlots(listOf("a", "b"), 3))
        assertEquals(listOf("a", "b"), paddedSlots(listOf("a", "b", "c"), 2))
        assertEquals(listOf(null, null), paddedSlots(emptyList<String>(), 2))
    }

    @Test
    fun `capability label joins and normalises names`() {
        assertEquals("–", capabilityLabel(emptyList()))
        assertEquals("audio output · camera", capabilityLabel(listOf("AUDIO_OUTPUT", "Camera")))
    }

    @Test
    fun `staleness follows the freshness window`() {
        val now = 1_000_000L
        assertFalse(isStale(now - 1_000, now))
        assertTrue(isStale(now - 10 * 60_000, now))
        assertTrue(isStale(0, now))
    }

    @Test
    fun `relative time reads minutes, hours and days`() {
        val now = 1_800_000_000_000L
        assertEquals("just now", relativeAgo(now - 10_000, now))
        assertEquals("5 min ago", relativeAgo(now - 5 * 60_000, now))
        assertEquals("2 h ago", relativeAgo(now - 2 * 3_600_000, now))
        assertEquals("3 d ago", relativeAgo(now - 3 * 86_400_000, now))
        assertEquals("just now", relativeAgo(0, now))
    }

    @Test
    fun `companion detection and labels`() {
        assertEquals(
            "com.google.android.glasses.companion",
            installedCompanion(setOf("com.google.android.glasses.companion", "com.samsung.wearable.armanager")),
        )
        assertEquals("com.samsung.wearable.armanager", installedCompanion(setOf("com.samsung.wearable.armanager")))
        assertNull(installedCompanion(emptySet()))
        assertEquals("None found", companionLabel(null))
        assertEquals("Google (com.google.android.glasses.companion)", companionLabel("com.google.android.glasses.companion"))
        assertEquals("Samsung (com.samsung.wearable.armanager)", companionLabel("com.samsung.wearable.armanager"))
    }
}
