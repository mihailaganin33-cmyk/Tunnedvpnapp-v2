package app.tunned.vpn.vpn

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.tunned.vpn.MainActivity
import app.tunned.vpn.R
import app.tunned.vpn.core.ConfigBuilder
import app.tunned.vpn.core.GeoFiles
import app.tunned.vpn.core.Prober
import app.tunned.vpn.core.Session
import app.tunned.vpn.core.TunnelProbe
import app.tunned.vpn.core.XrayCore
import app.tunned.vpn.data.DnsPresets
import app.tunned.vpn.data.Repo
import app.tunned.vpn.data.Server
import app.tunned.vpn.data.Store
import app.tunned.vpn.util.Avatars
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TunnedVpnService : VpnService() {
    companion object {
        const val ACTION_START = "app.tunned.vpn.START"
        const val ACTION_STOP = "app.tunned.vpn.STOP"
        const val ACTION_BLOCK = "app.tunned.vpn.BLOCK"
        private const val CHANNEL = "vpn"
        private const val NOTIFICATION_ID = 1

        /** 0.0.0.0/0 без частных диапазонов 10/8, 172.16/12, 192.168/16 и 169.254/16 — для режима "Разрешить LAN". */
        private val LAN_ROUTES = listOf("0.0.0.0" to 5, "8.0.0.0" to 7, "11.0.0.0" to 8, "12.0.0.0" to 6, "16.0.0.0" to 4, "32.0.0.0" to 3, "64.0.0.0" to 2, "128.0.0.0" to 3, "160.0.0.0" to 5, "168.0.0.0" to 8, "169.0.0.0" to 9, "169.128.0.0" to 10, "169.192.0.0" to 11, "169.224.0.0" to 12, "169.240.0.0" to 13, "169.248.0.0" to 14, "169.252.0.0" to 15, "169.255.0.0" to 16, "170.0.0.0" to 7, "172.0.0.0" to 12, "172.32.0.0" to 11, "172.64.0.0" to 10, "172.128.0.0" to 9, "173.0.0.0" to 8, "174.0.0.0" to 7, "176.0.0.0" to 4, "192.0.0.0" to 9, "192.128.0.0" to 11, "192.160.0.0" to 13, "192.169.0.0" to 16, "192.170.0.0" to 15, "192.172.0.0" to 14, "192.176.0.0" to 12, "192.192.0.0" to 10, "193.0.0.0" to 8, "194.0.0.0" to 7, "196.0.0.0" to 6, "200.0.0.0" to 5, "208.0.0.0" to 4, "224.0.0.0" to 3)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var tun: ParcelFileDescriptor? = null
    private var screenReceiver: BroadcastReceiver? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopAll(); return START_NOT_STICKY }
            ACTION_BLOCK -> { block("Соединение потеряно"); return START_NOT_STICKY }
        }
        showForeground(Store.state.value.selected()?.title ?: "Tunned")
        job?.cancel()
        job = scope.launch { connect() }
        return START_NOT_STICKY
    }

    private fun stage(text: String) { VpnController.state.value = VpnState.Connecting(text) }

    private suspend fun connect() {
        try {
            stage("Проверка настроек")
            teardown()

            if (Store.state.value.settings.autoBest) {
                stage("Подбор лучшего сервера")
                val all = Store.state.value.servers
                val res = Prober.run(all, 3)
                Prober.best(res, all)?.let { b -> Store.update { it.copy(selectedId = b.id) } }
            }

            val st = Store.state.value
            val set = st.settings
            val server = st.selected() ?: throw IllegalStateException("Сначала добавьте подписку Tunned VPN и выберите сервер")
            showForeground(server.title)

            stage("Создание туннеля")
            Session.create()
            val b = Builder()
                .setSession("Tunned")
                .setMtu(set.mtu)
                .addAddress("26.26.26.1", 30)
                .addAddress("da26:2626::1", 126)
                .addRoute("::", 0)
                .setConfigureIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            if (set.allowLan) LAN_ROUTES.forEach { (a, p) -> b.addRoute(a, p) } else b.addRoute("0.0.0.0", 0)
            DnsPresets.servers(set.dns).forEach { b.addDnsServer(it) }
            if (Build.VERSION.SDK_INT >= 29) b.setMetered(false)

            // Маршрутизация по приложениям. Allowed и Disallowed в Android взаимоисключающи.
            if (set.routeMode == "only") {
                var added = 0
                (st.vpnApps - packageName).forEach { pkg -> runCatching { b.addAllowedApplication(pkg); added++ } }
                if (added == 0) runCatching { b.addDisallowedApplication(packageName) }
            } else {
                // сам клиент всегда вне туннеля — иначе сокеты Xray зациклятся
                (st.bypassApps + packageName).forEach { pkg -> runCatching { b.addDisallowedApplication(pkg) } }
            }

            val fd = b.establish() ?: throw IllegalStateException("Система не создала VPN-интерфейс (нет разрешения?)")
            tun = fd
            stage("Запуск ядра")
            // сначала выбранный сервер, затем лучшие из остальных (известные недоступные пропускаем)
            val others = st.servers.filter { it.id != server.id && Store.probes.value[it.id]?.available != false }
                .sortedBy { Store.probes.value[it.id]?.score ?: Double.MAX_VALUE }
            val errors = ArrayList<String>()
            var started: Server? = null
            for ((i, cand) in (listOf(server) + others).take(4).withIndex()) {
                if (i > 0) stage("Пробуем сервер: ${cand.title}")
                try {
                    startServer(cand, fd.fd)
                    started = cand
                    break
                } catch (e: IllegalStateException) {
                    errors += "• ${cand.title}: ${e.message}"
                    runCatching { XrayCore.stop() }
                }
            }
            val active = started ?: throw IllegalStateException(
                "Ядро не запустилось ни на одном сервере:\n" + errors.joinToString("\n") +
                    if (errors.any { it.contains("tun", ignoreCase = true) && (it.contains("unknown", true) || it.contains("not support", true)) })
                        "\n\nПохоже, версия libv2ray.aar не поддерживает режим TUN — скачайте свежий релиз ядра." else "",
            )
            if (active.id != server.id) {
                Store.update { it.copy(selectedId = active.id) }
                showForeground(active.title)
                Notifier.event(this, "Сервер заменён", "${server.title} не запустился — подключён ${active.title}")
                Repo.messages.tryEmit("${server.title} не запустился, подключён ${active.title}")
            }
            VpnController.state.value = VpnState.On(System.currentTimeMillis())
            if (set.disconnectOnLock) registerScreenOff()
            SmartMonitor.start(this, scope)
            scope.launch { verifyTunnel() }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            if (Store.state.value.settings.killSwitch && tun != null) {
                // Kill Switch: интерфейс остаётся без ядра — трафик уходит в пустоту
                block(t.message ?: t.toString())
            } else {
                teardown()
                VpnController.state.value = VpnState.Failed(t.message ?: t.toString())
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    /**
     * Запуск ядра для сервера. Полный конфиг панели — с её правилами; если geo-файлы недоступны или ядро
     * не приняло правила, — упрощённая маршрутизация (весь трафик через сервер).
     */
    private fun startServer(server: Server, fd: Int) {
        var geoOk = true
        if (GeoFiles.needed(server.config) && GeoFiles.missing(this)) {
            stage("Загрузка гео-файлов")
            geoOk = GeoFiles.download(this)
        }
        // лестница попыток: правила панели -> упрощённая маршрутизация -> без локального SOCKS для замеров
        val attempts = ArrayList<() -> String>()
        if (server.isFull && geoOk) attempts += { ConfigBuilder.build(server) }
        attempts += { ConfigBuilder.build(server, safe = server.isFull) }
        attempts += { Session.clear(); ConfigBuilder.build(server, safe = server.isFull, withProbe = false) }
        var last: IllegalStateException? = null
        for ((i, make) in attempts.withIndex()) {
            try {
                XrayCore.start(this, make(), fd)
                return
            } catch (e: IllegalStateException) {
                last = e
                runCatching { XrayCore.stop() }
                if (i == 0 && attempts.size > 2) {
                    stage("Упрощённая маршрутизация")
                    Repo.messages.tryEmit("Правила панели не приняты ядром — использована упрощённая маршрутизация")
                }
            }
        }
        throw last ?: IllegalStateException("ядро не запустилось")
    }

    /** Фоновая проверка туннеля: не задерживает подключение, но честно предупреждает, если трафик не идёт. */
    private suspend fun verifyTunnel() {
        repeat(3) {
            val ms = TunnelProbe.ping()
            if (ms > 0) {
                VpnController.latency.value = ms
                return
            }
            delay(1200)
        }
        if (VpnController.state.value is VpnState.On && Session.active) {
            Repo.messages.tryEmit("Ядро запущено, но проверка через туннель не прошла. Откройте Настройки → Диагностика")
        }
    }

    private fun block(reason: String) {
        job?.cancel()
        SmartMonitor.stop()
        runCatching { XrayCore.stop() }
        Session.clear()
        unregisterScreenOff()
        if (tun == null) { stopAll(); return }
        VpnController.state.value = VpnState.Failed("Kill Switch: интернет заблокирован ($reason). Нажмите кнопку, чтобы подключиться снова")
    }

    private fun registerScreenOff() {
        unregisterScreenOff()
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { stopAll() }
        }
        ContextCompat.registerReceiver(this, r, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
        screenReceiver = r
    }

    private fun unregisterScreenOff() {
        screenReceiver?.let { runCatching { unregisterReceiver(it) } }
        screenReceiver = null
    }

    private fun teardown() {
        SmartMonitor.stop()
        unregisterScreenOff()
        runCatching { XrayCore.stop() }
        runCatching { tun?.close() }
        tun = null
        Session.clear()
    }

    private fun stopAll() {
        job?.cancel()
        teardown()
        VpnController.state.value = VpnState.Off
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        stopAll()
        super.onRevoke()
    }

    override fun onDestroy() {
        teardown()
        scope.cancel()
        if (VpnController.state.value !is VpnState.Failed) VpnController.state.value = VpnState.Off
        super.onDestroy()
    }

    private fun showForeground(serverName: String) {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "VPN", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(
            this, 1, Intent(this, TunnedVpnService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val avatar = runCatching { BitmapFactory.decodeResource(resources, Avatars.of(Store.state.value.settings.avatar).res) }.getOrNull()
        val n = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_vpn)
            .setLargeIcon(avatar)
            .setContentTitle("Tunned VPN")
            .setContentText(serverName)
            .setContentIntent(open)
            .addAction(0, "Отключить", stop)
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, n, type)
    }
}
