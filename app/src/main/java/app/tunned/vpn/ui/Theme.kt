package app.tunned.vpn.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

class Palette(
    val id: String,
    val title: String,
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val chip: Color,
    val border: Color,
    val text: Color,
    val sub: Color,
    val accent: Color,
    val onAccent: Color,
)

val BlackPalette = Palette(
    "black", "Black", true,
    bg = Color(0xFF000000), card = Color(0xFF0C0C0F), chip = Color(0xFF17181C), border = Color(0xFF1E1F25),
    text = Color(0xFFF2F4F8), sub = Color(0xFF8A90A0), accent = Color(0xFF5B8DEF), onAccent = Color.White,
)
val WhitePalette = Palette(
    "white", "White", false,
    bg = Color(0xFFF3F5F9), card = Color(0xFFFFFFFF), chip = Color(0xFFEAEDF3), border = Color(0xFFDFE3EB),
    text = Color(0xFF0C1220), sub = Color(0xFF677188), accent = Color(0xFF1F5BFF), onAccent = Color.White,
)
/** Фирменная: тёмно-синяя основа и яркий синий акцент — как зелёная тема у INCY, без заливки всего экрана синим. */
val BluePalette = Palette(
    "blue", "Tunned Blue", true,
    bg = Color(0xFF050A1B), card = Color(0xFF0A1431), chip = Color(0xFF111F47), border = Color(0xFF1A2B5E),
    text = Color(0xFFE9F0FF), sub = Color(0xFF8CA0CC), accent = Color(0xFF3D8BFF), onAccent = Color.White,
)

val Palettes = listOf(BlackPalette, WhitePalette, BluePalette)
fun paletteOf(id: String): Palette = Palettes.firstOrNull { it.id == id } ?: BlackPalette

fun resolvePalette(id: String, systemDark: Boolean): Palette =
    if (id == "system") (if (systemDark) BlackPalette else WhitePalette) else paletteOf(id)

fun themeTitle(id: String): String = if (id == "system") "Системная" else paletteOf(id).title

val LocalPalette = staticCompositionLocalOf { BlackPalette }

val Good = Color(0xFF3DD68C)
val Warn = Color(0xFFF5B73B)
val Bad = Color(0xFFF2635F)

@Composable
fun TunnedTheme(themeId: String, content: @Composable () -> Unit) {
    val p = resolvePalette(themeId, isSystemInDarkTheme())
    val scheme = if (p.dark) {
        darkColorScheme(primary = p.accent, onPrimary = p.onAccent, background = p.bg, surface = p.card, onSurface = p.text, onBackground = p.text)
    } else {
        lightColorScheme(primary = p.accent, onPrimary = p.onAccent, background = p.bg, surface = p.card, onSurface = p.text, onBackground = p.text)
    }
    // компактный интерфейс: крупный системный масштаб шрифта не раздувает экран
    val d = LocalDensity.current
    CompositionLocalProvider(
        LocalPalette provides p,
        LocalDensity provides Density(d.density, minOf(d.fontScale, 0.95f)),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
