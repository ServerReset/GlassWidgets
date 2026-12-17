package com.lordreset.glasswidgets.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Human-readable file size; unknown sizes are a dash, never "0 B". */
fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "–"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return if (unit == 0) {
        "${value.toLong()} ${units[unit]}"
    } else {
        String.format(Locale.US, "%.1f %s", value, units[unit])
    }
}

/** m:ss or h:mm:ss for a video duration; a dash when the media store doesn't know it. */
fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0) return "–"
    val totalSeconds = durationMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

/** Import timestamp in the device's time zone, e.g. "Dec 15, 2026 · 07:46". */
fun formatAddedDate(
    epochSeconds: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    formatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm", Locale.US),
): String {
    if (epochSeconds <= 0) return "–"
    return formatter.format(Instant.ofEpochSecond(epochSeconds).atZone(zone))
}

/** Heading for a gallery date group: Today, Yesterday or the date itself. */
fun dateGroupLabel(
    epochSeconds: Long,
    nowEpochSeconds: Long = System.currentTimeMillis() / 1000,
    zone: ZoneId = ZoneId.systemDefault(),
    formatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US),
): String {
    if (epochSeconds <= 0) return "Earlier"
    val day = Instant.ofEpochSecond(epochSeconds).atZone(zone).toLocalDate()
    val today = Instant.ofEpochSecond(nowEpochSeconds).atZone(zone).toLocalDate()
    return when (day) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> formatter.format(day)
    }
}

/** Media grid columns for a window width: more room, more columns. */
fun gridColumnsFor(widthDp: Float): Int = when {
    widthDp >= 840f -> 5
    widthDp >= 600f -> 4
    else -> 3
}

/** Search matches the file name, where it lives or when it was added; a blank query matches everything. */
fun mediaMatches(item: MediaItem, query: String): Boolean =
    query.isBlank() ||
        item.displayName.contains(query, ignoreCase = true) ||
        item.relativePath.contains(query, ignoreCase = true) ||
        formatAddedDate(item.dateAddedEpochSec).contains(query, ignoreCase = true)

/** Viewer state after deleting the item at [index]: the remaining items and a clamped index. */
fun viewerAfterDelete(items: List<MediaItem>, index: Int): Pair<List<MediaItem>, Int> {
    val rest = items.filterIndexed { i, _ -> i != index }
    return rest to index.coerceIn(0, rest.lastIndex.coerceAtLeast(0))
}

/** How the media lists are ordered. */
enum class MediaSort { NEWEST, OLDEST, NAME }

/** Orders media by date or name; the next state of the toggle is [MediaSort.next]. */
fun sortMedia(items: List<MediaItem>, order: MediaSort = MediaSort.NEWEST): List<MediaItem> = when (order) {
    MediaSort.NEWEST -> items.sortedByDescending { it.dateAddedEpochSec }
    MediaSort.OLDEST -> items.sortedBy { it.dateAddedEpochSec }
    MediaSort.NAME -> items.sortedBy { it.displayName.lowercase() }
}

fun MediaSort.next(): MediaSort = when (this) {
    MediaSort.NEWEST -> MediaSort.OLDEST
    MediaSort.OLDEST -> MediaSort.NAME
    MediaSort.NAME -> MediaSort.NEWEST
}
