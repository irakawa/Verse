package com.verse.music.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.verse.music.presentation.theme.VerseMotion
import kotlinx.coroutines.delay














@Composable
fun RevealItem(
    modifier: Modifier = Modifier,
    index: Int = 0,

    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content()
        return
    }
    var revealed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!revealed) {
            delay(index.coerceAtMost(MAX_STAGGER_STEPS).toLong() * VerseMotion.StaggerMs)
            revealed = true
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(VerseMotion.RevealFadeMs, easing = VerseMotion.EmphasizedEase),
        label = "revealAlpha",
    )
    val offsetY by animateFloatAsState(
        targetValue = if (revealed) 0f else 1f,
        animationSpec = VerseMotion.springBouncy(),
        label = "revealOffset",
    )

    Box(
        modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY * REVEAL_OFFSET_DP.dp.toPx()
        },
    ) {
        content()
    }
}

private const val MAX_STAGGER_STEPS = 8
private const val REVEAL_OFFSET_DP = 20
