package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.MediaItem
import com.lordreset.glasswidgets.data.formatAddedDate
import com.lordreset.glasswidgets.data.formatBytes
import com.lordreset.glasswidgets.data.formatDuration
import com.lordreset.glasswidgets.data.gridColumnsFor
import com.lordreset.glasswidgets.data.mediaMatches
import com.lordreset.glasswidgets.data.MediaSort
import com.lordreset.glasswidgets.data.next
import com.lordreset.glasswidgets.data.sortMedia
import com.lordreset.glasswidgets.data.viewerAfterDelete
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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

    @Test
    fun `search matches the name and the folder`() {
        val item = MediaItem("content://media/external/images/media/9", false, 1, "DCIM/Glasses/", "sunset.jpg")
        assertTrue(mediaMatches(item, "sunset"))
        assertTrue(mediaMatches(item, "SUNSET"))
        assertTrue(mediaMatches(item, "glasses"))
        assertTrue(mediaMatches(item, "dcim"))
        assertTrue(mediaMatches(item, ""))
        // the date part matches regardless of the machine's time zone
        val dated = MediaItem("u2", false, 1_800_000_000, "DCIM/Camera/", "x.jpg")
        assertTrue(mediaMatches(dated, formatAddedDate(dated.dateAddedEpochSec).substringBefore(" · ")))
        assertFalse(mediaMatches(item, "camera"))
    }

    @Test
    fun `viewer delete removes the item and clamps the index`() {
        val a = MediaItem("u1", false, 3, "p", "a.jpg")
        val b = MediaItem("u2", false, 2, "p", "b.jpg")
        val c = MediaItem("u3", false, 1, "p", "c.jpg")
        assertEquals(listOf(b, c) to 0, viewerAfterDelete(listOf(a, b, c), 0))
        assertEquals(listOf(a, c) to 1, viewerAfterDelete(listOf(a, b, c), 1))
        assertEquals(listOf(a, b) to 1, viewerAfterDelete(listOf(a, b, c), 2))
        assertEquals(emptyList<MediaItem>() to 0, viewerAfterDelete(listOf(a), 0))
    }

    @Test
    fun `sorting flips between newest and oldest`() {
        val old = MediaItem("u1", false, 1, "p", "old.jpg")
        val mid = MediaItem("u2", false, 5, "p", "mid.jpg")
        val new = MediaItem("u3", false, 9, "p", "new.jpg")
        val items = listOf(mid, old, new)
        assertEquals(listOf(new, mid, old), sortMedia(items))
        assertEquals(listOf(old, mid, new), sortMedia(items, MediaSort.OLDEST))
        assertEquals(listOf(mid, new, old), sortMedia(items, MediaSort.NAME))
        assertEquals(MediaSort.OLDEST, MediaSort.NEWEST.next())
        assertEquals(MediaSort.NAME, MediaSort.OLDEST.next())
        assertEquals(MediaSort.NEWEST, MediaSort.NAME.next())
    }
}
