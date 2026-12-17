package com.lordreset.glasswidgets.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.lordreset.glasswidgets.MainActivity
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.data.GlassesStatus
import com.lordreset.glasswidgets.data.MediaRepository
import com.lordreset.glasswidgets.data.ProjectedGlassesRepository
import com.lordreset.glasswidgets.data.FrameChoice
import com.lordreset.glasswidgets.data.GlassesStatusCache
import com.lordreset.glasswidgets.data.SettingsStore
import com.lordreset.glasswidgets.data.batteryLabel
import com.lordreset.glasswidgets.data.formatDuration
import com.lordreset.glasswidgets.data.hasMediaPermission
import com.lordreset.glasswidgets.data.isStale
import com.lordreset.glasswidgets.data.statusLine
import java.text.DateFormat
import java.util.Date
import androidx.core.net.toUri

/**
 * Builds and pushes the glasses status RemoteViews to every placed widget.
 * Bitmaps are thumbnailed small on purpose: a RemoteViews transaction is
 * capped by the binder limit, and a full-size import would blow it.
 */
object GlassesWidgetUpdater {

    suspend fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, GlassesStatusWidget::class.java))
        if (ids.isEmpty()) return
        val status = ProjectedGlassesRepository(context).load()
        GlassesStatusCache.save(context, status)
        val views = buildViews(context, status)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun buildViews(context: Context, status: GlassesStatus): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_glasses_status)
        val frame = SettingsStore(context).settings.value.frame
        views.setImageViewResource(
            R.id.widget_glasses,
            when (frame) {
                FrameChoice.GENTLE_MONSTER -> R.drawable.glasses_gm
                FrameChoice.WARBY_PARKER -> R.drawable.glasses_wp
                FrameChoice.GENERIC -> R.drawable.generic_glasses
            },
        )
        views.setTextViewText(R.id.widget_battery, batteryLabel(status.batteryLevel, status.charging))
        val lastSeen = GlassesStatusCache.lastSeenLabel(GlassesStatusCache.read(context))
        views.setTextViewText(
            R.id.widget_connection,
            statusLine(status.availability, status.deviceName) + if (lastSeen.isEmpty()) "" else " · $lastSeen",
        )
        views.setProgressBar(R.id.widget_battery_bar, 100, status.batteryLevel ?: 0, false)

        val importCount = status.glassesMedia.size
        views.setTextViewText(
            R.id.widget_updated,
            WidgetHints.updatedLine(
                updatedLabel = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(status.updatedAtEpochMs)),
                importCount = importCount,
                stale = isStale(status.updatedAtEpochMs, System.currentTimeMillis()),
            ),
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppPending(context))
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshPending(context))
        views.setOnClickPendingIntent(R.id.widget_speak, speakPending(context))
        views.setOnClickPendingIntent(R.id.widget_gemini, geminiPending(context))
        views.setContentDescription(R.id.widget_refresh, "Refresh glasses status")
        views.setContentDescription(R.id.widget_speak, "Speak glasses status")
        views.setContentDescription(R.id.widget_gemini, "Ask Gemini")

        val repository = MediaRepository(context)
        // Prefer the glasses' own imports in the strip; fall back to the newest media overall.
        val strip = status.glassesMedia.ifEmpty { status.recentMedia }
        if (strip.isEmpty()) {
            // Nothing to show: say why instead of three empty boxes.
            views.setViewVisibility(R.id.widget_photo_row, View.GONE)
            views.setViewVisibility(R.id.widget_media_hint, View.VISIBLE)
            views.setTextViewText(R.id.widget_media_hint, WidgetHints.mediaHintText(hasMediaPermission(context)))
        } else {
            views.setViewVisibility(R.id.widget_photo_row, View.VISIBLE)
            views.setViewVisibility(R.id.widget_media_hint, View.GONE)
        }
        slots.forEachIndexed { index, (imageId, badgeId) ->
            val item = strip.getOrNull(index)
            val bitmap = item?.let { repository.thumbnail(it.uri.toUri(), THUMBNAIL_PX) }
            if (bitmap != null) {
                views.setImageViewBitmap(imageId, bitmap)
            } else {
                views.setImageViewResource(imageId, R.drawable.widget_photo_placeholder)
            }
            if (item != null) {
                views.setOnClickPendingIntent(imageId, mediaPending(context, item.uri, index + 10))
            }
            if (item?.isVideo == true) {
                views.setTextViewText(badgeId, formatDuration(item.durationMs))
                views.setViewVisibility(badgeId, View.VISIBLE)
            } else {
                views.setViewVisibility(badgeId, View.GONE)
            }
            views.setContentDescription(
                imageId,
                when {
                    item == null -> "No import yet"
                    item.isVideo -> "Video import: ${item.displayName}"
                    else -> "Photo import: ${item.displayName}"
                },
            )
        }
        return views
    }

    private val slots = listOf(
        R.id.widget_photo_1 to R.id.widget_photo_1_badge,
        R.id.widget_photo_2 to R.id.widget_photo_2_badge,
        R.id.widget_photo_3 to R.id.widget_photo_3_badge,
    )

    private fun openAppPending(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Opens the app on one specific import (thumbnail tap in the widget). */
    private fun mediaPending(context: Context, uri: String, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_SHORTCUT, "media")
                .putExtra(MainActivity.EXTRA_MEDIA_URI, uri),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun refreshPending(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, WidgetRefreshReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun speakPending(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            2,
            Intent(context, SpeakReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun geminiPending(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            3,
            Intent(context, GeminiReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private const val THUMBNAIL_PX = 160
}
