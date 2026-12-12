package app.tunned.vpn.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.data.AppState

/** Главная страница настроек: компактный список категорий, каждая открывает отдельную страницу. */
@Composable
fun SettingsScreen(st: AppState, onOpen: (String) -> Unit) {
    val p = LocalPalette.current
    val s = st.settings
    val prov = st.providers.firstOrNull()
    val subValue = when {
        prov == null -> "Нет"
        prov.expired -> "Истекла"
        prov.exhausted -> "Трафик исчерпан"
        else -> "Активна"
    }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(bottom = 130.dp),
    ) {
        Text("Настройки", color = p.text, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 14.dp))

        TCard {
            HubRow(Icons.Rounded.Palette, Color(0xFF60A5FA), "Оформление", paletteOf(s.theme).title) { onOpen("appearance") }
        }
        Label("Соединение")
        TCard {
            HubRow(Icons.Rounded.PowerSettingsNew, Color(0xFFFBBF24), "Подключение", "Настроить") { onOpen("connection") }
            ThinDivider()
            HubRow(Icons.Rounded.Layers, Color(0xFFA78BFA), "Туннель", "${s.mtu} · ${DnsLabel(s.dns)}") { onOpen("tunnel") }
            ThinDivider()
            HubRow(Icons.Rounded.AltRoute, Color(0xFFFB923C), "Маршрутизация", if (s.routeMode == "bypass") "${st.bypassApps.size} напрямую" else "${st.vpnApps.size} через VPN") { onOpen("routing") }
            ThinDivider()
            HubRow(Icons.Rounded.AutoAwesome, Color(0xFF22D3EE), "Оптимизация", if (s.smartServer) "Smart Server" else "Выкл") { onOpen("optsettings") }
        }
        Label("Подписка")
        TCard {
            HubRow(Icons.Rounded.Payments, Color(0xFF34D399), "Подписка", subValue) { onOpen("subscription") }
            ThinDivider()
            HubRow(Icons.Rounded.Dns, Color(0xFF9CA3AF), "Провайдеры", if (s.autoUpdate) "Авто" else "Вручную") { onOpen("providers") }
            ThinDivider()
            HubRow(Icons.Rounded.Speed, Color(0xFF4ADE80), "Пинг", when (s.pingProtocol) { "icmp" -> "ICMP"; "http_get" -> "HTTP GET"; "http_head" -> "HTTP HEAD"; else -> "TCP" }) { onOpen("ping") }
        }
        Label("Прочее")
        TCard {
            HubRow(Icons.Rounded.BugReport, Color(0xFFF87171), "Диагностика") { onOpen("diag") }
            ThinDivider()
            HubRow(Icons.Rounded.Info, Color(0xFFA78BFA), "О приложении", "v2.0.0") { onOpen("about") }
        }
    }
}

fun DnsLabel(id: String): String = app.tunned.vpn.data.DnsPresets.all.firstOrNull { it.first == id }?.second ?: "DNS"
