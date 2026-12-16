package app.tunned.vpn

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Store
import app.tunned.vpn.ui.AppRoot
import app.tunned.vpn.ui.TunnedTheme
import app.tunned.vpn.ui.resolvePalette
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import app.tunned.vpn.vpn.VpnController
import app.tunned.vpn.vpn.VpnState

class MainActivity : ComponentActivity() {
    private val vpnPermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK) VpnController.start(this)
    }
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        handleIntent(intent)
        Repo.onAppOpen()
        val set = Store.state.value
        if (set.settings.autoConnect && set.selected() != null && VpnController.state.value is VpnState.Off &&
            VpnService.prepare(this) == null
        ) VpnController.start(this)

        setContent {
            val st by Store.state.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkIcons = resolvePalette(st.settings.theme, systemDark).darkIcons
            LaunchedEffect(darkIcons) {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (darkIcons) SystemBarStyle.light(transparent, transparent) else SystemBarStyle.dark(transparent)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            // плавная смена темы: старая и новая темы кросс-фейдятся
            Crossfade(targetState = st.settings.theme to systemDark, animationSpec = tween(350), label = "theme") { (theme, _) ->
                TunnedTheme(theme) { AppRoot(onToggleVpn = ::toggleVpn) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** happ://add/<url>, incy://…, tunned://…, vless://… — всё уходит в импорт. */
    private fun handleIntent(i: Intent?) {
        val data = i?.dataString ?: return
        Repo.importText(data)
        i.data = null
    }

    private fun toggleVpn() {
        when (VpnController.state.value) {
            is VpnState.On, is VpnState.Connecting -> VpnController.stop(this)
            else -> {
                val ask = VpnService.prepare(this)
                if (ask != null) vpnPermission.launch(ask) else VpnController.start(this)
            }
        }
    }
}
