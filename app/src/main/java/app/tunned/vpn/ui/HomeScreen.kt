package app.tunned.vpn.ui

import android.net.TrafficStats
import android.os.Process
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.R
import app.tunned.vpn.data.APP_VERSION
import app.tunned.vpn.data.AppState
import app.tunned.vpn.data.Probe
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Store
import app.tunned.vpn.util.Fmt
import app.tunned.vpn.vpn.VpnController
import app.tunned.vpn.vpn.VpnState
import kotlinx.coroutines.delay

/** Главный экран в стиле INCY: скорость, таймер, кнопка подключения, текущий сервер и панель провайдера со списком серверов. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    st: AppState,
    vpn: VpnState,
    probes: Map<String, Probe>,
    onToggle: () -> Unit,
    onAdd: () -> Unit,
    onPaste: () -> Unit,
) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val pinging by Repo.pinging.collectAsState()
    val pending by Store.pending.collectAsState()
    val busy by Repo.busy.collectAsState()
    val sel = st.selected()
    val prov = st.providers.firstOrNull { pr -> pr.servers.any { it.id == sel?.id } } ?: st.providers.firstOrNull()
    val blocked = prov != null && (prov.expired || prov.exhausted)

    var up by remember { mutableLongStateOf(0L) }
    var down by remember { mutableLongStateOf(0L) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var sumUp by remember { mutableLongStateOf(0L) }
    var sumDown by remember { mutableLongStateOf(0L) }
    val latency by VpnController.latency.collectAsState()
    LaunchedEffect(vpn) {
        val v = vpn
        if (v is VpnState.On) {
            val uid = Process.myUid()
            var lastTx = TrafficStats.getUidTxBytes(uid)
            var lastRx = TrafficStats.getUidRxBytes(uid)
            while (true) {
                elapsed = System.currentTimeMillis() - v.since
                delay(1000)
                val tx = TrafficStats.getUidTxBytes(uid)
                val rx = TrafficStats.getUidRxBytes(uid)
                up = (tx - lastTx).coerceAtLeast(0)
                down = (rx - lastRx).coerceAtLeast(0)
                sumUp += up
                sumDown += down
                lastTx = tx
                lastRx = rx
            }
        } else {
            up = 0; down = 0; elapsed = 0; sumUp = 0; sumDown = 0
        }
    }
    val upA by animateFloatAsState(up.toFloat(), tween(600), label = "up")
    val downA by animateFloatAsState(down.toFloat(), tween(600), label = "down")

    PullToRefreshBox(isRefreshing = pinging > 0, onRefresh = { Repo.ping(st.servers) }, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(bottom = 96.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("TUNNED", color = p.accent, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(8.dp))
                Text("v$APP_VERSION", color = p.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                RoundBtn(Icons.Rounded.Add, onAdd)
            }

            if (prov == null) {
                Spacer(Modifier.height(18.dp))
                OfferCard(onBuy = { Repo.openSite(ctx) }, onPaste = onPaste)
                return@Column
            }

            Row(Modifier.fillMaxWidth().padding(top = 16.dp, start = 4.dp, end = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Stat(Icons.Rounded.ArrowUpward, Fmt.speed(upA.toLong()), p.accent)
                Stat(Icons.Rounded.Schedule, Fmt.time(elapsed), p.sub)
                Stat(Icons.Rounded.ArrowDownward, Fmt.speed(downA.toLong()), Color(0xFFA78BFA))
            }

            if (vpn is VpnState.On) {
                Text(
                    "За сессию: ↓ ${Fmt.bytes(sumDown)} · ↑ ${Fmt.bytes(sumUp)}", color = p.sub, fontSize = 11.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
            Box(Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
                ConnectButton(vpn, pinging > 0, onClick = {
                    when {
                        prov.expired -> Repo.messages.tryEmit("Срок подписки истёк — продлите подписку")
                        prov.exhausted -> Repo.messages.tryEmit("Трафик подписки исчерпан")
                        sel != null -> onToggle()
                        else -> onAdd()
                    }
                })
            }

            // под кнопкой: текущий сервер, а во время подключения или замера пинга — понятный статус (как у INCY)
            val key = when {
                vpn is VpnState.Connecting -> "c:" + vpn.stage
                pinging > 0 -> "ping"
                else -> "srv:" + (sel?.id ?: "")
            }
            Crossfade(key, animationSpec = tween(220), label = "line", modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) { k ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    when {
                        k.startsWith("c:") -> Text(k.removePrefix("c:").ifEmpty { "Подключение…" }, color = p.accent, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        k == "ping" -> Text("Пинг серверов…", color = p.accent, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        sel != null -> {
                            Text(sel.flag, fontSize = 20.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(sel.title, color = p.accent, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (vpn is VpnState.On && latency > 0) {
                Text("Пинг через туннель: $latency мс", color = p.sub, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
            }
            if (vpn is VpnState.Failed) {
                Text(vpn.msg, color = Bad, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 14, modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 8.dp, end = 8.dp))
                Text(
                    "Скопировать ошибку", color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { clipboard.setText(AnnotatedString(vpn.msg)) }.padding(8.dp),
                )
            }
            if (blocked) {
                Text(
                    if (prov.expired) "Срок подписки истёк — продлите её на сайте" else "Трафик подписки исчерпан",
                    color = Bad, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
            Text(
                "Проверить", color = p.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp).clip(RoundedCornerShape(8.dp)).clickable { sel?.let { Repo.check(it) } }.padding(horizontal = 4.dp, vertical = 6.dp),
            )

            Text(
                "ТЕКУЩИЙ ПРОВАЙДЕР", color = p.sub, fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 8.dp),
            )
            ProviderPanel(
                prov = prov, servers = arrangeServers(prov.servers, st.settings.sort, probes, st.favorites),
                selectedId = sel?.id, probes = probes, favorites = st.favorites, pingMode = st.settings.pingDisplay,
                pending = pending, pinging = pinging > 0, refreshing = busy > 0, intervalHours = st.settings.updateHours,
                onSelect = { Repo.select(ctx, it) }, onFav = { Repo.toggleFavorite(it.id) },
                onRefresh = { Repo.refresh(prov.id) }, onPing = { Repo.ping(prov.servers) }, onDelete = { Repo.delete(prov.id) },
            )
        }
    }
}

@Composable
private fun Stat(icon: ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, color = LocalPalette.current.text, fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** Первый экран без подписки: предложение купить и кнопка активации уже купленной. */
@Composable
private fun OfferCard(onBuy: () -> Unit, onPaste: () -> Unit) {
    val p = LocalPalette.current
    TCard {
        Column(Modifier.padding(18.dp)) {
            Text("TunnedVPN", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text(
                "Быстрый и защищённый VPN в одно касание.",
                color = p.sub, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
            )
            listOf("Умный выбор лучшего сервера", "YouTube через VPN, банки — напрямую", "Автосмена сервера при ухудшении связи").forEach { t ->
                Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(p.accent.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, null, tint = p.accent, modifier = Modifier.size(12.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(t, color = p.text, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Купить подписку", onClick = onBuy, icon = Icons.Rounded.ShoppingCart)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Вставить подписку", onClick = onPaste, icon = Icons.Rounded.ContentPaste)
            Text(
                "Уже оплатили? Скопируйте ссылку подписки из личного кабинета и нажмите «Вставить подписку».",
                color = p.sub, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/**
 * Кнопка подключения: в подключённом состоянии — щит с расходящимся кольцом, в остальных — значок питания;
 * при подключении и при замере пинга вокруг крутится дуга.
 */
@Composable
private fun ConnectButton(state: VpnState, pinging: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val on = state is VpnState.On
    val busy = state is VpnState.Connecting || pinging
    val ring by animateColorAsState(if (on) p.accent else p.accent.copy(alpha = 0.7f), tween(500), label = "ring")
    val fill by animateFloatAsState(if (on) 1f else 0f, tween(700), label = "fill")
    val bump = remember { Animatable(1f) }
    LaunchedEffect(on) {
        if (on) {
            bump.animateTo(1.07f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            bump.animateTo(1f)
        }
    }
    Box(Modifier.size(150.dp).scale(bump.value).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            drawCircle(ring.copy(alpha = 0.05f + 0.10f * fill), radius = r)
            drawCircle(ring.copy(alpha = 0.30f + 0.45f * fill), radius = r * 0.86f, style = Stroke(2.dp.toPx()))
            drawCircle(p.card, radius = r * 0.72f)
        }
        if (busy) Spinner(ring)
        if (on) Ripple(ring)
        Icon(
            painterResource(if (on) R.drawable.ic_shield_on else R.drawable.ic_power), null,
            tint = if (on) p.accent else if (busy) p.accent else p.sub, modifier = Modifier.size(if (on) 52.dp else 42.dp),
        )
    }
}

@Composable
private fun Spinner(color: Color) {
    val inf = rememberInfiniteTransition(label = "spin")
    val a by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "a")
    Canvas(Modifier.fillMaxSize()) {
        val r = size.minDimension / 2 * 0.86f
        drawArc(color, a, 100f, false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun Ripple(color: Color) {
    val inf = rememberInfiniteTransition(label = "ripple")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "t")
    Canvas(Modifier.fillMaxSize()) {
        val r = size.minDimension / 2
        drawCircle(color.copy(alpha = (1f - t) * 0.45f), radius = r * (0.86f + 0.14f * t), style = Stroke(2.dp.toPx()))
    }
}
