package app.tunned.vpn.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.data.Probe
import app.tunned.vpn.data.Provider
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Server
import app.tunned.vpn.data.TunnedPolicy
import app.tunned.vpn.util.Fmt

/** Строка тегов сервера: протокол · сеть · защита · источник, цветом выделены детали. */
@Composable
private fun serverTags(s: Server): AnnotatedString {
    val p = LocalPalette.current
    return buildAnnotatedString {
        fun dot() = withStyle(SpanStyle(color = p.sub.copy(alpha = .6f))) { append(" · ") }
        withStyle(SpanStyle(color = if (s.protocol == "hysteria2") Color(0xFF2DD4BF) else p.accent)) { append(s.label) }
        dot()
        withStyle(SpanStyle(color = p.sub)) { append(s.network) }
        dot()
        withStyle(SpanStyle(color = when (s.security) { "REALITY" -> p.accent; "TLS" -> Good; else -> p.sub })) { append(s.security) }
        dot()
        withStyle(SpanStyle(color = Color(0xFFE5C14A))) { append(s.source) }
    }
}

/**
 * Единая панель провайдера (как у INCY): название, интервал, кнопки обновления и пинга, срок и потраченный трафик,
 * описание, «Поддержка» / «Сайт», дата обновления и сразу список серверов с пингом.
 * Нажатие — выбрать сервер, долгое нажатие — в избранное.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProviderPanel(
    prov: Provider,
    servers: List<Server>,
    selectedId: String?,
    probes: Map<String, Probe>,
    favorites: Set<String>,
    pingMode: String,
    pending: Set<String>,
    pinging: Boolean,
    refreshing: Boolean,
    intervalHours: Int,
    onSelect: (Server) -> Unit,
    onFav: (Server) -> Unit,
    onRefresh: () -> Unit,
    onPing: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    var open by rememberSaveable { mutableStateOf(true) }
    var menu by rememberSaveable { mutableStateOf(false) }
    val chevron by animateFloatAsState(if (open) 0f else -90f, label = "chevron")

    TCard(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { open = !open }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = p.sub, modifier = Modifier.size(20.dp).rotate(chevron))
                Spacer(Modifier.width(8.dp))
                Text(prov.title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("${intervalHours}ч", color = p.sub, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp))
            RoundBtn(Icons.Rounded.Refresh, onRefresh, spinning = refreshing)
            Spacer(Modifier.width(6.dp))
            RoundBtn(Icons.Rounded.Speed, onPing, spinning = pinging)
            Spacer(Modifier.width(6.dp))
            Box {
                RoundBtn(Icons.Rounded.MoreHoriz, { menu = true })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (prov.url.isNotEmpty()) DropdownMenuItem(
                        text = { Text("Скопировать ссылку") },
                        onClick = { clip.setText(AnnotatedString(prov.url)); menu = false },
                    )
                    DropdownMenuItem(text = { Text("Удалить подписку") }, onClick = { menu = false; onDelete() })
                }
            }
        }

        AnimatedVisibility(open, enter = expandVertically(), exit = shrinkVertically()) {
            Column {
                // срок, прогресс и потраченный трафик
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (prov.expire > 0) "Осталось ${((prov.expire * 1000 - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0)} дн." else "Без срока",
                        color = if (prov.expired) Bad else p.sub, fontSize = 12.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    val frac = if (prov.total > 0) (prov.used.toFloat() / prov.total).coerceIn(0f, 1f) else 0f
                    Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(p.chip)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(frac).background(p.accent))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("${Fmt.gb(prov.used)} / ${if (prov.total > 0) Fmt.gb(prov.total) else "∞"}", color = p.sub, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
                if (prov.announce.isNotBlank()) {
                    Text(prov.announce, color = p.sub, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 5, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
                }
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelChip("Поддержка", Icons.Rounded.SupportAgent) { Repo.openUrl(ctx, TunnedPolicy.SUPPORT_URL) }
                    PanelChip("Сайт", Icons.Rounded.Language) {
                        Repo.openUrl(ctx, TunnedPolicy.SITE_PAGE_URL.ifBlank { prov.webUrl.ifBlank { TunnedPolicy.SITE_URL } })
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    Text("${Fmt.date(prov.updatedAt)} · ${prov.servers.size}", color = p.sub, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.FormatListBulleted, null, tint = p.sub, modifier = Modifier.size(13.dp))
                }
                Spacer(Modifier.height(4.dp))
                servers.forEach { s ->
                    ServerRow(s, s.id == selectedId, probes[s.id], s.id in favorites, pingMode, s.id in pending, { onSelect(s) }, { onFav(s) })
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PanelChip(text: String, icon: ImageVector, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(p.accent.copy(alpha = .13f)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = p.accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = p.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ServerRow(
    s: Server, selected: Boolean, probe: Probe?, fav: Boolean, pingMode: String, pending: Boolean,
    onClick: () -> Unit, onLongClick: () -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp).clip(shape)
            .then(if (selected) Modifier.background(p.accent.copy(alpha = .09f)).border(1.dp, p.accent.copy(alpha = .6f), shape) else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(p.chip), contentAlignment = Alignment.Center) {
            Text(s.flag, fontSize = 21.sp, maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                (if (fav) "★ " else "") + s.title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(serverTags(s), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        PingView(probe, pingMode, pending)
    }
}
