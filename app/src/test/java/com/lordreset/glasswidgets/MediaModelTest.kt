package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.MediaItem
import com.lordreset.glasswidgets.data.isGlassesPath
import com.lordreset.glasswidgets.data.withoutGlassesImports
import com.lordreset.glasswidgets.data.dedupeBy
import com.lordreset.glasswidgets.data.mergeRecent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaModelTest {
    private fun item(name: String, date: Long, video: Boolean = false, path: String = "DCIM/Camera/") =
        MediaItem("content://media/external/${if (video) "video" else "images"}/media/$name", video, date, path, name)

    @Test
    fun `recent media merges images and videos newest first and caps`() {
        val img1 = item("img1.jpg", 30)
        val img2 = item("img2.jpg", 10)
        val vid = item("vid.mp4", 20, video = true)
        assertEquals(listOf(img1, vid, img2), mergeRecent(listOf(img1, img2), listOf(vid), limit = 10))
        assertEquals(listOf(img1, vid), mergeRecent(listOf(img1, img2), listOf(vid), limit = 2))
        assertEquals(emptyList<MediaItem>(), mergeRecent(emptyList(), emptyList(), limit = 3))
        assertEquals(emptyList<MediaItem>(), mergeRecent(listOf(img1), listOf(vid), limit = 0))
    }

    @Test
    fun `glasses imports are not repeated in the recent list`() {
        val glasses = listOf(item("from_glasses.jpg", 200, path = "DCIM/Glasses/"))
        val camera = item("camera.jpg", 100)
        val result = withoutGlassesImports(listOf(glasses.first(), camera), glasses)
        assertEquals(listOf(camera), result)
    }

    @Test
    fun `recent list is untouched when there are no glasses imports`() {
        val camera = item("camera.jpg", 100)
        assertEquals(listOf(camera), withoutGlassesImports(listOf(camera), emptyList()))
    }

    @Test
    fun `glasses folder is recognised with and without a trailing slash`() {
        assertTrue(isGlassesPath("DCIM/Glasses/"))
        assertTrue(isGlassesPath("DCIM/Glasses"))
        assertTrue(isGlassesPath("DCIM/Glasses/subfolder/"))
        assertFalse(isGlassesPath("DCIM/Camera/"))
        assertFalse(isGlassesPath("DCIM/GlassesOld/"))
        assertFalse(isGlassesPath("Pictures/"))
    }

    @Test
    fun `merge puts photos and videos in one newest-first list`() {
        val images = listOf(item("a.jpg", 30), item("b.jpg", 10))
        val videos = listOf(item("c.mp4", 20, video = true), item("d.mp4", 5, video = true))
        val merged = mergeRecent(images, videos, limit = 10)
        assertEquals(listOf("a.jpg", "c.mp4", "b.jpg", "d.mp4"), merged.map { it.displayName })
    }

    @Test
    fun `merge caps to the requested limit`() {
        val merged = mergeRecent((1..10).map { item("$it.jpg", it.toLong()) }, emptyList(), limit = 3)
        assertEquals(listOf("10.jpg", "9.jpg", "8.jpg"), merged.map { it.displayName })
    }

    @Test
    fun `merge keeps video flags`() {
        val merged = mergeRecent(listOf(item("a.jpg", 2)), listOf(item("v.mp4", 1, video = true)), limit = 5)
        assertEquals(listOf(false, true), merged.map { it.isVideo })
    }

    @Test
    fun `zero limit returns nothing`() {
        assertTrue(mergeRecent(listOf(item("a.jpg", 1)), listOf(item("v.mp4", 2, video = true)), 0).isEmpty())
    }

    @Test
    fun `dedupe keeps the first item per key`() {
        val items = listOf("a:1", "b:2", "a:3", "c:4")
        assertEquals(listOf("a:1", "b:2", "c:4"), dedupeBy(items) { it.substringBefore(":") })
        assertEquals(items, dedupeBy(items) { it })
    }
}
