package com.lordreset.glasswidgets.data

import android.net.Uri
import androidx.compose.runtime.Immutable

/** A recently imported photo, as found in the phone's media store. */
@Immutable
data class PhotoItem(val uri: Uri, val dateAddedEpochSec: Long)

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
    val photos: List<PhotoItem> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
)
