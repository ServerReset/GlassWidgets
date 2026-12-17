package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.GlassesAvailability
import com.lordreset.glasswidgets.data.GlassesStatus
import com.lordreset.glasswidgets.data.MediaItem
import com.lordreset.glasswidgets.data.diagnosticsLines
import org.junit.Assert.assertEquals
import org.junit.Test

class DiagnosticsTextTest {
    @Test
    fun `missing status reports none honestly`() {
        val lines = diagnosticsLines(null, projectedServiceAvailable = false, updatedLabel = "never")
        assertEquals(
            listOf(
                "Device: None reported",
                "Availability: Not connected",
                "Battery: –",
                "Audio: None reported",
                "Capabilities: –",
                "Imports: 0 from glasses, 0 recent",
                "Projected service: Not on this phone",
                "Updated: never",
            ),
            lines,
        )
    }

    @Test
    fun `connected status reports its real values`() {
        val status = GlassesStatus(
            connected = true,
            deviceName = "Glasses",
            batteryLevel = 82,
            charging = true,
            availability = GlassesAvailability.CONNECTED,
            audioDeviceNames = listOf("Glasses out", "Glasses mic"),
            capabilityNames = listOf("AUDIO_OUTPUT", "CAMERA"),
            glassesMedia = listOf(
                MediaItem("content://media/external/images/media/1", false, 2, "DCIM/Glasses/", "a.jpg"),
                MediaItem("content://media/external/video/media/2", true, 1, "DCIM/Glasses/", "b.mp4"),
            ),
            recentMedia = listOf(
                MediaItem("content://media/external/images/media/3", false, 3, "DCIM/Camera/", "c.jpg"),
            ),
        )
        val lines = diagnosticsLines(status, projectedServiceAvailable = true, updatedLabel = "10:31 AM")
        assertEquals(
            listOf(
                "Device: Glasses",
                "Availability: Connected",
                "Battery: 82% ⚡",
                "Audio: Glasses out, Glasses mic",
                "Capabilities: audio output · camera",
                "Imports: 2 from glasses, 1 recent",
                "Projected service: Available",
                "Updated: 10:31 AM",
            ),
            lines,
        )
    }

    @Test
    fun `blank audio list falls back to none`() {
        val status = GlassesStatus(audioDeviceNames = listOf(""))
        val lines = diagnosticsLines(status, projectedServiceAvailable = false, updatedLabel = "x")
        assertEquals("Audio: None reported", lines[3])
    }
}
