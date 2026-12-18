package com.lordreset.glasswidgets.data

/** Battery reading as text; an unknown reading is a dash, never a fake 0%. Charging gets its own marker. */
fun batteryLabel(percent: Int?, charging: Boolean?): String = when {
    percent == null -> "–"
    charging == true -> "${percent.coerceIn(0, 100)}% ⚡"
    else -> "${percent.coerceIn(0, 100)}%"
}

fun availabilityLabel(availability: GlassesAvailability): String = when (availability) {
    GlassesAvailability.DISCONNECTED -> "Not connected"
    GlassesAvailability.CONNECTED -> "Connected"
    GlassesAvailability.IN_USE -> "In use"
}

/** One line for the widget and dashboard: availability first, device name when we have it. */
fun statusLine(availability: GlassesAvailability, name: String?): String {
    val label = availabilityLabel(availability)
    return if (availability == GlassesAvailability.DISCONNECTED || name == null) label else "$label · $name"
}

/** One spoken sentence for the glasses speakers. */
fun statusSpeech(status: GlassesStatus, nowEpochMs: Long = System.currentTimeMillis()): String = buildString {
    append(
        when (status.availability) {
            GlassesAvailability.DISCONNECTED -> "Glasses are not connected."
            GlassesAvailability.CONNECTED -> "Glasses are connected."
            GlassesAvailability.IN_USE -> "Glasses are in use."
        },
    )
    status.batteryLevel?.let { level ->
        append(" Battery at ${level.coerceIn(0, 100)} percent")
        if (status.charging == true) append(", charging")
        append(".")
    }
    if (status.glassesMedia.isNotEmpty()) append(" ${status.glassesMedia.size} imports from the glasses.")
    status.audioDeviceNames.firstOrNull()?.let { append(" Audio on $it.") }
    if (isStale(status.updatedAtEpochMs, nowEpochMs)) append(" This reading may be out of date.")
}.trim()

/** Human-readable capability list, e.g. "audio output · camera". */
fun capabilityLabel(names: List<String>): String =
    if (names.isEmpty()) "–" else names.joinToString(" · ") { it.lowercase().replace('_', ' ') }

/** Pads a list so the widget layout always has the same number of slots. */
fun <T> paddedSlots(items: List<T>, slots: Int): List<T?> =
    List(slots) { index -> items.getOrNull(index) }

/** A status older than this is worth showing as stale in the app. */
const val STATUS_FRESH_FOR_MS = 5 * 60_000L

fun isStale(lastUpdatedEpochMs: Long, nowEpochMs: Long, freshForMs: Long = STATUS_FRESH_FOR_MS): Boolean =
    lastUpdatedEpochMs <= 0 || nowEpochMs - lastUpdatedEpochMs > freshForMs

/** A short "how long ago" label for the last time the glasses were seen. */
fun relativeAgo(epochMs: Long, nowEpochMs: Long = System.currentTimeMillis()): String {
    if (epochMs <= 0 || nowEpochMs <= epochMs) return "just now"
    val minutes = (nowEpochMs - epochMs) / 60_000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 24 * 60 -> "${minutes / 60} h ago"
        else -> "${minutes / (24 * 60)} d ago"
    }
}

/** Google's companion ships on Pixel, Samsung's "Glasses" app on Galaxy. */
val COMPANION_PACKAGES = listOf(
    "com.google.android.glasses.companion",
    "com.samsung.wearable.armanager",
)

/** The first installed companion package, or null. Pure so it can be unit tested. */
fun installedCompanion(packages: Set<String>): String? =
    COMPANION_PACKAGES.firstOrNull { it in packages }

/** A short label for the diagnostics report. */
fun companionLabel(packageName: String?): String = when (packageName) {
    null -> "None found"
    "com.google.android.glasses.companion" -> "Google (com.google.android.glasses.companion)"
    "com.samsung.wearable.armanager" -> "Samsung (com.samsung.wearable.armanager)"
    else -> packageName
}

