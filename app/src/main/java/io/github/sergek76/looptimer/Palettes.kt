package io.github.sergek76.looptimer

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

// Палитры: по пять для тёмной и светлой темы. Каждая строится по колористике:
// фон и карточки — тонированные оттенком основного цвета (монохром),
// акцент — насыщенный цвет того же или соседнего тона, второй цвет орбиты — по гармонии
// (аналоговой — соседний по кругу, или сплит-комплементарной — для контраста).

data class Palette(
    val accent: Color,
    val onAccent: Color,
    val bg: Color,
    val card: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val orbitA: Color,   // кольцо и шарик орбиты (на тёмном глобусе — всегда яркие)
    val orbitB: Color,
    val dark: Boolean
)

private fun dark(accent: Long, bg: Long, card: Long, line: Long, orbitB: Long, onAccent: Long = bg, orbitA: Long = accent) =
    Palette(Color(accent), Color(onAccent), Color(bg), Color(card), Color(line),
        Color(0xFFE6EDF7), Color(0xFF8B97B0), Color(orbitA), Color(orbitB), dark = true)

private fun light(accent: Long, bg: Long, card: Long, line: Long, orbitA: Long, orbitB: Long, onAccent: Long = 0xFFFFFFFF) =
    Palette(Color(accent), Color(onAccent), Color(bg), Color(card), Color(line),
        Color(0xFF0F172A), Color(0xFF475569), Color(orbitA), Color(orbitB), dark = false)

/** Тёмные: Космос, Северное сияние, Туманность, Закат, Рубин, Графит (моноцветные — последними) */
val DarkPalettes = listOf(
    // ночной синий + голубой акцент, бирюзово-зелёный — аналоговая гармония
    dark(0xFF38BDF8, 0xFF0A0F1F, 0xFF141B2E, 0xFF2A3550, orbitB = 0xFF34D399),
    // глубокий зелёный + изумруд, фиолетовый — сплит-комплемент, как в настоящем сиянии
    dark(0xFF34D399, 0xFF06130F, 0xFF10231C, 0xFF234238, orbitB = 0xFFA78BFA),
    // индиго + фиалка, розовый — аналоговая тёплая сторона
    dark(0xFFA78BFA, 0xFF0D0A1C, 0xFF1A1530, 0xFF33295A, orbitB = 0xFFF472B6),
    // тёплый тёмно-коричневый + оранжевый, маджента — аналоговый закат
    dark(0xFFFB923C, 0xFF140C08, 0xFF241711, 0xFF45291C, orbitB = 0xFFF472B6),
    // тёмное вино + розовый рубин, янтарь — сплит-комплемент
    dark(0xFFFB7185, 0xFF14080C, 0xFF24111A, 0xFF45202F, orbitB = 0xFFFBBF24),
    // нейтральный графит + светлый акцент, орбита голубая для жизни
    dark(0xFFE5E7EB, 0xFF0F0F11, 0xFF1B1B1F, 0xFF2E2E34, orbitB = 0xFF34D399, onAccent = 0xFF111113, orbitA = 0xFF38BDF8)
)

/** Светлые: Утро, Мята, Лаванда, Апельсин, Персик, Бумага */
val LightPalettes = listOf(
    light(0xFF0284C7, 0xFFF5F8FC, 0xFFE6EEF7, 0xFFC7D5E6, 0xFF38BDF8, 0xFF34D399),
    light(0xFF059669, 0xFFF2FAF6, 0xFFE0F2E9, 0xFFBFDCCF, 0xFF34D399, 0xFF38BDF8),
    light(0xFF7C3AED, 0xFFF7F5FD, 0xFFECE7FA, 0xFFD4CBF0, 0xFFA78BFA, 0xFFF472B6),
    light(0xFFEA580C, 0xFFFFF7F2, 0xFFF9E8DD, 0xFFEBCDB9, 0xFFFB923C, 0xFFF472B6),
    // персик: мягкий светлый акцент с тёмно-коричневым текстом (белый на нём не читается)
    light(0xFFF4A988, 0xFFFFF6F1, 0xFFFCE6DC, 0xFFF1CDBD, 0xFFFDBA9A, 0xFFFDA4AF, onAccent = 0xFF4A2318),
    light(0xFF1F2937, 0xFFFAFAF9, 0xFFF0EFEC, 0xFFD9D6D0, 0xFF38BDF8, 0xFFF59E0B)
)

/** Цвета кольца и орбиты на карточке таймера. */
data class OrbitColors(val primary: Color, val secondary: Color)

val LocalOrbitColors = staticCompositionLocalOf { OrbitColors(Color(0xFF38BDF8), Color(0xFF34D399)) }

/** «Небо» для космоса: в тёмной теме — сама палитра, в светлой — её ночная пара
 *  (Утро→Космос, Мята→Сияние, Лаванда→Туманность, Апельсин→Закат, Персик→Рубин, Бумага→Графит). */
val LocalSkyPalette = staticCompositionLocalOf { DarkPalettes[0] }

fun Palette.orbitColors() = OrbitColors(orbitA, orbitB)

fun Palette.colorScheme(): ColorScheme {
    val container = accent.copy(alpha = if (dark) 0.22f else 0.14f).compositeOver(bg)
    val raised = (if (dark) Color.White else Color.Black)
    return if (dark) {
        darkColorScheme(
            primary = accent, onPrimary = onAccent,
            primaryContainer = container, onPrimaryContainer = text,
            secondary = accent, onSecondary = onAccent,
            secondaryContainer = container, onSecondaryContainer = text,
            tertiary = orbitB, onTertiary = bg,
            background = bg, onBackground = text,
            surface = bg, onSurface = text,
            surfaceVariant = card, onSurfaceVariant = muted,
            surfaceTint = accent,
            outline = line, outlineVariant = line,
            inverseSurface = text, inverseOnSurface = bg, inversePrimary = accent,
            surfaceContainerLowest = bg,
            surfaceContainerLow = card,
            surfaceContainer = card,
            surfaceContainerHigh = raised.copy(alpha = 0.04f).compositeOver(card),
            surfaceContainerHighest = raised.copy(alpha = 0.08f).compositeOver(card),
            surfaceBright = raised.copy(alpha = 0.08f).compositeOver(card),
            surfaceDim = bg
        )
    } else {
        lightColorScheme(
            primary = accent, onPrimary = onAccent,
            primaryContainer = container, onPrimaryContainer = text,
            secondary = accent, onSecondary = onAccent,
            secondaryContainer = container, onSecondaryContainer = text,
            tertiary = accent, onTertiary = onAccent,
            background = bg, onBackground = text,
            surface = bg, onSurface = text,
            surfaceVariant = card, onSurfaceVariant = muted,
            surfaceTint = accent,
            outline = line, outlineVariant = line,
            inverseSurface = Color(0xFF1E293B), inverseOnSurface = bg, inversePrimary = orbitA,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = bg,
            surfaceContainer = card,
            surfaceContainerHigh = card,
            surfaceContainerHighest = raised.copy(alpha = 0.04f).compositeOver(card),
            surfaceBright = Color.White,
            surfaceDim = card
        )
    }
}
