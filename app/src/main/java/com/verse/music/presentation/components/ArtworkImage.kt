package com.verse.music.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.verse.music.presentation.theme.VerseColors







@Composable
fun ArtworkImage(
    uri: String,
    contentDescription: String?,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    var failed by remember(uri) { mutableStateOf(false) }

    Box(
        modifier = modifier.clip(shape).background(VerseColors.SurfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (failed) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxSize(0.45f),
            )
        }
        AsyncImage(
            model = uri,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            onState = { state -> failed = state is AsyncImagePainter.State.Error },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
