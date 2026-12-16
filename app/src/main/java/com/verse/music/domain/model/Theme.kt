package com.verse.music.domain.model


enum class ThemeMode { DARK, LIGHT, SYSTEM }








enum class AccentTheme(
    val accent: Long,
    val accentDim: Long,
    val onAccent: Long,
) {

    BRASS(0xFFC9A84C, 0xFF8B6E2E, 0xFF0A0A0F),


    OCEAN(0xFF4C7FC9, 0xFF2A4A8B, 0xFF0A0A0F),


    ORCHID(0xFF8B5CF6, 0xFF5B21B6, 0xFFF5F5FF),


    EMBER(0xFFE85D75, 0xFF9B1239, 0xFF0A0A0F),


    SAGE(0xFF10B981, 0xFF064E3B, 0xFF0A0A0F),
}

enum class ThemeScene { AUTO, STUDIO, WINTER, SPRING, SUMMER, AUTUMN, RAIN, AURORA, COSMOS }

enum class WinterTint { ICE, VIOLET }

fun seasonSceneFor(month: Int): ThemeScene = when (month) {
    12, 1, 2 -> ThemeScene.WINTER
    3, 4, 5 -> ThemeScene.SPRING
    6, 7, 8 -> ThemeScene.SUMMER
    else -> ThemeScene.AUTUMN
}

fun ThemeScene.resolved(month: Int): ThemeScene =
    if (this == ThemeScene.AUTO) seasonSceneFor(month) else this
