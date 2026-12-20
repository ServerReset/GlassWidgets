package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.FRAME_OPTIONS
import com.lordreset.glasswidgets.data.frameOption
import org.junit.Assert.assertEquals
import org.junit.Test

class FramesTest {

    @Test
    fun legacyEnumNamesMigrate() {
        assertEquals("gentle_monster", frameOption("GENTLE_MONSTER").id)
        assertEquals("warby_parker", frameOption("WARBY_PARKER").id)
        assertEquals("generic", frameOption("GENERIC").id)
    }

    @Test
    fun unknownOrMissingFallsBackToFirst() {
        assertEquals(FRAME_OPTIONS.first().id, frameOption("nonsense").id)
        assertEquals(FRAME_OPTIONS.first().id, frameOption(null).id)
        assertEquals(FRAME_OPTIONS.first().id, frameOption("").id)
    }

    @Test
    fun idsAreUniqueAndStable() {
        assertEquals(FRAME_OPTIONS.size, FRAME_OPTIONS.map { it.id }.toSet().size)
        FRAME_OPTIONS.forEach { assertEquals(it, frameOption(it.id)) }
    }

    @Test
    fun everyRenderIsPresent() {
        // Three original companion-style renders plus ten pulled from the APK.
        assertEquals(13, FRAME_OPTIONS.size)
        FRAME_OPTIONS.forEach { option ->
            assert(option.drawable != 0) { "${option.id} has no drawable" }
            assert(option.label.isNotBlank()) { "${option.id} has no label" }
        }
    }
}
