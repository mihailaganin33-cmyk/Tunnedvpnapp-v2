package app.tunned.vpn.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

object Store {
    lateinit var ctx: Context
        private set
    private lateinit var file: File

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _probes = MutableStateFlow<Map<String, Probe>>(emptyMap())
    val probes: StateFlow<Map<String, Probe>> = _probes.asStateFlow()

    fun init(c: Context) {
        ctx = c.applicationContext
        file = File(ctx.filesDir, "state.json")
        runCatching { if (file.exists()) _state.value = decode(JSONObject(file.readText())) }
    }

    private val io = java.util.concurrent.Executors.newSingleThreadExecutor()

    /** Состояние обновляется сразу, а запись на диск идёт в фоне (не блокирует главный поток). */
    @Synchronized
    fun update(f: (AppState) -> AppState) {
        _state.value = f(_state.value)
        val json = encode(_state.value).toString()
        io.execute {
            runCatching {
                val tmp = File(file.path + ".tmp")
                tmp.writeText(json)
                tmp.renameTo(file)
            }
        }
    }

    fun updateSettings(f: (Settings) -> Settings) = update { it.copy(settings = f(it.settings)) }
    fun setProbe(p: Probe) = _probes.update { it + (p.serverId to p) }

    /** Серверы, для которых прямо сейчас идёт замер пинга (показываем крутилку, как у INCY). */
    val pending = MutableStateFlow<Set<String>>(emptySet())

    fun hwid(): String {
        val sp = ctx.getSharedPreferences("tunned", Context.MODE_PRIVATE)
        return sp.getString("hwid", null) ?: UUID.randomUUID().toString().replace("-", "").take(16).also {
            sp.edit().putString("hwid", it).apply()
        }
    }

    /**
     * Ключ XUDP для ядра Xray: base64url без паддинга от ровно 32 байт.
     * (Ядро отвергает любой другой размер: "BaseKey must be 32 bytes".)
     */
    fun xudpKey(): String {
        val raw = hwid().toByteArray(Charsets.UTF_8).copyOf(32)
        return android.util.Base64.encodeToString(raw, android.util.Base64.NO_PADDING or android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)
    }

    private fun strs(a: JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.getString(it) }

    private fun encode(s: AppState): JSONObject = JSONObject().apply {
        put("selected", s.selectedId ?: "")
        put("fav", JSONArray(s.favorites.toList()))
        put("bypass", JSONArray(s.bypassApps.toList()))
        put("vpnApps", JSONArray(s.vpnApps.toList()))
        val t = s.settings
        put("settings", JSONObject().apply {
            put("sv", 5); put("theme", t.theme); put("avatar", t.avatar); put("auto", t.autoUpdate)
            put("smart", t.smartServer); put("autoBest", t.autoBest); put("checkSec", t.checkSec)
            put("samples", t.samples); put("onLoss", t.onLoss); put("routeMode", t.routeMode); put("sort", t.sort)
            put("updateHours", t.updateHours); put("notifyUpdates", t.notifyUpdates); put("updateOnLaunch", t.updateOnLaunch)
            put("pingOnLaunch", t.pingOnLaunch); put("pingOnUpdate", t.pingOnUpdate); put("sendHwid", t.sendHwid)
            put("autoConnect", t.autoConnect); put("autoConnectBoot", t.autoConnectBoot); put("killSwitch", t.killSwitch)
            put("allowLan", t.allowLan); put("disconnectOnLock", t.disconnectOnLock); put("mtu", t.mtu); put("dns", t.dns)
            put("pingProtocol", t.pingProtocol); put("pingDisplay", t.pingDisplay); put("pingUrl", t.pingUrl); put("pingTimeout", t.pingTimeout)
        })
        put("providers", JSONArray().also { pa ->
            s.providers.forEach { p ->
                pa.put(JSONObject().apply {
                    put("id", p.id); put("url", p.url); put("title", p.title)
                    put("used", p.used); put("total", p.total); put("expire", p.expire)
                    put("announce", p.announce); put("support", p.supportUrl); put("web", p.webUrl)
                    put("hours", p.updateHours); put("updated", p.updatedAt)
                    put("servers", JSONArray().also { sa ->
                        p.servers.forEach { v ->
                            sa.put(JSONObject().apply {
                                put("id", v.id); put("name", v.name); put("proto", v.protocol)
                                put("net", v.network); put("sec", v.security)
                                put("eps", JSONArray(v.endpoints)); put("config", v.config)
                                put("full", v.isFull); put("src", v.source)
                            })
                        }
                    })
                })
            }
        })
    }

