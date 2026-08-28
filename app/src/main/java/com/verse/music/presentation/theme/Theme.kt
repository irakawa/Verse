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


val LocalPerfProfile = staticCompositionLocalOf { PerfProfile.forTier(PerfTier.LOW) }

@Composable
fun VerseTheme(
    mode: ThemeMode = ThemeMode.DARK,
    accent: AccentTheme = AccentTheme.BRASS,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val target = remember(isDark, accent) {
        if (isDark) darkPalette(accent) else lightPalette(accent)
    }


    val spec = tween<Color>(durationMillis = 450, easing = VerseMotion.EmphasizedEase)
    val palette = VersePalette(
        isDark = target.isDark,
        void = animateColorAsState(target.void, spec, label = "void").value,
        ink = animateColorAsState(target.ink, spec, label = "ink").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        surfaceHigh = animateColorAsState(target.surfaceHigh, spec, label = "surfaceHigh").value,
        border = animateColorAsState(target.border, spec, label = "border").value,
        muted = animateColorAsState(target.muted, spec, label = "muted").value,
        accent = animateColorAsState(target.accent, spec, label = "accent").value,
        accentDim = animateColorAsState(target.accentDim, spec, label = "accentDim").value,
        onAccent = animateColorAsState(target.onAccent, spec, label = "onAccent").value,
        steel = animateColorAsState(target.steel, spec, label = "steel").value,
        rose = animateColorAsState(target.rose, spec, label = "rose").value,
        textPrimary = animateColorAsState(target.textPrimary, spec, label = "textPrimary").value,
        textEmphasis = animateColorAsState(target.textEmphasis, spec, label = "textEmphasis").value,
        textSecondary = animateColorAsState(target.textSecondary, spec, label = "textSecondary").value,
        danger = animateColorAsState(target.danger, spec, label = "danger").value,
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
