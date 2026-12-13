package app.tunned.vpn.vpn

import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.tunned.vpn.MainActivity
import app.tunned.vpn.data.Store

/** Плитка в шторке: подключение и отключение без открытия приложения. */
class TunnedTile : TileService() {
    override fun onStartListening() = refresh()

    override fun onClick() {
        when (VpnController.state.value) {
            is VpnState.On, is VpnState.Connecting -> VpnController.stop(this)
            else -> {
                if (VpnService.prepare(this) == null && Store.state.value.selected() != null) {
                    VpnController.start(this)
                } else {
                    val i = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (Build.VERSION.SDK_INT >= 34) {
                        startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE))
                    } else {
                        @Suppress("DEPRECATION") startActivityAndCollapse(i)
                    }
                }
            }
        }
        refresh()
    }

    private fun refresh() {
        val t = qsTile ?: return
        val on = VpnController.state.value is VpnState.On
        t.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        t.label = "Tunned"
        if (Build.VERSION.SDK_INT >= 29) t.subtitle = if (on) "Подключено" else "Отключено"
        t.updateTile()
    }
}
