package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.GlassesAvailability
import com.lordreset.glasswidgets.data.GlassesStatus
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
        )
        val lines = diagnosticsLines(status, projectedServiceAvailable = true, updatedLabel = "10:31 AM")
        assertEquals(
            listOf(
                "Device: Glasses",
                "Availability: Connected",
                "Battery: 82% ⚡",
                "Audio: Glasses out, Glasses mic",
                "Capabilities: audio output · camera",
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
