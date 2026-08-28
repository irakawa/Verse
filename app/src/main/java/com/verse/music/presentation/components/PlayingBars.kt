package com.verse.music.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp






@Composable
fun PlayingBars(
    animating: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "playingBars")


    val h1 = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(430, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar1",
    )
    val h2 = transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(530, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar2",
    )
    val h3 = transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(370, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar3",
    )

    Canvas(modifier.size(16.dp)) {
        val barWidth = size.width / 5f
        val gap = barWidth
        val corner = CornerRadius(barWidth / 2f)
        val heights = if (animating) {
            listOf(h1.value, h2.value, h3.value)
        } else {
            listOf(0.3f, 0.45f, 0.3f)
        }
        heights.forEachIndexed { index, fraction ->
            val h = size.height * fraction
            drawRoundRect(
                color = tint,
                topLeft = Offset(x = index * (barWidth + gap), y = size.height - h),
                size = Size(barWidth, h),
                cornerRadius = corner,
            )
        }
    }
}
