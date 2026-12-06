package com.vocab.app

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.material3.ColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat

val Serif = FontFamily.Serif
val Amber = Color(0xFFE8A317)
val Green = Color(0xFF2BA36B)
val Yellow = Color(0xFFFFD60A)
val Ink = Color(0xFF111111)
val Coral = Color(0xFFFF6B4A)
val Sky = Color(0xFF3B9AE8)
val Violet = Color(0xFF8B5CF6)

val LocalDark = compositionLocalOf { false }

class Accent(val name: String, val color: Color)

/** последний акцент — «Свой»: цвет берётся из ползунка оттенка */
val ACCENTS = listOf(
    Accent("Солнце", Color(0xFFFFC400)),
    Accent("Индиго", Color(0xFF5B5BD6)),
    Accent("Бирюза", Color(0xFF0FA3A3)),
    Accent("Коралл", Color(0xFFF0604D)),
    Accent("Изумруд", Color(0xFF1FA463)),
    Accent("Роза", Color(0xFFD6428A)),
    Accent("Свой", Color(0xFF8B5CF6))
)

class AppTheme(
    val name: String,
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val variant: Color,
    val outline: Color,
    val unlock: Int
)

/** 0 — «как в системе», последняя — «Своя» */
val THEMES = listOf(
    AppTheme("Как в системе", false, Color(0xFFF3F7FC), Color.White, Color(0xFFE5EDF7), Color(0xFFD2DDEA), 1),
    AppTheme("Классика", false, Color(0xFFFAF8F2), Color.White, Color(0xFFF0EDE2), Color(0xFFD6D1C2), 1),
    AppTheme("Снег", false, Color(0xFFF2F7FD), Color.White, Color(0xFFE3ECF7), Color(0xFFC8D6E8), 1),
    AppTheme("Мята", false, Color(0xFFE9F7EF), Color.White, Color(0xFFD3EEDF), Color(0xFFB4DBC6), 3),
    AppTheme("Персик", false, Color(0xFFFFF0E5), Color.White, Color(0xFFFFE0CC), Color(0xFFF2C9AE), 5),
    AppTheme("Лаванда", false, Color(0xFFF1ECFC), Color.White, Color(0xFFE2D9F7), Color(0xFFCABDEC), 7),
    AppTheme("Ночь", true, Color(0xFF121210), Color(0xFF1C1B18), Color(0xFF2A2924), Color(0xFF4A473F), 1),
    AppTheme("Океан", true, Color(0xFF0C1A2A), Color(0xFF14283D), Color(0xFF1D3A57), Color(0xFF2C4F73), 4),
    AppTheme("Лес", true, Color(0xFF0D1A13), Color(0xFF15291E), Color(0xFF1F3A2B), Color(0xFF2E5640), 6),
    AppTheme("Уголь", true, Color(0xFF000000), Color(0xFF111111), Color(0xFF1C1C1C), Color(0xFF333333), 8),
    AppTheme("Закат", true, Color(0xFF1A1126), Color(0xFF261A37), Color(0xFF34244B), Color(0xFF4C3670), 10),
    AppTheme("Своя", false, Color(0xFFFAF8F2), Color.White, Color(0xFFF0EDE2), Color(0xFFD6D1C2), 5)
)
val THEME_CUSTOM = THEMES.size - 1

fun customTheme(): AppTheme {
    val d = Store.cDark == 1
    val h = Store.cHue.toFloat()
    return if (d) AppTheme(
        "Своя", true, Color.hsv(h, 0.35f, 0.10f), Color.hsv(h, 0.30f, 0.16f),
        Color.hsv(h, 0.28f, 0.23f), Color.hsv(h, 0.22f, 0.34f), 5
    ) else AppTheme(
        "Своя", false, Color.hsv(h, 0.07f, 0.98f), Color.White,
        Color.hsv(h, 0.13f, 0.95f), Color.hsv(h, 0.20f, 0.84f), 5
    )
}

fun accentColor(i: Int): Color =
    if (i == ACCENTS.size - 1) Color.hsv(Store.aHue.toFloat(), 0.72f, 0.95f)
    else ACCENTS[i.coerceIn(0, ACCENTS.size - 1)].color

fun modeColor(m: Mode): Color = when (m) {
    Mode.SYNONYM -> Green
    Mode.ANTONYM -> Coral
    Mode.MEANING -> Sky
    Mode.CONTEXT -> Violet
    Mode.REVERSE -> Color(0xFFE8A317)
    Mode.FILL -> Color(0xFF0FA3A3)
    Mode.TYPE -> Color(0xFFD6428A)
    Mode.TF -> Color(0xFFFF9F1C)
    Mode.ACCENT, Mode.STRESS -> Violet
    Mode.PARONYM -> Coral
    Mode.MATCH -> Sky
    Mode.CARD -> Green
    Mode.ETYM -> Color(0xFF8B5CF6)
    Mode.USAGE -> Color(0xFF2E9BD6)
}

