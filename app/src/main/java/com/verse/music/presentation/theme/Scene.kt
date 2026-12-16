package com.verse.music.presentation.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.verse.music.R
import com.verse.music.domain.model.ThemeScene

fun ThemeScene.labelRes(): Int = when (this) {
    ThemeScene.AUTO -> R.string.scene_auto
    ThemeScene.STUDIO -> R.string.scene_studio
    ThemeScene.WINTER -> R.string.scene_winter
    ThemeScene.SPRING -> R.string.scene_spring
    ThemeScene.SUMMER -> R.string.scene_summer
    ThemeScene.AUTUMN -> R.string.scene_autumn
    ThemeScene.RAIN -> R.string.scene_rain
    ThemeScene.AURORA -> R.string.scene_aurora
    ThemeScene.COSMOS -> R.string.scene_cosmos
}

fun ThemeScene.icon(): ImageVector = when (this) {
    ThemeScene.AUTO -> Icons.Rounded.AutoAwesome
    ThemeScene.STUDIO -> Icons.Rounded.GraphicEq
    ThemeScene.WINTER -> Icons.Rounded.AcUnit
    ThemeScene.SPRING -> Icons.Rounded.LocalFlorist
    ThemeScene.SUMMER -> Icons.Rounded.WbSunny
    ThemeScene.AUTUMN -> Icons.Rounded.Eco
    ThemeScene.RAIN -> Icons.Rounded.WaterDrop
    ThemeScene.AURORA -> Icons.Rounded.Flare
    ThemeScene.COSMOS -> Icons.Rounded.NightsStay
}
