package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.GlassesAvailability
import com.lordreset.glasswidgets.data.GlassesStatus
import com.lordreset.glasswidgets.data.MediaItem
import com.lordreset.glasswidgets.data.statusSpeech
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusSpeechTest {
    private val now = 1_800_000_000_000L
    private fun media(name: String) = MediaItem("content://media/$name", isVideo = false, 1L, "DCIM/Glasses/", name)

    @Test
    fun `disconnected with no battery says only what is known`() {
        val speech = statusSpeech(GlassesStatus(updatedAtEpochMs = now), now)
        assertEquals("Glasses are not connected.", speech)
    }

    @Test
    fun `in use with battery charging and imports is fully described`() {
        val speech = statusSpeech(
            GlassesStatus(
                connected = true,
                deviceName = "Intelligent Eyewear",
                batteryLevel = 82,
                charging = true,
                availability = GlassesAvailability.IN_USE,
                glassesMedia = listOf(media("a.jpg"), media("b.jpg")),
                audioDeviceNames = listOf("Glasses Speaker"),
                updatedAtEpochMs = now,
            ),
            now,
        )
        assertEquals(
            "Glasses are in use. Battery at 82 percent, charging. 2 imports from the glasses. Audio on Glasses Speaker.",
            speech,
        )
    }

    @Test
    fun `battery is clamped and connected without a reading is not invented`() {
        val speech = statusSpeech(
            GlassesStatus(connected = true, availability = GlassesAvailability.CONNECTED, batteryLevel = 140, updatedAtEpochMs = now),
            now,
        )
        assertTrue(speech.startsWith("Glasses are connected."))
        assertTrue(speech.contains("Battery at 100 percent"))
    }

    @Test
    fun `old reading is called out as possibly out of date`() {
        val old = now - 10 * 60_000
        val speech = statusSpeech(GlassesStatus(connected = true, availability = GlassesAvailability.CONNECTED, updatedAtEpochMs = old), now)
        assertTrue(speech.endsWith("This reading may be out of date."))
        assertFalse(statusSpeech(GlassesStatus(updatedAtEpochMs = now), now).contains("out of date"))
    }
}
