package com.verse.music.presentation.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.verse.music.core.perf.PerfProfile
import com.verse.music.core.perf.PerfTier
import com.verse.music.domain.model.AccentTheme
import com.verse.music.domain.model.ThemeMode
import com.verse.music.domain.model.ThemeScene
import com.verse.music.domain.model.WinterTint


val LocalPerfProfile = staticCompositionLocalOf { PerfProfile.forTier(PerfTier.LOW) }

@Composable
fun VerseTheme(
    mode: ThemeMode = ThemeMode.DARK,
    accent: AccentTheme = AccentTheme.BRASS,
    scene: ThemeScene = ThemeScene.STUDIO,
    winterTint: WinterTint = WinterTint.ICE,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val target = remember(isDark, accent, scene, winterTint) {
        paletteFor(scene, isDark, accent, winterTint)
    }

    val palette = VersePalette(
        scene = target.scene,
        isDark = target.isDark,
        void = animated(target.void, "void"),
        ink = animated(target.ink, "ink"),
        surface = animated(target.surface, "surface"),
        surfaceHigh = animated(target.surfaceHigh, "surfaceHigh"),
        border = animated(target.border, "border"),
        muted = animated(target.muted, "muted"),
        accent = animated(target.accent, "accent"),
        accentDim = animated(target.accentDim, "accentDim"),
        onAccent = animated(target.onAccent, "onAccent"),
        steel = animated(target.steel, "steel"),
        rose = animated(target.rose, "rose"),
        textPrimary = animated(target.textPrimary, "textPrimary"),
        textEmphasis = animated(target.textEmphasis, "textEmphasis"),
        textSecondary = animated(target.textSecondary, "textSecondary"),
        danger = animated(target.danger, "danger"),
        skyTop = animated(target.skyTop, "skyTop"),
        skyBottom = animated(target.skyBottom, "skyBottom"),
        glowA = animated(target.glowA, "glowA"),
        glowB = animated(target.glowB, "glowB"),
        particle = animated(target.particle, "particle"),
    )

    SideEffect { VerseColors.palette.value = palette }

    val colorScheme = remember(palette) {
        if (palette.isDark) {
            darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                primaryContainer = palette.accentDim,
                onPrimaryContainer = palette.textPrimary,
                secondary = palette.steel,
                onSecondary = palette.ink,
                tertiary = palette.rose,
                onTertiary = palette.ink,
                background = palette.ink,
                onBackground = palette.textPrimary,
                surface = palette.ink,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.surface,
                onSurfaceVariant = palette.textSecondary,
                surfaceContainer = palette.surface,
                surfaceContainerHigh = palette.surfaceHigh,
                surfaceContainerHighest = palette.surfaceHigh,
                error = palette.danger,
                outline = palette.border,
            )
        } else {
            lightColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                primaryContainer = palette.accentDim,
                onPrimaryContainer = palette.textPrimary,
                secondary = palette.steel,
                onSecondary = palette.ink,
                tertiary = palette.rose,
                onTertiary = palette.ink,
                background = palette.ink,
                onBackground = palette.textPrimary,
                surface = palette.ink,
                onSurface = palette.textPrimary,
                surfaceVariant = palette.surface,
                onSurfaceVariant = palette.textSecondary,
                surfaceContainer = palette.surface,
                surfaceContainerHigh = palette.surfaceHigh,
                surfaceContainerHighest = palette.surfaceHigh,
                error = palette.danger,
                outline = palette.border,
            )
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VerseTypography,
        shapes = VerseShapes,
    ) {



        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colorScheme.background,
            contentColor = colorScheme.onBackground,
            content = content,
        )
    }
}

@Composable
private fun animated(target: Color, label: String): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 600, easing = VerseMotion.EmphasizedEase),
        label = label,
    ).value