val BLOCK_COLORS = mapOf(
    "literature" to Color(0xFFE8604C),
    "science" to Color(0xFF3B9AE8),
    "it" to Color(0xFF8B5CF6),
    "talk" to Color(0xFFFF9F1C),
    "business" to Color(0xFF1FA463),
    "mind" to Color(0xFFD6428A),
    "art" to Color(0xFF0FA3A3),
    "law" to Color(0xFF6B7A8F),
    "health" to Color(0xFFE5484D),
    "rare" to Color(0xFF9B6BD3),
    "old" to Color(0xFFA0683C),
    "world" to Color(0xFF5B6EE1),
    "life" to Color(0xFF46B34A),
    "my" to Color(0xFF7A7A7A)
)

fun blockColor(id: String): Color = BLOCK_COLORS[id] ?: Color(0xFF7A7A7A)

private fun onColor(c: Color): Color = if (c.luminance3() > 0.55f) Color(0xFF111111) else Color.White

private fun Color.luminance3(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

private fun scheme(t: AppTheme, acc: Color): ColorScheme {
    val on = if (t.dark) Color(0xFFF2EFE6) else Color(0xFF111111)
    val onVar = if (t.dark) Color(0xFFCFCABC) else Color(0xFF4A473F)
    val pc = acc.copy(alpha = if (t.dark) 0.28f else 0.24f).compositeOver(t.surface)
    val err = if (t.dark) Color(0xFFFF8A70) else Color(0xFFD64530)
    return if (t.dark) darkColorScheme(
        primary = acc, onPrimary = onColor(acc), primaryContainer = pc, onPrimaryContainer = on,
        secondary = Color(0xFFFFD60A), onSecondary = Color(0xFF111111),
        secondaryContainer = pc, onSecondaryContainer = on, tertiary = Color(0xFF6FD39B),
        background = t.bg, onBackground = on, surface = t.surface, onSurface = on,
        surfaceVariant = t.variant, onSurfaceVariant = onVar, surfaceTint = acc,
        surfaceContainer = t.bg, surfaceContainerLow = t.bg, surfaceContainerLowest = t.bg,
        surfaceContainerHigh = t.surface, surfaceContainerHighest = t.variant,
        outline = t.outline, outlineVariant = t.outline, error = err
    ) else lightColorScheme(
        primary = acc, onPrimary = onColor(acc), primaryContainer = pc, onPrimaryContainer = on,
        secondary = Color(0xFFFFD60A), onSecondary = Color(0xFF111111),
        secondaryContainer = pc, onSecondaryContainer = on, tertiary = Color(0xFF1F7A4C),
        background = t.bg, onBackground = on, surface = t.surface, onSurface = on,
        surfaceVariant = t.variant, onSurfaceVariant = onVar, surfaceTint = acc,
        surfaceContainer = t.bg, surfaceContainerLow = t.bg, surfaceContainerLowest = t.bg,
        surfaceContainerHigh = t.surface, surfaceContainerHighest = t.variant,
        outline = t.outline, outlineVariant = t.outline, error = err
    )
}

private fun Color.compositeOver(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}

@Composable
fun VocabTheme(content: @Composable () -> Unit) {
    val sys = isSystemInDarkTheme()
    val id = Store.theme.coerceIn(0, THEMES.size - 1)
    val t: AppTheme = when (id) {
        0 -> if (sys) THEMES[6] else THEMES[1]
        THEME_CUSTOM -> customTheme()
        else -> THEMES[id]
    }
    val acc = accentColor(Store.accent)
    val cs = scheme(t, acc)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.setBackgroundDrawable(ColorDrawable(cs.background.toArgb()))
            window.statusBarColor = cs.background.toArgb()
            window.navigationBarColor = cs.background.toArgb()
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = !t.dark
            c.isAppearanceLightNavigationBars = !t.dark
        }
    }
    val d = LocalDensity.current
    val k = when (Store.fontStep) {
        0 -> 0.9f
        2 -> 1.15f
        else -> 1f
    }
    val dens = remember(d.density, d.fontScale, k) { Density(d.density, (d.fontScale * k).coerceAtMost(1.3f)) }
    CompositionLocalProvider(LocalDark provides t.dark, LocalDensity provides dens) {
        MaterialTheme(colorScheme = cs, content = content)
    }
}
