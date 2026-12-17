package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.formatAddedDate
import com.lordreset.glasswidgets.data.formatBytes
import com.lordreset.glasswidgets.data.formatDuration
import com.lordreset.glasswidgets.data.gridColumnsFor
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class MediaFormattingTest {
    @Test
    fun `byte sizes scale and unknown is a dash`() {
        assertEquals("–", formatBytes(0))
        assertEquals("–", formatBytes(-4))
        assertEquals("512 B", formatBytes(512))
        assertEquals("1.5 KB", formatBytes(1536))
        assertEquals("5.0 MB", formatBytes(5L * 1024 * 1024))
        assertEquals("2.0 GB", formatBytes(2L * 1024 * 1024 * 1024))
    }

    @Test
    fun `durations are m ss or h mm ss`() {
        assertEquals("–", formatDuration(0))
        assertEquals("0:03", formatDuration(3_000))
        assertEquals("1:05", formatDuration(65_000))
        assertEquals("1:02:05", formatDuration(3_725_000))
    }

    @Test
    fun `added date is formatted in the given zone`() {
        val epoch = Instant.parse("2026-12-15T07:46:35Z").epochSecond
        assertEquals("Dec 15, 2026 · 07:46", formatAddedDate(epoch, ZoneId.of("UTC")))
        assertEquals("Dec 14, 2026 · 23:46", formatAddedDate(epoch, ZoneId.of("America/Los_Angeles")))
        assertEquals("–", formatAddedDate(0))
    }

    @Test
    fun `grid columns grow with the window width`() {
        assertEquals(3, gridColumnsFor(411f))
        assertEquals(4, gridColumnsFor(600f))
        assertEquals(4, gridColumnsFor(839f))
        assertEquals(5, gridColumnsFor(840f))
        assertEquals(5, gridColumnsFor(1280f))
    }
}
