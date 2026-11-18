package com.focuseregain.app

import android.app.PendingIntent
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import java.text.DateFormat
import java.util.Date

/**
 * Quick Settings tile: one tap starts a focus session like the last one
 * ([FocusStore.startLikeLast]). With a session running, or before the first one, it opens the app.
 */
class FocusTileService : TileService() {
    companion object {
        /** Redraws the tile after a session starts or ends anywhere. */
        fun refresh(context: Context) {
            TileService.requestListeningState(context, ComponentName(context, FocusTileService::class.java))
        }

        /** Android 13+ asks the user to add the tile; false where that prompt doesn't exist. */
        fun requestAdd(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
            context.getSystemService(StatusBarManager::class.java).requestAddTileService(
                ComponentName(context, FocusTileService::class.java),
                "Start focus",
                Icon.createWithResource(context, R.drawable.ic_stat_focus),
                context.mainExecutor,
            ) {}
            return true
        }
    }

    override fun onStartListening() = draw()

    override fun onClick() {
        if (FocusStore.startLikeLast(this)) draw() else openApp()
    }

    private fun draw() {
        val tile = qsTile ?: return
        val session = FocusStore.active(this)
        tile.state = if (session != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (session != null) {
                "Until " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(session.endsAt))
            } else {
                FocusStore.last(this)?.let { BlockerService.formatMinutes(it.first) }
            }
        }
        tile.updateTile()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
