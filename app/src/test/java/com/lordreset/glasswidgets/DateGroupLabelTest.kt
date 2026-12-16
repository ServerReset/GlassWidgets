package com.lordreset.glasswidgets

import com.lordreset.glasswidgets.data.dateGroupLabel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DateGroupLabelTest {
    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-12-16T10:00:00Z").epochSecond
    private val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

    private fun label(epoch: Long) = dateGroupLabel(epoch, now, zone, formatter)

    @Test
    fun `same day is Today`() {
        assertEquals("Today", label(Instant.parse("2026-12-16T00:05:00Z").epochSecond))
    }

    @Test
    fun `previous day is Yesterday`() {
        assertEquals("Yesterday", label(Instant.parse("2026-12-15T23:59:00Z").epochSecond))
    }

    @Test
    fun `older media shows the date`() {
        assertEquals("Dec 1, 2026", label(Instant.parse("2026-12-01T08:00:00Z").epochSecond))
    }

    @Test
    fun `unknown timestamp falls back to Earlier`() {
        assertEquals("Earlier", label(0L))
    }
}