    private fun decode(j: JSONObject): AppState {
        val st = j.optJSONObject("settings") ?: JSONObject()
        val d = Settings()
        val sv = st.optInt("sv", 0)
        // версия настроек < 3: однократно переходим на системную тему и реальный пинг
        // версия настроек < 5: однократно переходим на новую фирменную тему Tunned Glass
        val theme = if (sv < 5) "glass" else when (val th = st.optString("theme", d.theme)) {
            "glass", "system", "black", "white", "blue" -> th
            "light" -> "white"
            else -> "glass"
        }
        val settings = Settings(
            theme = theme,
            avatar = st.optString("avatar", d.avatar).takeIf { it.startsWith("Avatar") } ?: d.avatar,
            autoUpdate = st.optBoolean("auto", d.autoUpdate),
            smartServer = st.optBoolean("smart", d.smartServer),
            autoBest = st.optBoolean("autoBest", d.autoBest),
            checkSec = st.optInt("checkSec", d.checkSec),
            samples = st.optInt("samples", d.samples),
            onLoss = st.optString("onLoss", d.onLoss),
            routeMode = st.optString("routeMode", d.routeMode),
            sort = st.optString("sort", d.sort).let { if (it == "country") "name" else it },
            updateHours = st.optInt("updateHours", d.updateHours),
            notifyUpdates = st.optBoolean("notifyUpdates", d.notifyUpdates),
            updateOnLaunch = st.optBoolean("updateOnLaunch", d.updateOnLaunch),
            pingOnLaunch = st.optBoolean("pingOnLaunch", d.pingOnLaunch),
            pingOnUpdate = st.optBoolean("pingOnUpdate", d.pingOnUpdate),
            sendHwid = st.optBoolean("sendHwid", d.sendHwid),
            pingProtocol = if (sv < 4) "real" else st.optString("pingProtocol", d.pingProtocol).let { if (it.startsWith("http")) "real" else it },
            pingDisplay = if (sv < 4) "bars" else st.optString("pingDisplay", d.pingDisplay).let { if (it == "dots") "digits" else it },
            autoConnect = st.optBoolean("autoConnect", d.autoConnect),
            autoConnectBoot = st.optBoolean("autoConnectBoot", d.autoConnectBoot),
            killSwitch = st.optBoolean("killSwitch", d.killSwitch),
            allowLan = st.optBoolean("allowLan", d.allowLan),
            disconnectOnLock = st.optBoolean("disconnectOnLock", d.disconnectOnLock),
            mtu = st.optInt("mtu", d.mtu).coerceIn(1280, 1500),
            dns = st.optString("dns", d.dns),
            pingUrl = st.optString("pingUrl", d.pingUrl).ifBlank { d.pingUrl },
            pingTimeout = st.optInt("pingTimeout", d.pingTimeout).coerceIn(1, 10),
        )
        val pa = j.optJSONArray("providers") ?: JSONArray()
        val providers = (0 until pa.length()).map { i ->
            val p = pa.getJSONObject(i)
            val sa = p.optJSONArray("servers") ?: JSONArray()
            Provider(
                id = p.getString("id"), url = p.optString("url"), title = p.optString("title"),
                used = p.optLong("used"), total = p.optLong("total"), expire = p.optLong("expire"),
                announce = p.optString("announce"), supportUrl = p.optString("support"), webUrl = p.optString("web"),
                updateHours = p.optInt("hours", 12), updatedAt = p.optLong("updated"),
                servers = (0 until sa.length()).map { k ->
                    val v = sa.getJSONObject(k)
                    Server(
                        id = v.getString("id"), name = v.optString("name"), protocol = v.optString("proto"),
                        network = v.optString("net"), security = v.optString("sec"),
                        endpoints = strs(v.optJSONArray("eps")),
                        config = v.optString("config"), isFull = v.optBoolean("full"), source = v.optString("src"),
                    )
                },
            )
        }
        return AppState(
            providers, j.optString("selected").ifBlank { null }, settings,
            strs(j.optJSONArray("fav")).toSet(), strs(j.optJSONArray("bypass")).toSet(), strs(j.optJSONArray("vpnApps")).toSet(),
        )
    }
}
