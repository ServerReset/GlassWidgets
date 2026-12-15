package com.lordreset.glasswidgets.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.lordreset.glasswidgets.MainActivity
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.data.GlassesStatus
import com.lordreset.glasswidgets.data.PhotosRepository
import com.lordreset.glasswidgets.data.ProjectedGlassesRepository
import com.lordreset.glasswidgets.data.batteryLabel
import com.lordreset.glasswidgets.data.statusLine
import java.text.DateFormat
import java.util.Date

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
        val views = buildViews(context, status)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun buildViews(context: Context, status: GlassesStatus): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_glasses_status)
        views.setTextViewText(R.id.widget_battery, batteryLabel(status.batteryLevel, status.charging))
        views.setTextViewText(R.id.widget_connection, statusLine(status.availability, status.deviceName))
        views.setProgressBar(R.id.widget_battery_bar, 100, status.batteryLevel ?: 0, false)
        views.setTextViewText(
            R.id.widget_updated,
            "Updated ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(status.updatedAtEpochMs))} · Tap to open",
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppPending(context))
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshPending(context))

        val photos = PhotosRepository(context)
        photoIds.forEachIndexed { index, viewId ->
            val bitmap = status.photos.getOrNull(index)?.let { photos.thumbnail(it.uri, THUMBNAIL_PX) }
            if (bitmap != null) {
                views.setImageViewBitmap(viewId, bitmap)
            } else {
                views.setImageViewResource(viewId, R.drawable.widget_photo_placeholder)
            }
        }
        return views
    }

    private val photoIds = listOf(R.id.widget_photo_1, R.id.widget_photo_2, R.id.widget_photo_3)

    private fun openAppPending(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun refreshPending(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, WidgetRefreshReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private const val THUMBNAIL_PX = 160
}
