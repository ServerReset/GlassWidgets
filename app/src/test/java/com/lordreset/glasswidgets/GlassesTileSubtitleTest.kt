package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.GlassesStatusCache
import com.lordreset.glasswidgets.data.GlassesStatusCache.Snapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassesTileSubtitleTest {
    @Test
    fun `no snapshot means open status`() {
        assertEquals("Open status", GlassesStatusCache.tileSubtitle(null))
    }

    @Test
    fun `connected with battery shows the percentage`() {
        val snapshot = Snapshot(connected = true, batteryLevel = 82, updatedAtEpochMs = 1L)
        assertEquals("82% · Connected", GlassesStatusCache.tileSubtitle(snapshot))
    }

    @Test
    fun `connected without battery still says connected`() {
        val snapshot = Snapshot(connected = true, batteryLevel = null, updatedAtEpochMs = 1L)
        assertEquals("Connected", GlassesStatusCache.tileSubtitle(snapshot))
    }

    @Test
    fun `disconnected says not connected`() {
        val snapshot = Snapshot(connected = false, batteryLevel = null, updatedAtEpochMs = 1L)
        assertEquals("Not connected", GlassesStatusCache.tileSubtitle(snapshot))
    }
}
