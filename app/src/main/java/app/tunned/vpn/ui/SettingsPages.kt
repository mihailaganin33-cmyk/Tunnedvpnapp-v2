package app.tunned.vpn.ui

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.R
import app.tunned.vpn.data.APP_VERSION
import app.tunned.vpn.data.AppState
import app.tunned.vpn.data.DnsPresets
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Store
import app.tunned.vpn.util.Avatars
import app.tunned.vpn.util.Fmt
import app.tunned.vpn.vpn.TunnedTile

@Composable
private fun Page(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 40.dp)) {
        ScreenTitle(title, onBack)
        content()
    }
}

// ---------------- Оформление ----------------
@Composable
fun AppearanceScreen(st: AppState, onBack: () -> Unit, onAvatar: () -> Unit) {
    val p = LocalPalette.current
    val s = st.settings
    val sel = st.selected()
    Page("Оформление", onBack) {
        Spacer(Modifier.height(14.dp))
        // живой предпросмотр текущей темы
        TCard {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("TUNNED", color = p.accent, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                    Row(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(p.chip).padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(Good))
                        Spacer(Modifier.width(6.dp))
                        Text("Защищено", color = p.text, fontSize = 12.sp)
                    }
                }
                Row(
                    Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.chip).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(painterResource(Avatars.of(s.avatar).res), null, Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Подключено", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(sel?.title ?: "Сервер", color = p.sub, fontSize = 12.sp)
                    }
                    Text(sel?.flag ?: "", fontSize = 24.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val sysDark = androidx.compose.foundation.isSystemInDarkTheme()
        listOf("glass", "system", "black", "white", "blue").forEach { id ->
            val pal = resolvePalette(id, sysDark)
            val on = id == s.theme
            val (icon, desc, tint) = when (id) {
                "glass" -> Triple(Icons.Rounded.WaterDrop, "Фирменная: матовое стекло, холодные голубые тона", Color(0xFFD7E5ED))
                "system" -> Triple(Icons.Rounded.AutoAwesome, "Следует за системной темой", Color(0xFF60A5FA))
                "white" -> Triple(Icons.Rounded.LightMode, "Чистый светлый, белые карточки", Color(0xFFFBBF24))
                "blue" -> Triple(Icons.Rounded.DarkMode, "Тёмная с синими деталями", Color(0xFF60A5FA))
                else -> Triple(Icons.Rounded.DarkMode, "Глубокий чёрный", Color(0xFF818CF8))
            }
            TCard(selected = on, onClick = { Store.updateSettings { it.copy(theme = id) } }, modifier = Modifier.padding(bottom = 8.dp)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(tint.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(themeTitle(id), color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(desc, color = p.sub, fontSize = 12.sp)
                    }
                    listOf(pal.bg, pal.card, pal.accent).forEach { c ->
                        Box(Modifier.padding(end = 3.dp).size(15.dp).clip(CircleShape).background(c).border(1.dp, p.border, CircleShape))
                    }
                    if (on) Icon(Icons.Rounded.Check, null, tint = p.accent, modifier = Modifier.padding(start = 4.dp).size(18.dp))
                }
            }
        }
        Label("Дополнительно")
        TCard {
            SettingRow(
                "Аватар", "Иконка в приложении и на рабочем столе", onClick = onAvatar,
                leading = { Image(painterResource(Avatars.of(s.avatar).res), null, Modifier.size(38.dp).clip(RoundedCornerShape(11.dp))) },
            )
        }
    }
}

// ---------------- Подключение ----------------
@Composable
fun ConnectionScreen(st: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val s = st.settings
    Page("Подключение", onBack) {
        Label("Плитка в шторке")
        TCard {
            SettingRow("Добавить плитку в шторку", "Подключение и отключение без открытия приложения", onClick = {
                if (Build.VERSION.SDK_INT >= 33) {
                    ctx.getSystemService(StatusBarManager::class.java).requestAddTileService(
                        ComponentName(ctx, TunnedTile::class.java), "Tunned",
                        AndroidIcon.createWithResource(ctx, R.drawable.ic_stat_vpn), ctx.mainExecutor,
                    ) { }
                } else {
                    Repo.messages.tryEmit("Потяните шторку, нажмите «изменить» и перетащите плитку Tunned")
                }
            })
        }
        Label("Автоматизация")
        TCard {
            SwitchRow("Автоподключение", "Подключаться при запуске приложения", s.autoConnect) { v -> Store.updateSettings { it.copy(autoConnect = v) } }
            Divider()
            SwitchRow("Автоподключение при загрузке", "Подключаться после включения устройства (нужно разрешение VPN, выданное раньше)", s.autoConnectBoot) { v -> Store.updateSettings { it.copy(autoConnectBoot = v) } }
            Divider()
            SwitchRow("Отключать при блокировке", "Разрывать соединение при блокировке экрана", s.disconnectOnLock) { v -> Store.updateSettings { it.copy(disconnectOnLock = v) } }
        }
        Label("Защита")
        TCard {
            SwitchRow("Kill Switch", "Если туннель оборвался, интернет блокируется до ручного отключения или переподключения", s.killSwitch) { v -> Store.updateSettings { it.copy(killSwitch = v) } }
            Divider()
            SettingRow("Системная блокировка", "Android: «Всегда включённый VPN» и «Блокировать без VPN» — надёжнее, включается в системе", onClick = {
                runCatching { ctx.startActivity(Intent(AndroidSettings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            })
        }
        Text(
            "Kill Switch работает, пока запущено приложение. От полной утечки при перезагрузке или сбое процесса защищает только системный режим.",
            color = p.sub, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        )
    }
}

// ---------------- Туннель ----------------
@Composable
fun TunnelScreen(st: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val s = st.settings
    Page("Туннель", onBack) {
        Label("Сеть")
        TCard {
            SwitchRow("Разрешить LAN", "Исключить локальную сеть (10.x, 172.16–31.x, 192.168.x) из туннеля", s.allowLan) { v -> Store.updateSettings { it.copy(allowLan = v) } }
            Divider()
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text("MTU", color = p.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text("Уменьшите, если часть сайтов не открывается", color = p.sub, fontSize = 13.sp)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1280, 1400, 1500).forEach { m -> Chip("$m", s.mtu == m) { Store.updateSettings { it.copy(mtu = m) } } }
                }
            }
        }
        Label("DNS")
        TCard {
            DnsPresets.all.forEachIndexed { i, (id, name, ips) ->
                if (i > 0) Divider()
                OptionRow(name, ips.joinToString(", "), s.dns == id) { Store.updateSettings { it.copy(dns = id) } }
            }
        }
        Label("Гео-данные (GeoIP / GeoSite)")
        TCard {
            SettingRow(
                "Правила маршрутизации", "Loyalsoldier/v2ray-rules-dat · ${app.tunned.vpn.core.GeoFiles.status(ctx)}", "Обновить",
                { Repo.updateGeo(ctx) },
            )
        }
        Text(
            "Файлы скачиваются на устройство один раз, обновляются раз в 14 дней при запуске или вручную — переустановка не нужна. Изменения применяются при следующем подключении. Ядро: Xray-core.",
            color = p.sub, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        )
    }
}

// ---------------- Оптимизация (настройки) ----------------
@Composable
fun OptimizationSettingsScreen(st: AppState, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val p = LocalPalette.current
    val s = st.settings
    Page("Оптимизация", onBack) {
        Spacer(Modifier.height(12.dp))
        SecondaryButton("Сравнить серверы и найти лучший", onClick = { onOpen("optimize") })
        Label("Автоматизация")
        TCard {
            SwitchRow("Smart Server", "Менять сервер при устойчивом ухудшении связи (с проверкой стабильности и защитой от «перескоков»)", s.smartServer) { v -> Store.updateSettings { it.copy(smartServer = v) } }
            Divider()
            SwitchRow("Автооптимизация", "Перед каждым подключением выбирать лучший сервер", s.autoBest) { v -> Store.updateSettings { it.copy(autoBest = v) } }
        }
        Label("Проверка соединения")
        TCard {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text("Интервал проверки", color = p.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 20, 30, 60, 120).forEach { v -> Chip("$v с", s.checkSec == v) { Store.updateSettings { it.copy(checkSec = v) } } }
                }
            }
            Divider()
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text("Проб на сервер", color = p.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text("Для сравнения серверов и выбора лучшего", color = p.sub, fontSize = 13.sp)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 8, 10).forEach { v -> Chip("$v", s.samples == v) { Store.updateSettings { it.copy(samples = v) } } }
                }
            }
        }
        Label("При потере соединения")
        TCard {
            OptionRow("Переподключать", "Перезапустить туннель", s.onLoss == "reconnect") { Store.updateSettings { it.copy(onLoss = "reconnect") } }
            Divider()
            OptionRow("Отключать VPN", "С Kill Switch — заблокировать трафик", s.onLoss == "disconnect") { Store.updateSettings { it.copy(onLoss = "disconnect") } }
            Divider()
            OptionRow("Ничего не делать", null, s.onLoss == "none") { Store.updateSettings { it.copy(onLoss = "none") } }
        }
        Text(
            "Ручной выбор сервера всегда доступен на вкладке «Серверы». Smart Server: пауза 5 минут между переключениями, не больше трёх за 30 минут.",
            color = p.sub, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        )
    }
}

