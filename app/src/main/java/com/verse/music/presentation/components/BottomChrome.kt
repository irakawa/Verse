package com.verse.music.presentation.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp






val LocalBottomChromeInset = compositionLocalOf { 0.dp }


@Composable
fun BottomChromeSpacer(extra: Dp = 8.dp) {
    Spacer(Modifier.height(LocalBottomChromeInset.current + extra))
}
