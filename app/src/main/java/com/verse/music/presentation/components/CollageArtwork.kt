package com.verse.music.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import com.verse.music.presentation.theme.VerseColors





@Composable
fun CollageArtwork(
    albumIds: List<Long>,
    contentDescription: String?,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.clip(shape).background(VerseColors.SurfaceHigh)) {
        when {
            albumIds.isEmpty() -> Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxSize(0.45f),
                )
            }
            albumIds.size < 4 -> ArtworkImage(
                uri = artworkUriOf(albumIds.first()),
                contentDescription = contentDescription,
                shape = RectangleShape,
                modifier = Modifier.fillMaxSize(),
            )
            else -> Column(Modifier.fillMaxSize()) {
                Row(Modifier.weight(1f)) {
                    Cell(albumIds[0], Modifier.weight(1f))
                    Cell(albumIds[1], Modifier.weight(1f))
                }
                Row(Modifier.weight(1f)) {
                    Cell(albumIds[2], Modifier.weight(1f))
                    Cell(albumIds[3], Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Cell(albumId: Long, modifier: Modifier) {
    ArtworkImage(
        uri = artworkUriOf(albumId),
        contentDescription = null,
        shape = RectangleShape,
        modifier = modifier.fillMaxSize(),
    )
}

private fun artworkUriOf(albumId: Long) = "content://media/external/audio/albumart/$albumId"
