package com.lordreset.glasswidgets.data

import android.content.Context
import androidx.core.content.edit

/**
 * The last real status read, cached for surfaces that cannot load the
 * projected SDK themselves (the Quick Settings tile). Written by the widget
 * updater after each successful read, never invented.
 */
object GlassesStatusCache {
    private const val PREFS = "glasswidgets_status_cache"
    private const val KEY_CONNECTED = "connected"
    private const val KEY_BATTERY = "battery"
    private const val KEY_UPDATED = "updated"
    private const val KEY_LAST_CONNECTED = "last_connected"

    data class Snapshot(
        val connected: Boolean,
        val batteryLevel: Int?,
        val updatedAtEpochMs: Long,
        /** The last time the glasses were actually seen, kept across disconnects. */
        val lastConnectedEpochMs: Long = 0L,
    )

    fun save(context: Context, status: GlassesStatus) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastConnected = if (status.connected) {
            status.updatedAtEpochMs
        } else {
            prefs.getLong(KEY_LAST_CONNECTED, 0L)
        }
        prefs.edit {
            putBoolean(KEY_CONNECTED, status.connected)
            putInt(KEY_BATTERY, status.batteryLevel ?: -1)
            putLong(KEY_UPDATED, status.updatedAtEpochMs)
            putLong(KEY_LAST_CONNECTED, lastConnected)
        }
    }

    /** The Quick Settings subtitle for a snapshot; pure so it can be unit tested. */
    fun tileSubtitle(snapshot: Snapshot?, nowEpochMs: Long = System.currentTimeMillis()): String = when {
        snapshot == null -> "Open status"
        !snapshot.connected -> "Not connected"
        isStale(snapshot.updatedAtEpochMs, nowEpochMs) ->
            snapshot.batteryLevel?.let { "$it% · Stale" } ?: "Stale"
        snapshot.batteryLevel != null -> "${snapshot.batteryLevel}% · Connected"
        else -> "Connected"
    }

    /** Whether the tile should look active: connected and current, not stale. */
    fun tileActive(snapshot: Snapshot?, nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        snapshot?.connected == true && !isStale(snapshot.updatedAtEpochMs, nowEpochMs)

    /** "Last seen ..." for a disconnected snapshot; empty when nothing was ever seen. */
    fun lastSeenLabel(snapshot: Snapshot?, nowEpochMs: Long = System.currentTimeMillis()): String =
        if (snapshot == null || snapshot.connected || snapshot.lastConnectedEpochMs <= 0) {
            ""
        } else {
            "Last seen ${relativeAgo(snapshot.lastConnectedEpochMs, nowEpochMs)}"
        }

    fun read(context: Context): Snapshot? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_UPDATED)) return null
        return Snapshot(
            connected = prefs.getBoolean(KEY_CONNECTED, false),
            batteryLevel = prefs.getInt(KEY_BATTERY, -1).takeIf { it >= 0 },
            updatedAtEpochMs = prefs.getLong(KEY_UPDATED, 0L),
            lastConnectedEpochMs = prefs.getLong(KEY_LAST_CONNECTED, 0L),
        )
    }
}
