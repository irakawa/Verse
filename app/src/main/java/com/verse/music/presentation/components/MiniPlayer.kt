package com.verse.music.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import kotlinx.coroutines.flow.Flow
import com.verse.music.domain.model.Song
import com.verse.music.presentation.theme.VerseColors
import com.verse.music.presentation.theme.VerseMotion


@Composable
fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,

    containerColor: Color = VerseColors.SurfaceHigh,

    positionMs: Flow<Long>? = null,
    durationMs: Long = 0L,
) {
    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()

            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    0f to VerseColors.TextPrimary.copy(alpha = 0.10f),
                    0.4f to Color.Transparent,
                ),
                shape = MaterialTheme.shapes.large,
            )
            .clickable(onClick = onOpen),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
            ) {
                ArtworkImage(
                    uri = song.artworkUri,
                    contentDescription = stringResource(R.string.album_art),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.size(40.dp),
                )

                AnimatedContent(
                    targetState = song,
                    transitionSpec = {
                        (slideInVertically(tween(220)) { it / 3 } + fadeIn(tween(220)))
                            .togetherWith(slideOutVertically(tween(160)) { -it / 3 } + fadeOut(tween(160)))
                    },
                    contentKey = { it.id },
                    label = "miniSong",
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                ) { current ->
                    Column {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = current.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onPlayPause) {
                    PlayPauseIcon(isPlaying = isPlaying)
                }
            }
            if (positionMs != null && durationMs > 0) {
                MiniProgress(positionMs = positionMs, durationMs = durationMs)
            }
        }
    }
}


@Composable
private fun MiniProgress(positionMs: Flow<Long>, durationMs: Long) {
    val position by positionMs.collectAsStateWithLifecycle(initialValue = 0L)
    val fraction = (position.toFloat() / durationMs).coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(VerseColors.SurfaceHigh.copy(alpha = 0.4f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(2.dp)
                .background(VerseColors.Brass),
        )
    }
}


@Composable
fun PlayPauseIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = VerseColors.Brass,
    iconSize: Dp = 24.dp,
) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (scaleIn(VerseMotion.springSnappy(), initialScale = 0.6f) + fadeIn())
                .togetherWith(scaleOut(targetScale = 0.6f) + fadeOut())
        },
        label = "playPause",
        modifier = modifier,
    ) { playing ->
        Icon(
            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}
