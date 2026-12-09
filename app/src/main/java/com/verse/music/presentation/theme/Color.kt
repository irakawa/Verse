package com.verse.music.presentation.theme

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import com.verse.music.domain.model.AccentTheme
import com.verse.music.domain.model.ThemeScene

data class VersePalette(
    val scene: ThemeScene,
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
    val skyTop: Color,
    val skyBottom: Color,
    val glowA: Color,
    val glowB: Color,
    val particle: Color,
)

fun paletteFor(scene: ThemeScene, isDark: Boolean, accent: AccentTheme): VersePalette = when (scene) {
    ThemeScene.WINTER -> if (isDark) winterNight else winterDay
    ThemeScene.SPRING -> if (isDark) springNight else springDay
    ThemeScene.SUMMER -> if (isDark) summerNight else summerDay
    ThemeScene.AUTUMN -> if (isDark) autumnNight else autumnDay
    ThemeScene.STUDIO, ThemeScene.AUTO -> if (isDark) studioNight(accent) else studioDay(accent)
}

private fun studioNight(theme: AccentTheme) = VersePalette(
    scene = ThemeScene.STUDIO,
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
    skyTop = Color(0xFF181822),
    skyBottom = Color(0xFF0A0A0F),
    glowA = Color(theme.accentDim).copy(alpha = 0.45f),
    glowB = Color(0xFF2C2C4E),
    particle = Color(theme.accent),
)

private fun studioDay(theme: AccentTheme) = VersePalette(
    scene = ThemeScene.STUDIO,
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
    skyTop = Color(0xFFF1EEE4),
    skyBottom = Color(0xFFFAF8F3),
    glowA = Color(theme.accent).copy(alpha = 0.30f),
    glowB = Color(0xFFE2DDF0),
    particle = Color(theme.accentDim),
)

private val winterNight = VersePalette(
    scene = ThemeScene.WINTER,
    isDark = true,
    void = Color(0xFF080C12),
    ink = Color(0xFF0E131B),
    surface = Color(0xFF161D28),
    surfaceHigh = Color(0xFF1F2836),
    border = Color(0xFF2C3848),
    muted = Color(0xFF4A5A70),
    accent = Color(0xFF9AD0F5),
    accentDim = Color(0xFF4F86B0),
    onAccent = Color(0xFF08121C),
    steel = Color(0xFF8FA3BC),
    rose = Color(0xFFEE8FA8),
    textPrimary = Color(0xFFE6EDF5),
    textEmphasis = Color(0xFFF4F8FC),
    textSecondary = Color(0xFF8FA3BC),
    danger = Color(0xFFF06A6E),
    skyTop = Color(0xFF16273B),
    skyBottom = Color(0xFF080C12),
    glowA = Color(0xFF2E5682),
    glowB = Color(0xFF3B3668),
    particle = Color(0xFFE4F0FB),
)

private val winterDay = VersePalette(
    scene = ThemeScene.WINTER,
    isDark = false,
    void = Color(0xFFE6EDF4),
    ink = Color(0xFFF2F6FA),
    surface = Color(0xFFFBFDFE),
    surfaceHigh = Color(0xFFDFE8F1),
    border = Color(0xFFC8D4E0),
    muted = Color(0xFF98A8B8),
    accent = Color(0xFF17588A),
    accentDim = Color(0xFF8CC0E6),
    onAccent = Color(0xFFF8FCFF),
    steel = Color(0xFF5A6E84),
    rose = Color(0xFFB83A62),
    textPrimary = Color(0xFF16202C),
    textEmphasis = Color(0xFF0A121C),
    textSecondary = Color(0xFF475A6E),
    danger = Color(0xFFC0303A),
    skyTop = Color(0xFFDCE8F4),
    skyBottom = Color(0xFFF6F9FC),
    glowA = Color(0xFFB4D2EE),
    glowB = Color(0xFFD6CFF0),
    particle = Color(0xFF8FAECB),
)

private val springNight = VersePalette(
    scene = ThemeScene.SPRING,
    isDark = true,
    void = Color(0xFF090D0B),
    ink = Color(0xFF0F1512),
    surface = Color(0xFF17201B),
    surfaceHigh = Color(0xFF202C25),
    border = Color(0xFF2E3D33),
    muted = Color(0xFF4C6355),
    accent = Color(0xFFA8DC8C),
    accentDim = Color(0xFF5E9A4A),
    onAccent = Color(0xFF0B140D),
    steel = Color(0xFF93AD9C),
    rose = Color(0xFFF2A6C2),
    textPrimary = Color(0xFFE8F0EA),
    textEmphasis = Color(0xFFF5FAF6),
    textSecondary = Color(0xFF93AD9C),
    danger = Color(0xFFF06A6E),
    skyTop = Color(0xFF172A20),
    skyBottom = Color(0xFF090D0B),
    glowA = Color(0xFF2F6142),
    glowB = Color(0xFF63385A),
    particle = Color(0xFFF7C4D8),
)

