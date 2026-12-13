package app.tunned.vpn.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tunned.vpn.data.Probe
import app.tunned.vpn.data.Server
import kotlinx.coroutines.delay

/** Плавное появление карточек: прозрачность + лёгкий сдвиг снизу. */
@Composable
fun Modifier.appear(index: Int = 0): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(minOf(index, 8) * 45L)
        a.animateTo(1f, tween(380))
    }
    return this.graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 22.dp.toPx()
    }
}

@Composable
fun TCard(modifier: Modifier = Modifier, selected: Boolean = false, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(p.card)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) p.accent else p.border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content,
    )
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) {
    Text(
        text, color = LocalPalette.current.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
    )
}

@Composable
fun ScreenTitle(title: String, onBack: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            RoundBtn(Icons.Rounded.ArrowBack, onBack)
            Spacer(Modifier.width(10.dp))
        }
        Text(title, color = p.text, fontSize = if (onBack != null) 20.sp else 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (onBack != null) {
            Text(
                "Готово", color = p.accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onBack).padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
        trailing()
    }
}

@Composable
fun RoundBtn(icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, accent: Boolean = false, spinning: Boolean = false) {
    val p = LocalPalette.current
    val tint = if (accent) p.onAccent else p.text
    Box(
        modifier.size(36.dp).clip(CircleShape).background(if (accent) p.accent else p.chip).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (spinning) {
            val inf = rememberInfiniteTransition(label = "spin")
            val angle by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "angle")
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp).rotate(angle))
        } else {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    val p = LocalPalette.current
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(if (enabled) p.accent else p.chip)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (enabled) p.onAccent else p.sub, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = if (enabled) p.onAccent else p.sub, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) p.accent else p.chip)
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 8.dp),
    ) {
        Text(text, color = if (selected) p.onAccent else p.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

/** Прямоугольный флаг страны (эмодзи-набор Noto — реальные флаги, без круглых масок). */
@Composable
fun FlagBox(flag: String, modifier: Modifier = Modifier) {
    Box(modifier.size(width = 38.dp, height = 28.dp), contentAlignment = Alignment.Center) {
        Text(flag, fontSize = 24.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
fun StabilityBars(stability: Int, color: Color) {
    val p = LocalPalette.current
    val filled = when { stability >= 85 -> 4; stability >= 65 -> 3; stability >= 40 -> 2; stability > 0 -> 1; else -> 0 }
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 1..4) {
            Box(Modifier.width(4.dp).height((4 + i * 3).dp).clip(RoundedCornerShape(1.5.dp)).background(if (i <= filled) color else p.border))
        }
    }
}

fun stateOf(pr: Probe?): Pair<String, Color> = when {
    pr == null -> "Не проверен" to Color.Unspecified
    !pr.available -> "Недоступен" to Bad
    pr.stability >= 80 -> "Стабильный" to Good
    pr.stability >= 50 -> "Нестабильный" to Warn
    else -> "Плохой канал" to Bad
}

@Composable
fun ServerCard(
    s: Server, selected: Boolean, probe: Probe?, fav: Boolean, pingMode: String,
    onClick: () -> Unit, onFav: () -> Unit, measuring: Boolean = false,
) {
    val p = LocalPalette.current
    val (stateText, stateColor0) = stateOf(probe)
    val stateColor = if (stateColor0 == Color.Unspecified) p.sub else stateColor0
    TCard(selected = selected, onClick = onClick) {
        Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            FlagBox(s.flag)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StabilityBars(probe?.stability ?: 0, stateColor)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        s.location.ifEmpty { stateText }, color = if (s.location.isEmpty()) stateColor else p.sub,
                        fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            PingView(probe, pingMode, measuring)
            Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onFav), contentAlignment = Alignment.Center) {
                Icon(if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, null, tint = if (fav) Warn else p.sub, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun SettingRow(title: String, subtitle: String? = null, value: String? = null, onClick: (() -> Unit)? = null, leading: @Composable (() -> Unit)? = null) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, color = p.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        }
        if (value != null) Text(value, color = p.sub, fontSize = 15.sp, modifier = Modifier.widthIn(max = 150.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onClick != null) Icon(Icons.Rounded.ChevronRight, null, tint = p.sub)
    }
}

@Composable
fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, color = p.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = p.accent, checkedThumbColor = p.onAccent,
                uncheckedTrackColor = p.chip, uncheckedThumbColor = p.sub, uncheckedBorderColor = p.border,
            ),
        )
    }
}

