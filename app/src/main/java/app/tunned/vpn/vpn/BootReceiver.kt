package app.tunned.vpn.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import app.tunned.vpn.data.Store

/** Автоподключение после перезагрузки: работает, только если разрешение VPN уже было выдано. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val st = Store.state.value
        if (st.settings.autoConnectBoot && st.selected() != null && VpnService.prepare(context) == null) {
            VpnController.start(context)
        }
    }
}
