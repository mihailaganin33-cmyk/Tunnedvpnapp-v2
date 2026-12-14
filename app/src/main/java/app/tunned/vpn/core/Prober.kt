package app.tunned.vpn.core

import app.tunned.vpn.data.Probe
import app.tunned.vpn.data.Server
import app.tunned.vpn.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.min

/**
 * Измерения серверов. Основной режим — реальный пинг: HTTP-запрос к тестовому URL ЧЕРЕЗ сам сервер
 * (временный экземпляр ядра, как у INCY/v2rayNG). Если ядро этого не умеет или выбран TCP/ICMP — замер до порта сервера.
 * Оценка: score = медиана + 2·джиттер + 8·потери%. Сервер без единого ответа = n/a.
 */
object Prober {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun build(id: String, samples: Int, lat: List<Int>): Probe {
        val ok = lat.size
        val loss = (samples - ok) * 100 / samples
        val med = if (ok == 0) 0 else lat.sorted()[ok / 2]
        val jitter = if (ok < 2) 0 else lat.zipWithNext { a, b -> abs(a - b) }.average().toInt()
        val score = if (ok == 0) 1e9 else med + 2.0 * jitter + loss * 8.0
        val stability = if (ok == 0) 0 else (100 - loss * 2 - min(jitter, 100) / 2).coerceIn(0, 100)
        return Probe(id, samples, ok, med, jitter, loss, stability, score, System.currentTimeMillis())
    }

    private suspend fun sampleEndpoint(ep: String, samples: Int): List<Int> {
        val host = ep.substringBeforeLast(':')
        val port = ep.substringAfterLast(':').toIntOrNull() ?: 443
        val lat = ArrayList<Int>()
        repeat(samples) {
            val ms = Ping.once(host, port)
            if (ms > 0) lat += ms
            delay(60)
        }
        return lat
    }

    /** Реальные замеры через сервер. Если первая попытка не удалась — сервер не работает, остальные не тратим. */
    private suspend fun sampleReal(s: Server, samples: Int): List<Int> {
        val set = Store.state.value.settings
        val cfg = ConfigBuilder.buildForMeasure(s)
        val limitMs = set.pingTimeout.coerceIn(1, 10) * 1000L + 2500L
        val lat = ArrayList<Int>()
        for (i in 0 until samples) {
            val job = ioScope.async { XrayCore.measure(Store.ctx, cfg, set.pingUrl) }
            val ms = withTimeoutOrNull(limitMs) { job.await() } ?: -1
            if (ms > 0) lat += ms else if (lat.isEmpty()) break
        }
        return lat
    }

    suspend fun probe(s: Server, samples: Int): Probe = coroutineScope {
        val set = Store.state.value.settings
        // TCP до порта показывает путь только до точки входа: для Hysteria2 (UDP) и транспортов за CDN (WS/gRPC/XHTTP…)
        // цифры получаются заниженными — для них используем реальный пинг через сервер
        val tcpRepresentative = s.protocol != "hysteria2" && s.network in setOf("TCP", "KCP")
        if (XrayCore.canMeasure && (set.pingProtocol == "real" || !tcpRepresentative)) {
            val n = samples.coerceIn(2, 3) // каждая проба — временный экземпляр ядра
            return@coroutineScope build(s.id, n, sampleReal(s, n))
        }
        val n = samples.coerceAtLeast(2)
        // у "Автовыбора" несколько outbound — берём лучший из них
        val all = s.endpoints.map { ep -> async { sampleEndpoint(ep, n) } }.awaitAll()
        all.map { build(s.id, n, it) }.minByOrNull { it.score } ?: build(s.id, n, emptyList())
    }

    suspend fun run(servers: List<Server>, samples: Int, onProgress: (Int, Int) -> Unit = { _, _ -> }): Map<String, Probe> =
        coroutineScope {
            val out = HashMap<String, Probe>()
            val done = AtomicInteger(0)
            val ids = servers.map { it.id }.toSet()
            Store.pending.update { it + ids }
            try {
                servers.chunked(4).forEach { chunk ->
                    chunk.map { s ->
                        async {
                            val p = probe(s, samples)
                            Store.setProbe(p)
                            Store.pending.update { it - s.id }
                            onProgress(done.incrementAndGet(), servers.size)
                            p
                        }
                    }.awaitAll().forEach { out[it.serverId] = it }
                }
            } finally {
                Store.pending.update { it - ids }
            }
            out
        }

    /** Лучший доступный сервер по score. */
    fun best(probes: Map<String, Probe>, candidates: List<Server>): Server? =
        candidates.filter { probes[it.id]?.available == true }.minByOrNull { probes.getValue(it.id).score }
}
