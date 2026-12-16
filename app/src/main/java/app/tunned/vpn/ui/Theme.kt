package app.tunned.vpn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
    val glass: Boolean = false,
    val dialog: Color = card,
) {
    /** Тёмные значки системных панелей (на светлом стеклянном фоне). */
    val darkIcons: Boolean get() = glass || !dark
}

/**
 * Tunned Glass — фирменный Soft Glassmorphism: холодный голубовато-серый фон с мягкими световыми пятнами и полупрозрачные
 * «матовые» поверхности с тонкой светлой границей. Основной текст белый, второстепенный — #E5EDF2.
 */
val GlassPalette = Palette(
    "glass", "Tunned Glass", true,
    bg = Color(0xFF91AFC1), card = Color(0x8C5F7F95), chip = Color(0x2EFFFFFF), border = Color(0x47FFFFFF),
    text = Color(0xFFFFFFFF), sub = Color(0xFFE5EDF2), accent = Color(0xFFD7E5ED), onAccent = Color(0xFF2E4A5E),
    glass = true, dialog = Color(0xFF58788E),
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

val Palettes = listOf(GlassPalette, BlackPalette, WhitePalette, BluePalette)
fun paletteOf(id: String): Palette = Palettes.firstOrNull { it.id == id } ?: GlassPalette

fun resolvePalette(id: String, systemDark: Boolean): Palette =
    if (id == "system") (if (systemDark) BlackPalette else WhitePalette) else paletteOf(id)

fun themeTitle(id: String): String = if (id == "system") "Системная" else paletteOf(id).title

val LocalPalette = staticCompositionLocalOf { GlassPalette }

/**
 * Фон экрана. Для Glass — многослойный градиент (#B9D0DC → #91AFC1 → #66869B) и крупные размытые световые пятна
 * (#D7E5ED, #829FB2, #405D72). Рисуется один раз, без анимаций и реального размытия — не нагружает устройство.
 */
@Composable
fun Modifier.appBackground(): Modifier {
    val p = LocalPalette.current
    if (!p.glass) return this.background(p.bg)
    return this
        .background(Brush.verticalGradient(listOf(Color(0xFFB4CCD9), Color(0xFF91AFC1), Color(0xFF6C8CA1))))
        .drawBehind {
            val w = size.width
            val h = size.height
            fun blob(color: Color, cx: Float, cy: Float, r: Float) {
                drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), center = Offset(cx, cy), radius = r), radius = r, center = Offset(cx, cy))
            }
            blob(Color(0xFFD7E5ED).copy(alpha = 0.55f), w * 0.12f, h * 0.30f, w * 0.85f)
            blob(Color(0xFF829FB2).copy(alpha = 0.55f), w * 0.98f, h * 0.55f, w * 0.75f)
            blob(Color(0xFF405D72).copy(alpha = 0.50f), w * 0.15f, h * 1.00f, w * 0.90f)
        }
}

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