// ---------------- Подписка ----------------
@Composable
fun SubscriptionScreen(st: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    val prov = st.providers.firstOrNull()
    Page("Подписка", onBack) {
        Spacer(Modifier.height(14.dp))
        if (prov == null) {
            TCard {
                Column(Modifier.padding(18.dp)) {
                    Text("Подписка не активирована", color = p.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Оформите подписку на сайте Tunned VPN, затем скопируйте ссылку подписки и нажмите «Вставить».", color = p.sub, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        } else {
            val (status, color) = when {
                prov.expired -> "Срок действия истёк" to Bad
                prov.exhausted -> "Трафик исчерпан" to Bad
                else -> "Подписка действует" to Good
            }
            TCard {
                Column(Modifier.padding(18.dp)) {
                    Text(prov.title, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(8.dp))
                        Text(status, color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                    Text(
                        if (prov.expire > 0) "Действует до ${Fmt.date(prov.expire * 1000)}" else "Без ограничения по сроку",
                        color = p.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp),
                    )
                    Text(
                        "Трафик: ${Fmt.gb(prov.used)} / ${if (prov.total > 0) Fmt.gb(prov.total) else "∞"}",
                        color = p.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp),
                    )
                    Text("Проверено: ${Fmt.date(prov.updatedAt)} · серверов: ${prov.servers.size}", color = p.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                    if (prov.announce.isNotBlank()) Text(prov.announce, color = p.sub, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(if (prov == null) "Купить подписку" else "Сайт и оплата", onClick = { Repo.openSite(ctx) })
        Spacer(Modifier.height(10.dp))
        SecondaryButton("Поддержка (Telegram)", onClick = { Repo.openUrl(ctx, app.tunned.vpn.data.TunnedPolicy.SUPPORT_URL) })
        Spacer(Modifier.height(10.dp))
        SecondaryButton("Вставить подписку из буфера", onClick = {
            val t = clip.getText()?.text
            if (t.isNullOrBlank()) Repo.messages.tryEmit("Буфер обмена пуст") else Repo.importText(t)
        })
        if (prov != null && prov.url.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            SecondaryButton("Проверить и обновить", onClick = { Repo.refresh(prov.id) })
            Spacer(Modifier.height(10.dp))
            Text(
                "Удалить подписку", color = Bad, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { Repo.delete(prov.id) }.padding(14.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        Text(
            "Клиент принимает только подписки Tunned VPN. Срок и трафик берутся из ответа сервера подписки при каждой проверке.",
            color = p.sub, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 4.dp, top = 12.dp),
        )
    }
}

// ---------------- О приложении ----------------
@Composable
fun AboutScreen(st: AppState, onBack: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    Page("О приложении", onBack) {
        Spacer(Modifier.height(14.dp))
        TCard {
            SettingRow("Версия", value = APP_VERSION)
            Divider()
            SettingRow("Ядро", value = "Xray-core")
            Divider()
            SettingRow("Схемы ссылок", value = "tunned://  happ://  incy://")
            Divider()
            SettingRow("Подписки", value = "только Tunned VPN")
            Divider()
            SettingRow("Гео-данные", value = "Loyalsoldier")
        }
        Text(
            "Ссылки вида happ://add/<ссылка> и incy://… открываются в приложении и добавляют подписку, если она выдана Tunned VPN. " +
                "Гео-данные (GeoIP/GeoSite) — Loyalsoldier/v2ray-rules-dat (на основе v2fly/domain-list-community и др.); скачиваются на устройство, в APK не входят.",
            color = p.sub, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 4.dp, top = 10.dp),
        )
        Label("Данные")
        TCard {
            SettingRow("Сбросить настройки", "Удалить подписку, избранное и правила", onClick = { Repo.reset(ctx) })
        }
    }
}