@Composable
fun Divider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(LocalPalette.current.border))
}

@Composable
fun Segmented(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.chip).padding(4.dp)) {
        options.forEach { (id, label) ->
            val on = id == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) p.accent else Color.Transparent)
                    .clickable { onSelect(id) }.padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (on) p.onAccent else p.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}


/** Уровень по реальному пингу: 0 — хороший, 1 — средний, 2 — плохой. Недоступный сервер обрабатывается отдельно (n/a). */
private fun pingLevel(ms: Int): Int = if (ms < 100) 0 else if (ms < 250) 1 else 2

private fun levelColor(level: Int): Color = when (level) { 0 -> Good; 1 -> Warn; else -> Bad }

/** Хороший — 4 зелёные полоски, средний — 3 жёлтые, плохой — 1 красная. */
@Composable
private fun PingBars(level: Int) {
    val p = LocalPalette.current
    val filled = when (level) { 0 -> 4; 1 -> 3; else -> 1 }
    val color = levelColor(level)
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 1..4) Box(Modifier.width(4.dp).height((5 + i * 3).dp).clip(RoundedCornerShape(1.5.dp)).background(if (i <= filled) color else p.border))
    }
}

@Composable
private fun PingText(ms: Int) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Пинг", color = p.sub, fontSize = 11.sp)
        Spacer(Modifier.width(4.dp))
        Text("$ms мс", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

/**
 * Режимы: digits — цветной кружок и «Пинг N мс», bars — шкала, both — шкала и «Пинг N мс».
 * Сервер, не ответивший ни на одну пробу, — красный индикатор и n/a (высокий пинг сюда не попадает).
 * Во время замера значение мерцает, а новое значение появляется плавно.
 */
@Composable
fun PingView(pr: Probe?, mode: String, measuring: Boolean = false) {
    val p = LocalPalette.current
    val pulse = if (measuring) {
        val inf = rememberInfiniteTransition(label = "pingPulse")
        val a by inf.animateFloat(0.35f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "a")
        a
    } else 1f
    if (pr == null) {
        if (measuring) Box(Modifier.size(9.dp).alpha(pulse).clip(CircleShape).background(p.sub))
        return
    }
    AnimatedContent(
        targetState = if (pr.available) pr.medianMs else -1,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
        modifier = Modifier.alpha(pulse),
        label = "ping",
    ) { ms ->
        if (ms < 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(Bad))
                Spacer(Modifier.width(5.dp))
                Text("n/a", color = Bad, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        } else {
            val level = pingLevel(ms)
            when (mode) {
                "bars" -> PingBars(level)
                "both" -> Row(verticalAlignment = Alignment.CenterVertically) {
                    PingBars(level)
                    Spacer(Modifier.width(6.dp))
                    PingText(ms)
                }
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(levelColor(level)))
                    Spacer(Modifier.width(6.dp))
                    PingText(ms)
                }
            }
        }
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val p = LocalPalette.current
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).border(1.dp, p.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = p.text, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Компактная строка главного меню настроек: маленькая цветная иконка, название, краткое значение. */
@Composable
fun HubRow(icon: ImageVector, tint: Color, title: String, value: String? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = .16f)).border(1.dp, tint.copy(alpha = .35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(12.dp))
        Text(title, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        if (value != null) Text(value, color = p.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 130.dp))
        Icon(Icons.Rounded.ChevronRight, null, tint = p.sub, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun ThinDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 60.dp).height(1.dp).background(LocalPalette.current.border))
}

@Composable
fun OptionRow(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, color = p.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        }
        if (selected) Icon(Icons.Rounded.Check, null, tint = p.accent)
    }
}
