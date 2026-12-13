package app.tunned.vpn.core

import android.content.Context
import app.tunned.vpn.data.Store
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy

/**
 * Обёртка над libv2ray.aar (Xray-core через gomobile, https://github.com/2dust/AndroidLibXrayLite).
 * Вызовы идут через reflection: проект собирается и без .aar, а при несовпадении версии API
 * приложение покажет, каких методов не хватает, вместо падения.
 */
object XrayCore {
    private var controller: Any? = null
    private var ready = false

    private fun cls(name: String): Class<*> = try {
        Class.forName("libv2ray.$name")
    } catch (e: ClassNotFoundException) {
        throw IllegalStateException("Ядро Xray не найдено: положите libv2ray.aar в app/libs и пересоберите (см. README)")
    }

    private fun method(c: Class<*>, name: String) =
        c.methods.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: throw IllegalStateException(
                "libv2ray: нет метода $name. Доступно: " + c.methods.map { it.name }.distinct().sorted().joinToString()
            )

    @Synchronized
    private fun ensureEnv(ctx: Context) {
        if (ready) return
        // второй аргумент — ключ XUDP: base64url ровно от 32 байт
        method(cls("Libv2ray"), "initCoreEnv").invoke(null, GeoFiles.dir(ctx).absolutePath, Store.xudpKey())
        ready = true
    }

    fun start(ctx: Context, config: String, tunFd: Int) {
        try {
            ensureEnv(ctx)
            val handlerCls = cls("CoreCallbackHandler")
            val handler = Proxy.newProxyInstance(handlerCls.classLoader, arrayOf(handlerCls)) { _, m, _ ->
                when (m.name) {
                    "hashCode" -> 0
                    "equals" -> false
                    "toString" -> "CoreCallback"
                    else -> if (m.returnType == java.lang.Long.TYPE) 0L else null
                }
            }
            val ctrl = method(cls("Libv2ray"), "newCoreController").invoke(null, handler)
                ?: throw IllegalStateException("libv2ray: newCoreController вернул null")
            val startLoop = method(cls("CoreController"), "startLoop")
            if (startLoop.parameterCount >= 2) startLoop.invoke(ctrl, config, tunFd) else startLoop.invoke(ctrl, config)
            controller = ctrl
        } catch (e: InvocationTargetException) {
            throw IllegalStateException(e.targetException?.message ?: e.targetException?.toString() ?: "ошибка ядра")
        }
    }

    fun stop() {
        val c = controller ?: return
        controller = null
        runCatching { method(cls("CoreController"), "stopLoop").invoke(c) }
    }

    /** Есть ли в ядре измерение задержки через outbound (реальный пинг сервера). */
    val canMeasure: Boolean by lazy { runCatching { method(cls("Libv2ray"), "measureOutboundDelay"); true }.getOrDefault(false) }

    /** Реальная задержка HTTP-запроса через сервер (временный экземпляр ядра), мс; -1 — сервер не работает. */
    fun measure(ctx: Context, config: String, url: String): Int {
        return try {
            ensureEnv(ctx)
            val r = method(cls("Libv2ray"), "measureOutboundDelay").invoke(null, config, url)
            val ms = (r as? Number)?.toLong() ?: -1L
            if (ms > 0) ms.toInt() else -1
        } catch (e: InvocationTargetException) {
            -1
        } catch (e: IllegalStateException) {
            -1
        }
    }
}
