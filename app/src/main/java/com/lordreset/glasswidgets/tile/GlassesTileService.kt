package com.lordreset.glasswidgets.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.lordreset.glasswidgets.MainActivity
import com.lordreset.glasswidgets.data.GlassesStatusCache
import com.lordreset.glasswidgets.R

/** Quick Settings tile: one tap from anywhere opens the glasses status. */
class GlassesTileService : TileService() {
    override fun onStartListening() {
        val snapshot = GlassesStatusCache.read(this)
        qsTile?.apply {
            label = "Glasses"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = GlassesStatusCache.tileSubtitle(snapshot)
            }
            state = if (GlassesStatusCache.tileActive(snapshot)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            icon = Icon.createWithResource(this@GlassesTileService, R.drawable.ic_glasses_hero)
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
