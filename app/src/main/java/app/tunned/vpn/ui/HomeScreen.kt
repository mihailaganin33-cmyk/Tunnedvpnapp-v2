package app.tunned.vpn.ui

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import app.tunned.vpn.data.AppState
import app.tunned.vpn.data.Probe
import app.tunned.vpn.data.Provider
import app.tunned.vpn.data.Repo
import app.tunned.vpn.util.Avatars
import app.tunned.vpn.util.Fmt
import app.tunned.vpn.vpn.VpnState

/** Главный экран: кнопка подключения, описание подписки с потраченным трафиком и список серверов с пингом. */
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
    val sel = st.selected()
    val prov = st.providers.firstOrNull { pr -> pr.servers.any { it.id == sel?.id } } ?: st.providers.firstOrNull()
    val blocked = prov != null && (prov.expired || prov.exhausted)

    PullToRefreshBox(isRefreshing = pinging > 0, onRefresh = { Repo.ping(st.servers) }, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(bottom = 96.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(Avatars.of(st.settings.avatar).res), null, Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)))
                Spacer(Modifier.width(10.dp))
                Text("TUNNED", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
                RoundBtn(Icons.Rounded.Add, onAdd)
            }

            if (prov == null) {
                Spacer(Modifier.height(18.dp))
                OfferCard(onBuy = { Repo.openSite(ctx) }, onPaste = onPaste)
                return@Column
            }

            Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
                ConnectButton(vpn, onClick = {
                    when {
                        prov.expired -> Repo.messages.tryEmit("Срок подписки истёк — продлите подписку")
                        prov.exhausted -> Repo.messages.tryEmit("Трафик подписки исчерпан")
                        sel != null -> onToggle()
                        else -> onAdd()
                    }
                })
            }

            val title = when (vpn) {
                is VpnState.On -> "Подключено"
                is VpnState.Connecting -> "Подключение"
                is VpnState.Failed -> "Нет подключения"
                is VpnState.Off -> "Отключено"
            }
            val sub = when (vpn) {
                is VpnState.On -> sel?.title.orEmpty()
                is VpnState.Connecting -> vpn.stage.ifEmpty { "…" }
                is VpnState.Failed -> vpn.msg
                is VpnState.Off -> if (blocked) "Подписка неактивна" else "Нажмите, чтобы подключиться"
            }
            AnimatedContent(
                targetState = title to sub,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(140)) },
                label = "status",
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            ) { (t, s) ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(t, color = if (vpn is VpnState.Failed) Bad else p.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        s, color = p.sub, fontSize = 12.sp, textAlign = TextAlign.Center,
                        maxLines = if (vpn is VpnState.Failed) 14 else 2, modifier = Modifier.padding(top = 2.dp, start = 12.dp, end = 12.dp),
                    )
                    if (vpn is VpnState.Failed) {
                        Text(
                            "Скопировать ошибку", color = p.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp))
                                .clickable { clipboard.setText(AnnotatedString(vpn.msg)) }.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SubscriptionCard(prov, Modifier.appear(0))

            Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Серверы", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 4.dp))
                RoundBtn(Icons.Rounded.Speed, { Repo.ping(st.servers) }, spinning = pinging > 0)
            }
            arrangeServers(st.servers, st.settings.sort, probes, st.favorites).forEachIndexed { i, s ->
                ServerCard(
                    s, selected = s.id == sel?.id, probe = probes[s.id], fav = s.id in st.favorites, pingMode = st.settings.pingDisplay,
                    onClick = { Repo.select(ctx, s) }, onFav = { Repo.toggleFavorite(s.id) }, measuring = pinging > 0,
                )
                Spacer(Modifier.height(6.dp))
            }
        }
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

/** Описание подписки: статус, срок, потраченный трафик и текст от провайдера. */
@Composable
private fun SubscriptionCard(pr: Provider, modifier: Modifier) {
    val p = LocalPalette.current
    val (status, color) = when {
        pr.expired -> "Истекла" to Bad
        pr.exhausted -> "Трафик исчерпан" to Bad
        else -> "Активна" to Good
    }
    TCard(modifier) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(pr.title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (pr.expire > 0 && !pr.expired) "$status · осталось ${((pr.expire * 1000 - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0)} дн." else status,
                            color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                        )
                    }
                }
                if (pr.url.isNotEmpty()) RoundBtn(Icons.Rounded.Refresh, { Repo.refresh(pr.id) })
            }
            val frac = if (pr.total > 0) (pr.used.toFloat() / pr.total).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(5.dp).clip(CircleShape).background(p.chip)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(frac).background(p.accent))
            }
            Text(
                "Потрачено ${Fmt.gb(pr.used)} / ${if (pr.total > 0) Fmt.gb(pr.total) else "∞"}",
                color = p.text, fontSize = 12.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 6.dp),
            )
            if (pr.announce.isNotBlank()) {
                Text(pr.announce, color = p.sub, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 5, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun ConnectButton(state: VpnState, onClick: () -> Unit) {
    val p = LocalPalette.current
    val on = state is VpnState.On
    val busy = state is VpnState.Connecting
    val ring by animateColorAsState(if (on) Good else p.accent, tween(600), label = "ring")
    val fill by animateFloatAsState(if (on) 1f else 0f, tween(700), label = "fill")
    val bump = remember { Animatable(1f) }
    LaunchedEffect(on) {
        if (on) {
            bump.animateTo(1.08f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            bump.animateTo(1f)
        }
    }
    Box(Modifier.size(140.dp).scale(bump.value).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            drawCircle(ring.copy(alpha = 0.06f + 0.10f * fill), radius = r)
            drawCircle(ring.copy(alpha = 0.55f), radius = r * 0.86f, style = Stroke(2.dp.toPx()))
            drawCircle(p.card, radius = r * 0.72f)
            drawCircle(ring.copy(alpha = 0.16f * fill), radius = r * 0.72f)
        }
        if (busy) Spinner(ring)
        if (on) Ripple(ring)
        Icon(
            painterResource(R.drawable.ic_power), null,
            tint = if (on) Good else if (busy) ring else p.text, modifier = Modifier.size(40.dp),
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
