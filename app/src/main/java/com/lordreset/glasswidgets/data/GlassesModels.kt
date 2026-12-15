package com.lordreset.glasswidgets.data

import androidx.compose.runtime.Immutable

/**
 * One imported photo or video from the phone's media store.
 * The URI is kept as a string so the model stays constructible in JVM tests.
 */
@Immutable
data class MediaItem(
    val uri: String,
    val isVideo: Boolean,
    val dateAddedEpochSec: Long,
    val relativePath: String,
    val displayName: String,
    val sizeBytes: Long = 0,
    val durationMs: Long = 0,
)

/** Distilled from the projected device's lifecycle: disconnected, connected but idle, or worn/in use. */
enum class GlassesAvailability { DISCONNECTED, CONNECTED, IN_USE }

/**
 * Everything the app and the home-screen widget show, all of it read from the
 * Android XR projected service (or the media store for imports) - no invented values.
 */
@Immutable
data class GlassesStatus(
    val connected: Boolean = false,
    val deviceName: String? = null,
    val batteryLevel: Int? = null,
    val charging: Boolean? = null,
    val availability: GlassesAvailability = GlassesAvailability.DISCONNECTED,
    val audioDeviceNames: List<String> = emptyList(),
    /** Intrinsic capabilities reported by the projected device (stable for its lifetime). */
    val capabilityNames: List<String> = emptyList(),
    /** Newest photos and videos anywhere on the phone. */
    val recentMedia: List<MediaItem> = emptyList(),
    /** The subset that the glasses companion imported into DCIM/Glasses. */
    val glassesMedia: List<MediaItem> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
)
