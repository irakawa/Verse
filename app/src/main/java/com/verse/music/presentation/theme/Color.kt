package com.verse.music.presentation.theme

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import com.verse.music.domain.model.AccentTheme







data class VersePalette(
    val isDark: Boolean,

    val void: Color,

    val ink: Color,

    val surface: Color,

    val surfaceHigh: Color,

    val border: Color,

    val muted: Color,
    val accent: Color,

    val accentDim: Color,
    val onAccent: Color,

    val steel: Color,
    val rose: Color,
    val textPrimary: Color,

    val textEmphasis: Color,
    val textSecondary: Color,
    val danger: Color,
)

fun darkPalette(theme: AccentTheme): VersePalette = VersePalette(
    isDark = true,
    void = Color(0xFF0A0A0F),
    ink = Color(0xFF111118),
    surface = Color(0xFF1A1A24),
    surfaceHigh = Color(0xFF22222F),
    border = Color(0xFF2A2A3A),
    muted = Color(0xFF4A4A6A),
    accent = Color(theme.accent),
    accentDim = Color(theme.accentDim),
    onAccent = Color(theme.onAccent),
    steel = Color(0xFF8A8AAA),
    rose = Color(0xFFE85D75),
    textPrimary = Color(0xFFE8E8F0),
    textEmphasis = Color(0xFFF5F5FF),
    textSecondary = Color(0xFF8A8AAA),
    danger = Color(0xFFE5484D),
)





fun lightPalette(theme: AccentTheme): VersePalette = VersePalette(
    isDark = false,
    void = Color(0xFFEFEDE6),
    ink = Color(0xFFF7F5F0),
    surface = Color(0xFFFDFCF9),
    surfaceHigh = Color(0xFFEAE7DE),
    border = Color(0xFFD8D4C8),
    muted = Color(0xFFA5A08F),
    accent = Color(theme.accentDim),
    accentDim = Color(theme.accent),
    onAccent = Color(0xFFFDFCF9),
    steel = Color(0xFF6A6A8A),
    rose = Color(0xFF9B1239),
    textPrimary = Color(0xFF1A1A24),
    textEmphasis = Color(0xFF0A0A0F),
    textSecondary = Color(0xFF5A5A72),
    danger = Color(0xFFC0303A),
)






object VerseColors {
    internal val palette = mutableStateOf(darkPalette(AccentTheme.BRASS))

    val Void: Color get() = palette.value.void
    val Ink: Color get() = palette.value.ink
    val Surface: Color get() = palette.value.surface
    val SurfaceHigh: Color get() = palette.value.surfaceHigh
    val Border: Color get() = palette.value.border
    val Muted: Color get() = palette.value.muted
    val Brass: Color get() = palette.value.accent
    val BrassDim: Color get() = palette.value.accentDim
    val OnBrass: Color get() = palette.value.onAccent
    val Steel: Color get() = palette.value.steel
    val Rose: Color get() = palette.value.rose
    val TextPrimary: Color get() = palette.value.textPrimary
    val TextEmphasis: Color get() = palette.value.textEmphasis
    val TextSecondary: Color get() = palette.value.textSecondary
    val Danger: Color get() = palette.value.danger
    val isDark: Boolean get() = palette.value.isDark
}





fun adaptiveAccent(artworkColor: Color?): Color {
    if (artworkColor == null) return VerseColors.Brass
    val t = 0.30f
    return Color(
        red = VerseColors.Brass.red * (1 - t) + artworkColor.red * t,
        green = VerseColors.Brass.green * (1 - t) + artworkColor.green * t,
        blue = VerseColors.Brass.blue * (1 - t) + artworkColor.blue * t,
    )
}
