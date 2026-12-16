package app.tunned.vpn.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Store
import app.tunned.vpn.vpn.VpnController
import kotlinx.coroutines.launch

@Composable
fun AppRoot(onToggleVpn: () -> Unit) {
    val st by Store.state.collectAsState()
    val probes by Store.probes.collectAsState()
    val vpn by VpnController.state.collectAsState()
    val busy by Repo.busy.collectAsState()
    val p = LocalPalette.current
    val pager = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var sub by rememberSaveable { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { Repo.messages.collect { snack.showSnackbar(it) } }

    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val back: () -> Unit = { sub = if (sub == "avatar") "appearance" else "" }
    BackHandler(enabled = sub.isNotEmpty()) { back() }
    val clip = LocalClipboardManager.current
    val paste: () -> Unit = {
        val t = clip.getText()?.text
        if (t.isNullOrBlank()) showAdd = true else Repo.importText(t)
    }

    // после оплаты на сайте пользователь возвращается в приложение: если в буфере ссылка подписки — предлагаем активировать
    var offered by remember { mutableStateOf<String?>(null) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                val t = clip.getText()?.text
                offered = if (!t.isNullOrBlank() && Repo.isSubscriptionLink(t)) t else null
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }

    Box(Modifier.fillMaxSize().appBackground()) {
        Row(Modifier.fillMaxSize()) {
            if (wide && sub.isEmpty()) {
                SideRail(pager.currentPage, { i -> scope.launch { pager.animateScrollToPage(i) } }, st.providers.firstOrNull()?.title, st.settings.avatar)
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
            Crossfade(targetState = sub, animationSpec = tween(200), label = "screens") { key ->
                if (key.isEmpty()) {
                    // вкладки переключаются свайпом влево/вправо или кнопками внизу
                    HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                        when (page) {
                            0 -> HomeScreen(st, vpn, probes, onToggleVpn, onAdd = { showAdd = true }, onPaste = paste)
                            1 -> ServersScreen(st, probes, onAdd = { showAdd = true }, onOptimize = { sub = "optimize" })
                            else -> SettingsScreen(st) { sub = it }
                        }
                    }
                } else {
                    when (key) {
                        "optimize" -> OptimizeScreen(st, probes) { sub = "" }
                        "routing" -> RoutingScreen(st) { sub = "" }
                        "avatar" -> AvatarScreen(st) { sub = "appearance" }
                        "diag" -> DiagnosticsScreen { sub = "" }
                        "providers" -> ProviderSettingsScreen(st) { sub = "" }
                        "ping" -> PingSettingsScreen(st) { sub = "" }
                        "appearance" -> AppearanceScreen(st, { sub = "" }) { sub = "avatar" }
                        "connection" -> ConnectionScreen(st) { sub = "" }
                        "tunnel" -> TunnelScreen(st) { sub = "" }
                        "optsettings" -> OptimizationSettingsScreen(st, { sub = "" }) { sub = it }
                        "subscription" -> SubscriptionScreen(st) { sub = "" }
                        else -> AboutScreen(st) { sub = "" }
                    }
                }
            }
            }
        }
        if (busy > 0) {
            LinearProgressIndicator(
                Modifier.fillMaxWidth().statusBarsPadding().align(Alignment.TopCenter),
                color = p.accent, trackColor = Color.Transparent,
            )
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (sub.isEmpty()) 76.dp else 12.dp, start = 12.dp, end = 12.dp))
        offered?.let { link ->
            Row(
                Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(12.dp).fillMaxWidth()
                    .glass(RoundedCornerShape(16.dp), selected = true, strong = true).padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("В буфере ссылка подписки", color = p.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { offered = null }) { Text("Нет", color = p.sub) }
                TextButton(onClick = { offered = null; Repo.importText(link) }) { Text("Активировать", color = p.accent) }
            }
        }
        if (sub.isEmpty() && !wide) {
            BottomBar(pager.currentPage, { i -> scope.launch { pager.animateScrollToPage(i) } }, Modifier.align(Alignment.BottomCenter))
        }
        if (showAdd) AddDialog(onDismiss = { showAdd = false })
    }
}

/** Планшеты и широкие экраны: вертикальная стеклянная панель слева (основные разделы сверху, аккаунт внизу). */
@Composable
private fun SideRail(selected: Int, onSelect: (Int) -> Unit, account: String?, avatarId: String) {
    val p = LocalPalette.current
    val items = listOf<Pair<ImageVector, String>>(
        Icons.Rounded.Home to "Главная", Icons.Rounded.Dns to "Серверы", Icons.Rounded.Settings to "Настройки",
    )
    Column(
        Modifier.statusBarsPadding().navigationBarsPadding().padding(12.dp).width(88.dp).fillMaxHeight()
            .glass(RoundedCornerShape(24.dp), strong = true).padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("TUNNED", color = p.text, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
        androidx.compose.foundation.layout.Spacer(Modifier.size(14.dp))
        items.forEachIndexed { i, (icon, label) ->
            val on = i == selected
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(shape).background(if (on) p.accent.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onSelect(i) }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, null, tint = if (on) p.accent else p.sub, modifier = Modifier.size(22.dp))
                Text(label, color = if (on) p.text else p.sub, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(app.tunned.vpn.util.Avatars.of(avatarId).res), null,
            Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)),
        )
        if (account != null) Text(account, color = p.sub, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(26.dp)
    val items = listOf<Pair<ImageVector, String>>(
        Icons.Rounded.Home to "Главная", Icons.Rounded.Dns to "Серверы", Icons.Rounded.Settings to "Настройки",
    )
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp).fillMaxWidth()
            .glass(shape, strong = true).padding(4.dp),
    ) {
        items.forEachIndexed { i, (icon, label) ->
            val on = i == selected
            val itemShape = RoundedCornerShape(22.dp)
            Column(
                Modifier.weight(1f).clip(itemShape).background(if (on) p.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .then(if (on) Modifier.border(1.dp, p.accent.copy(alpha = 0.45f), itemShape) else Modifier)
                    .clickable { onSelect(i) }.padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, null, tint = if (on) p.accent else p.sub, modifier = Modifier.size(20.dp))
                Text(label, color = if (on) p.accent else p.sub, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun AddDialog(onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val clip = LocalClipboardManager.current
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = p.dialog,
        title = { Text("Добавить подписку", color = p.text, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column {
                Text("Ссылка подписки Tunned VPN: https://… или happ://, incy://", color = p.sub, fontSize = 13.sp)
                OutlinedTextField(value = text, onValueChange = { text = it }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                Row(
                    Modifier.padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).clickable { clip.getText()?.text?.let { text = it } }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ContentPaste, null, tint = p.accent, modifier = Modifier.size(18.dp))
                    Text("  Вставить из буфера", color = p.accent, fontSize = 14.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (text.isNotBlank()) Repo.importText(text); onDismiss() }) { Text("Добавить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
