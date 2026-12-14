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

/** Black: чистый чёрный, монохромные детали. */
val BlackPalette = Palette(
    "black", "Black", true,
    bg = Color(0xFF000000), card = Color(0xFF0B0B0D), chip = Color(0xFF17181B), border = Color(0xFF1F2024),
    text = Color(0xFFF2F3F5), sub = Color(0xFF8B8D95), accent = Color(0xFFE6E8EC), onAccent = Color(0xFF0B0B0D),
)
val WhitePalette = Palette(
    "white", "White", false,
    bg = Color(0xFFF4F5F7), card = Color(0xFFFFFFFF), chip = Color(0xFFECEEF1), border = Color(0xFFE0E3E8),
    text = Color(0xFF0D1117), sub = Color(0xFF667085), accent = Color(0xFF2563EB), onAccent = Color.White,
)
/**
 * Tunned Blue — как зелёная тема у INCY: фон и карточки нейтральные тёмные, а синий (#3D8BFF) используется только
 * для деталей: кнопка подключения, активная вкладка, названия, индикаторы, чипы, переключатели.
 */
val BluePalette = Palette(
    "blue", "Tunned Blue", true,
    bg = Color(0xFF000000), card = Color(0xFF0B0C0F), chip = Color(0xFF15171C), border = Color(0xFF1C2230),
    text = Color(0xFFF2F4F8), sub = Color(0xFF8B93A5), accent = Color(0xFF3D8BFF), onAccent = Color.White,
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
