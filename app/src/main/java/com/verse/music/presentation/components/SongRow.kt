package com.verse.music.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.verse.music.R
import com.verse.music.core.util.formatDuration
import com.verse.music.domain.model.LyricsState
import com.verse.music.domain.model.AudioCategory
import com.verse.music.domain.model.ClassificationConfidence
import com.verse.music.domain.model.Song
import com.verse.music.presentation.theme.VerseColors
import com.verse.music.presentation.theme.VerseMotion





@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRow(
    song: Song,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,

    isPlaying: Boolean = false,

    selected: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val rowColor by animateColorAsState(
        targetValue = if (selected) VerseColors.SurfaceHigh else Color.Transparent,
        animationSpec = tween(VerseMotion.FastDurationMs),
        label = "rowSelect",
    )
    val accent = VerseColors.Brass
    val washAlpha = if (VerseColors.isDark) 0.16f else 0.09f
    val currentWash = remember(accent, washAlpha) {
        Brush.horizontalGradient(0f to accent.copy(alpha = washAlpha), 0.75f to Color.Transparent)
    }
    Surface(
        color = rowColor,
        modifier = modifier
            .height(64.dp)
            .then(if (isCurrent) Modifier.background(currentWash) else Modifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                ArtworkImage(
                    uri = song.artworkUri,
                    contentDescription = null,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.size(48.dp),
                )
                if (selected) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                VerseColors.Brass.copy(alpha = 0.85f),
                                MaterialTheme.shapes.small,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = VerseColors.OnBrass,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) VerseColors.Brass else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (song.lyricsState == LyricsState.SYNCED || song.lyricsState == LyricsState.PLAIN) {
                        LyricsBadge()
                    }
                    if (song.audioCategory != AudioCategory.MUSIC) {
                        ClassificationBadge(song.audioCategory, song.classificationConfidence)
                    }
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = VerseColors.Rose,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(12.dp),
                        )
                    }
                    Text(
                        text = "${song.artist} · ${formatDuration(song.durationMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isCurrent) {
                PlayingBars(
                    animating = isPlaying,
                    tint = VerseColors.Brass,
                    modifier = Modifier.padding(end = if (trailing == null) 0.dp else 4.dp),
                )
            }
            trailing?.invoke()
        }
    }
}

@Composable
private fun ClassificationBadge(
    category: AudioCategory,
    confidence: ClassificationConfidence,
) {
    val label = when (category) {
        AudioCategory.SFX -> if (confidence == ClassificationConfidence.FINGERPRINT_CONFIRMED) {
            R.string.classification_sfx_confirmed
        } else {
            R.string.classification_sfx_probable
        }
        AudioCategory.SHOW_EDIT -> if (confidence == ClassificationConfidence.FINGERPRINT_CONFIRMED) {
            R.string.classification_edit_confirmed
        } else {
            R.string.classification_edit_probable
        }
        AudioCategory.MUSIC -> return
    }
    Surface(
        color = VerseColors.SurfaceHigh,
        shape = MaterialTheme.shapes.extraSmall,
        modifier = Modifier.padding(end = 6.dp),
    ) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelSmall,
            color = if (confidence == ClassificationConfidence.FINGERPRINT_CONFIRMED) {
                VerseColors.Brass
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun LyricsBadge() {
    Surface(
        color = VerseColors.SurfaceHigh,
        shape = MaterialTheme.shapes.extraSmall,
        modifier = Modifier.padding(end = 6.dp),
    ) {
        Text(
            text = stringResource(R.string.lyrics_badge),
            style = MaterialTheme.typography.labelSmall,
            color = VerseColors.Steel,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}
