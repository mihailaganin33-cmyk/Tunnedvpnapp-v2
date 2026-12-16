package app.tunned.vpn.core

import android.content.Context
import app.tunned.vpn.data.TunnedPolicy
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * geoip.dat / geosite.dat — правила вида geosite:… / geoip:… в конфигах панели.
 * Источник: Loyalsoldier/v2ray-rules-dat (формат совместим с Xray). Файлы лежат в filesDir/xray — этот каталог передаётся
 * ядру в initCoreEnv, поэтому именно их ядро читает при разборе маршрутизации. В APK файлы не вшиты: скачиваются на устройство.
 */
object GeoFiles {
    private const val BASE = "https://github.com/Loyalsoldier/v2ray-rules-dat/releases/latest/download/"
    private const val MIN_BYTES = 300_000L          // меньше — файл повреждён или это страница ошибки
    private const val STALE_DAYS = 14L

    private val names = listOf("geoip.dat", "geosite.dat")

    fun dir(ctx: Context): File = File(ctx.filesDir, "xray").apply { mkdirs() }
    private fun file(ctx: Context, name: String) = File(dir(ctx), name)

    fun valid(ctx: Context): Boolean = names.all { file(ctx, it).length() >= MIN_BYTES }
    fun missing(ctx: Context): Boolean = !valid(ctx)
    fun needed(config: String) = "geoip:" in config || "geosite:" in config || "ext:" in config

    /** Файлы есть, но давно не обновлялись — можно тихо обновить (без переустановки приложения). */
    fun stale(ctx: Context): Boolean {
        if (!valid(ctx)) return false
        val oldest = names.minOf { file(ctx, it).lastModified() }
        return System.currentTimeMillis() - oldest > STALE_DAYS * 86_400_000L
    }

    /** Скачивает оба файла. Каждый пишется во временный файл, проверяется по размеру и только потом заменяет рабочий. */
    fun download(ctx: Context): Boolean = names.all { n -> runCatching { fetch(BASE + n, file(ctx, n)) }.getOrDefault(false) }

    private fun fetch(url: String, to: File): Boolean {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000
            c.readTimeout = 60_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", TunnedPolicy.USER_AGENT)
            if (c.responseCode !in 200..299) return false
            val tmp = File(to.path + ".tmp")
            c.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            if (tmp.length() < MIN_BYTES) { tmp.delete(); return false }
            return tmp.renameTo(to)
        } finally {
            c.disconnect()
        }
    }

    /** Человекочитаемое состояние файлов для настроек и диагностики. */
    fun status(ctx: Context): String {
        if (!valid(ctx)) return "не загружены"
        val mb = names.sumOf { file(ctx, it).length() } / 1_048_576.0
        val days = (System.currentTimeMillis() - names.maxOf { file(ctx, it).lastModified() }) / 86_400_000L
        return String.format(java.util.Locale("ru"), "%.1f МБ, обновлены %d дн. назад", mb, days)
    }

    /**
     * Проверка содержимого: есть ли в файле известная категория (имена хранятся в dat заглавными буквами).
     * Это проверка наличия данных, которые используют правила маршрутизации.
     */
    fun hasCategory(ctx: Context, fileName: String, category: String): Boolean {
        val pat = category.uppercase().toByteArray()
        return try {
            file(ctx, fileName).inputStream().use { i ->
                val buf = ByteArray(64 * 1024)
                var carry = 0
                var found = false
                while (!found) {
                    val n = i.read(buf, carry, buf.size - carry)
                    if (n < 0) break
                    val len = carry + n
                    var k = 0
                    while (k <= len - pat.size && !found) {
                        var j = 0
                        while (j < pat.size && buf[k + j] == pat[j]) j++
                        if (j == pat.size) found = true
                        k++
                    }
                    carry = minOf(pat.size - 1, len)
                    System.arraycopy(buf, len - carry, buf, 0, carry)
                }
                found
            }
        } catch (e: Exception) {
            false
        }
    }
}
