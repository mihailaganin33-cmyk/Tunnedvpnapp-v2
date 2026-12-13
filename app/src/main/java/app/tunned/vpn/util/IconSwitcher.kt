package app.tunned.vpn.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import app.tunned.vpn.MainActivity

/**
 * Смена иконки приложения: включаем выбранный activity-alias (Avatar1…Avatar6 из манифеста) и выключаем остальные.
 * Возвращает true, только если система действительно включила новый alias. Некоторые лаунчеры обновляют иконку с задержкой —
 * для них есть запасной вариант: ярлык на рабочем столе с выбранным значком.
 */
object IconSwitcher {
    private fun name(ctx: Context, alias: String) = ComponentName(ctx.packageName, "app.tunned.vpn.$alias")

    fun set(ctx: Context, alias: String): Boolean {
        val pm = ctx.packageManager
        // сначала включаем новый — иконка не пропадёт с экрана
        pm.setComponentEnabledSetting(name(ctx, alias), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        val ok = pm.getComponentEnabledSetting(name(ctx, alias)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        if (ok) {
            Avatars.all.map { it.id }.filter { it != alias }.forEach {
                pm.setComponentEnabledSetting(name(ctx, it), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            }
        }
        return ok
    }

    /** Ярлык на рабочем столе с выбранным значком (система сама спросит подтверждение). */
    fun pinShortcut(ctx: Context, avatar: Avatar): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(ctx)) return false
        val bmp = BitmapFactory.decodeResource(ctx.resources, avatar.res) ?: return false
        val info = ShortcutInfoCompat.Builder(ctx, "tunned-${avatar.id}")
            .setShortLabel("Tunned")
            .setIcon(IconCompat.createWithBitmap(bmp))
            .setIntent(Intent(ctx, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
            .build()
        return ShortcutManagerCompat.requestPinShortcut(ctx, info, null)
    }
}
