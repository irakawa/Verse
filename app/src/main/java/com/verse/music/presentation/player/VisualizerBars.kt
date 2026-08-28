package com.verse.music.presentation.player

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow







@Composable
fun VisualizerBars(
    bands: StateFlow<FloatArray>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val values by bands.collectAsStateWithLifecycle()

    Canvas(modifier) {
        val n = values.size
        if (n == 0) return@Canvas
        val gap = 3.dp.toPx()
        val barWidth = (size.width - gap * (n - 1)) / n
        if (barWidth <= 0f) return@Canvas
        val minHeight = 2.dp.toPx()
        val radius = CornerRadius(barWidth / 2f)

        values.forEachIndexed { i, raw ->
            val level = raw.coerceIn(0f, 1f)
            val barHeight = minHeight + (size.height - minHeight) * level
            drawRoundRect(
                color = accent.copy(alpha = 0.30f + 0.70f * level),
                topLeft = Offset(i * (barWidth + gap), size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = radius,
            )
        }
    }
}