private val springDay = VersePalette(
    scene = ThemeScene.SPRING,
    isDark = false,
    void = Color(0xFFE8F0E2),
    ink = Color(0xFFF4F8F0),
    surface = Color(0xFFFDFEFB),
    surfaceHigh = Color(0xFFE0EBD8),
    border = Color(0xFFC9D8BF),
    muted = Color(0xFF9AAD90),
    accent = Color(0xFF256126),
    accentDim = Color(0xFFA6D98A),
    onAccent = Color(0xFFF8FFF6),
    steel = Color(0xFF5C7458),
    rose = Color(0xFFBD4675),
    textPrimary = Color(0xFF18231A),
    textEmphasis = Color(0xFF0C140D),
    textSecondary = Color(0xFF4A5F47),
    danger = Color(0xFFC0303A),
    skyTop = Color(0xFFE1EFD9),
    skyBottom = Color(0xFFF8FBF4),
    glowA = Color(0xFFC6E4AC),
    glowB = Color(0xFFF7CFDF),
    particle = Color(0xFFE58BB0),
)

private val summerNight = VersePalette(
    scene = ThemeScene.SUMMER,
    isDark = true,
    void = Color(0xFF0D0910),
    ink = Color(0xFF150F17),
    surface = Color(0xFF1F1722),
    surfaceHigh = Color(0xFF2A1F2E),
    border = Color(0xFF3A2C40),
    muted = Color(0xFF644E6A),
    accent = Color(0xFFFF9A6C),
    accentDim = Color(0xFFC25A3A),
    onAccent = Color(0xFF1A0C08),
    steel = Color(0xFFC2AEC5),
    rose = Color(0xFFFF7A9A),
    textPrimary = Color(0xFFF2EAF2),
    textEmphasis = Color(0xFFFCF6FA),
    textSecondary = Color(0xFFC2AEC5),
    danger = Color(0xFFF06A6E),
    skyTop = Color(0xFF2E1A33),
    skyBottom = Color(0xFF0D0910),
    glowA = Color(0xFF9C4034),
    glowB = Color(0xFF8A6A22),
    particle = Color(0xFFFFDC8F),
)

private val summerDay = VersePalette(
    scene = ThemeScene.SUMMER,
    isDark = false,
    void = Color(0xFFFBEBDD),
    ink = Color(0xFFFFF6EE),
    surface = Color(0xFFFFFCF8),
    surfaceHigh = Color(0xFFF6E2D0),
    border = Color(0xFFE6CDB8),
    muted = Color(0xFFBFA08A),
    accent = Color(0xFF9E3212),
    accentDim = Color(0xFFFFB08A),
    onAccent = Color(0xFFFFF8F4),
    steel = Color(0xFF8A6650),
    rose = Color(0xFFC92F5E),
    textPrimary = Color(0xFF2A1810),
    textEmphasis = Color(0xFF180C06),
    textSecondary = Color(0xFF6B4F3F),
    danger = Color(0xFFC0303A),
    skyTop = Color(0xFFFFE3CC),
    skyBottom = Color(0xFFFFF8F0),
    glowA = Color(0xFFFFC48A),
    glowB = Color(0xFFFFD3DC),
    particle = Color(0xFFEF9A3A),
)

private val autumnNight = VersePalette(
    scene = ThemeScene.AUTUMN,
    isDark = true,
    void = Color(0xFF0E0A07),
    ink = Color(0xFF16110D),
    surface = Color(0xFF201912),
    surfaceHigh = Color(0xFF2B2118),
    border = Color(0xFF3C2F22),
    muted = Color(0xFF665340),
    accent = Color(0xFFF09A5C),
    accentDim = Color(0xFFA8572A),
    onAccent = Color(0xFF1A0E06),
    steel = Color(0xFFC6B49E),
    rose = Color(0xFFD9604A),
    textPrimary = Color(0xFFF2EBE2),
    textEmphasis = Color(0xFFFBF6EF),
    textSecondary = Color(0xFFC6B49E),
    danger = Color(0xFFF06A6E),
    skyTop = Color(0xFF2C1D12),
    skyBottom = Color(0xFF0E0A07),
    glowA = Color(0xFF8A4A20),
    glowB = Color(0xFF6C5C22),
    particle = Color(0xFFDDA844),
)

private val autumnDay = VersePalette(
    scene = ThemeScene.AUTUMN,
    isDark = false,
    void = Color(0xFFF0E4D2),
    ink = Color(0xFFF9F2E8),
    surface = Color(0xFFFEFAF4),
    surfaceHigh = Color(0xFFEADCC6),
    border = Color(0xFFD8C6AA),
    muted = Color(0xFFB09A7C),
    accent = Color(0xFF863C0D),
    accentDim = Color(0xFFE8A26A),
    onAccent = Color(0xFFFFF8F0),
    steel = Color(0xFF7A6448),
    rose = Color(0xFFB03A28),
    textPrimary = Color(0xFF2A1E12),
    textEmphasis = Color(0xFF180F06),
    textSecondary = Color(0xFF614E38),
    danger = Color(0xFFC0303A),
    skyTop = Color(0xFFF2E0C6),
    skyBottom = Color(0xFFFBF5EC),
    glowA = Color(0xFFF0C488),
    glowB = Color(0xFFE2D2A0),
    particle = Color(0xFFC98A2E),
)

object VerseColors {
    internal val palette = mutableStateOf(paletteFor(ThemeScene.STUDIO, true, AccentTheme.BRASS))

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
    val SkyTop: Color get() = palette.value.skyTop
    val SkyBottom: Color get() = palette.value.skyBottom
    val GlowA: Color get() = palette.value.glowA
    val GlowB: Color get() = palette.value.glowB
    val Particle: Color get() = palette.value.particle
    val isDark: Boolean get() = palette.value.isDark
    val scene: ThemeScene get() = palette.value.scene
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
