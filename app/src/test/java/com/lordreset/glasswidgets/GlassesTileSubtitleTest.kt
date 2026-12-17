package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.GlassesStatusCache
import com.lordreset.glasswidgets.data.GlassesStatusCache.Snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassesTileSubtitleTest {
    private val now = 1_800_000_000_000L

    @Test
    fun `no snapshot means open status`() {
        assertEquals("Open status", GlassesStatusCache.tileSubtitle(null))
    }

    @Test
    fun `connected with battery shows the percentage`() {
        val snapshot = Snapshot(connected = true, batteryLevel = 82, updatedAtEpochMs = now)
        assertEquals("82% · Connected", GlassesStatusCache.tileSubtitle(snapshot, now))
    }

    @Test
    fun `connected without battery still says connected`() {
        val snapshot = Snapshot(connected = true, batteryLevel = null, updatedAtEpochMs = now)
        assertEquals("Connected", GlassesStatusCache.tileSubtitle(snapshot, now))
    }

    @Test
    fun `disconnected says not connected`() {
        val snapshot = Snapshot(connected = false, batteryLevel = null, updatedAtEpochMs = now)
        assertEquals("Not connected", GlassesStatusCache.tileSubtitle(snapshot, now))
    }

    @Test
    fun `old snapshot is marked stale`() {
        val old = now - 10 * 60_000
        assertEquals(
            "82% · Stale",
            GlassesStatusCache.tileSubtitle(Snapshot(connected = true, batteryLevel = 82, updatedAtEpochMs = old), now),
        )
        assertEquals(
            "Stale",
            GlassesStatusCache.tileSubtitle(Snapshot(connected = true, batteryLevel = null, updatedAtEpochMs = old), now),
        )
    }

    @Test
    fun `last seen only shows while disconnected and known`() {
        val now = 1_800_000_000_000L
        val seen = now - 2 * 3_600_000
        assertEquals(
            "Last seen 2 h ago",
            GlassesStatusCache.lastSeenLabel(Snapshot(connected = false, batteryLevel = null, updatedAtEpochMs = now, lastConnectedEpochMs = seen), now),
        )
        assertEquals(
            "",
            GlassesStatusCache.lastSeenLabel(Snapshot(connected = true, batteryLevel = null, updatedAtEpochMs = now, lastConnectedEpochMs = seen), now),
        )
        assertEquals("", GlassesStatusCache.lastSeenLabel(null, now))
    }

    @Test
    fun `tile is active only for a current connected snapshot`() {
        val now = 1_800_000_000_000L
        assertTrue(GlassesStatusCache.tileActive(Snapshot(connected = true, batteryLevel = 82, updatedAtEpochMs = now), now))
        assertFalse(GlassesStatusCache.tileActive(Snapshot(connected = true, batteryLevel = 82, updatedAtEpochMs = now - 10 * 60_000), now))
        assertFalse(GlassesStatusCache.tileActive(Snapshot(connected = false, batteryLevel = null, updatedAtEpochMs = now), now))
        assertFalse(GlassesStatusCache.tileActive(null, now))
    }
}
