package app.tunned.vpn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.data.AppState
import app.tunned.vpn.data.Probe
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Server
import app.tunned.vpn.data.Store
import app.tunned.vpn.util.Fmt

fun arrangeServers(list: List<Server>, sort: String, probes: Map<String, Probe>, favs: Set<String>): List<Server> {
    val base = when (sort) {
        "ping" -> list.sortedBy { probes[it.id]?.takeIf { p -> p.available }?.score ?: Double.MAX_VALUE }
        "name" -> list.sortedBy { it.title.lowercase() }
        else -> list
    }
    return base.sortedByDescending { it.id in favs } // избранные (долгое нажатие) всегда сверху
}

/** Вкладка «Серверы»: поиск, фильтры по протоколу и панель провайдера со списком. Потяните вниз — обновить пинг. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServersScreen(st: AppState, probes: Map<String, Probe>, onAdd: () -> Unit, onOptimize: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    val pinging by Repo.pinging.collectAsState()
    val pending by Store.pending.collectAsState()
    val busy by Repo.busy.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    val labels = st.servers.map { it.label }.distinct()
    val active = if (filter == "all" || filter in labels) filter else "all"

    LaunchedEffect(st.servers.size) {
        if (probes.isEmpty() && st.servers.isNotEmpty()) Repo.ping(st.servers)
    }

    PullToRefreshBox(isRefreshing = pinging > 0, onRefresh = { Repo.ping(st.servers) }, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(bottom = 96.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Серверы", color = p.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    val n = st.servers.size
                    val m = st.providers.size
                    Text(
                        "$n ${Fmt.plural(n, "сервер", "сервера", "серверов")} · $m ${Fmt.plural(m, "провайдер", "провайдера", "провайдеров")}",
                        color = p.sub, fontSize = 12.sp,
                    )
                }
                RoundBtn(Icons.Rounded.Bolt, onOptimize)
                Spacer(Modifier.width(6.dp))
                RoundBtn(Icons.Rounded.Speed, { Repo.ping(st.servers) }, spinning = pinging > 0)
                Spacer(Modifier.width(6.dp))
                RoundBtn(Icons.Rounded.Add, onAdd, accent = true)
            }
            Spacer(Modifier.height(12.dp))

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.card).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = p.sub, modifier = Modifier.padding(end = 8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Поиск серверов…", color = p.sub, fontSize = 14.sp)
                    BasicTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        textStyle = TextStyle(color = p.text, fontSize = 14.sp), cursorBrush = SolidColor(p.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (labels.size > 1) {
                Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("Все", active == "all") { filter = "all" }
                    labels.forEach { l -> Chip(l, active == l) { filter = l } }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (st.providers.isEmpty()) {
                Text("Серверов нет — добавьте подписку кнопкой «+».", color = p.sub, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
            }
            st.providers.forEach { pr ->
                val shown = arrangeServers(
                    pr.servers.filter { s ->
                        (active == "all" || s.label == active) &&
                            (query.isBlank() || s.title.contains(query, true) || s.location.contains(query, true))
                    },
                    st.settings.sort, probes, st.favorites,
                )
                ProviderPanel(
                    prov = pr, servers = shown, selectedId = st.selected()?.id, probes = probes, favorites = st.favorites,
                    pingMode = st.settings.pingDisplay, pending = pending, pinging = pinging > 0, refreshing = busy > 0,
                    intervalHours = st.settings.updateHours,
                    onSelect = { Repo.select(ctx, it) }, onFav = { Repo.toggleFavorite(it.id) },
                    onRefresh = { Repo.refresh(pr.id) }, onPing = { Repo.ping(pr.servers) }, onDelete = { Repo.delete(pr.id) },
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}
