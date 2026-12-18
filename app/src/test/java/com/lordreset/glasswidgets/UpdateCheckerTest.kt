package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.AppUpdateState
import com.lordreset.glasswidgets.data.UpdateChecker
import com.lordreset.glasswidgets.data.UpdateChecker.RemoteRelease
import com.lordreset.glasswidgets.data.updateStatusLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun `newer patch minor major is detected`() {
        assertTrue(UpdateChecker.isNewer("v1.1.89", "1.1.88"))
        assertTrue(UpdateChecker.isNewer("v1.2.0", "1.1.88"))
        assertTrue(UpdateChecker.isNewer("v2.0.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewer("v1.2", "1.1.88"))
    }

    @Test
    fun `equal or older is not newer`() {
        assertFalse(UpdateChecker.isNewer("v1.1.88", "1.1.88"))
        assertFalse(UpdateChecker.isNewer("v1.1.9", "1.1.10"))
        assertFalse(UpdateChecker.isNewer("v1.0.0", "1.1.88"))
    }

    @Test
    fun `suffixes compare on the numeric core`() {
        assertTrue(UpdateChecker.isNewer("v1.1.89-beta", "1.1.88"))
        assertFalse(UpdateChecker.isNewer("v1.1.88-rc1", "1.1.88"))
    }

    @Test
    fun `gate skips on debounce and snooze unless forced`() {
        val now = 1_000_000_000L
        val day = UpdateChecker.MIN_INTERVAL_MS
        assertTrue(UpdateChecker.shouldSkip(now, now - 1000, 0, force = false))
        assertFalse(UpdateChecker.shouldSkip(now, now - day - 1, 0, force = false))
        assertTrue(UpdateChecker.shouldSkip(now, 0, now + day, force = false))
        assertFalse(UpdateChecker.shouldSkip(now, now - 1000, now + day, force = true))
        assertFalse(UpdateChecker.shouldSkip(now, 0, 0, force = false))
    }

    private val release = RemoteRelease(
        tag = "v1.2.0",
        name = "GlassWidgets 1.2.0",
        body = "Notes",
        apkUrl = "https://example/GlassWidgets-1.2.0.apk",
        apkSizeBytes = 100,
    )

    @Test
    fun `status labels cover every state`() {
        assertEquals("Check now", updateStatusLabel(AppUpdateState.Idle))
        assertEquals("Checking…", updateStatusLabel(AppUpdateState.Checking))
        assertEquals("Up to date", updateStatusLabel(AppUpdateState.UpToDate))
        assertEquals("v1.2.0 available", updateStatusLabel(AppUpdateState.Available(release)))
        assertEquals("Downloading 42%", updateStatusLabel(AppUpdateState.Downloading(42)))
        assertEquals("Check failed", updateStatusLabel(AppUpdateState.Failed("offline")))
    }
}
