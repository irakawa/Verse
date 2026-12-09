package com.verse.music.presentation.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.domain.model.Lyrics
import com.verse.music.presentation.components.EmptyState
import com.verse.music.presentation.theme.LyricLineStyle
import com.verse.music.presentation.theme.VerseColors
import com.verse.music.presentation.theme.VerseMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.abs


@Composable
fun LyricsPanel(
    state: LyricsUiState,
    positionMs: Flow<Long>,
    accent: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,

    offsetMs: Int = 0,
    onAdjustOffset: ((Int) -> Unit)? = null,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,

    onShareLine: ((String) -> Unit)? = null,

    beatTick: StateFlow<Int>? = null,
) {
    Box(modifier) {
        when (state) {
            LyricsUiState.Loading -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = VerseColors.BrassDim, strokeWidth = 2.dp)
            }
            is LyricsUiState.Loaded -> when (val lyrics = state.lyrics) {
                is Lyrics.Synced -> {
                    SyncedLyrics(
                        lyrics, positionMs, offsetMs, accent, onSeek, onShareLine, beatTick,
                        Modifier.fillMaxSize().padding(top = 40.dp),
                    )
                    LyricsControls(
                        accent = accent,
                        offsetMs = offsetMs,
                        onAdjustOffset = onAdjustOffset,
                        isFullscreen = isFullscreen,
                        onToggleFullscreen = onToggleFullscreen,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
                is Lyrics.Plain -> {
                    PlainLyrics(lyrics.text, Modifier.fillMaxSize().padding(top = 40.dp))
                    LyricsControls(
                        accent = accent,
                        offsetMs = null,
                        onAdjustOffset = null,
                        isFullscreen = isFullscreen,
                        onToggleFullscreen = onToggleFullscreen,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
                Lyrics.NotFound -> EmptyState(
                    icon = Icons.Rounded.MusicOff,
                    title = stringResource(R.string.lyrics_not_found_title),
                    body = stringResource(R.string.lyrics_not_found_body),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}





@Composable
private fun LyricsControls(
    accent: Color,
    offsetMs: Int?,
    onAdjustOffset: ((Int) -> Unit)?,
    isFullscreen: Boolean,
    onToggleFullscreen: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(top = 4.dp, end = 4.dp)
            .graphicsLayer { alpha = 0.75f },
    ) {
        if (offsetMs != null && onAdjustOffset != null) {
            IconButton(onClick = { onAdjustOffset(-OFFSET_STEP_MS) }, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.lyrics_offset_label),
                    tint = VerseColors.TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = String.format(Locale.US, "%+.2fs", offsetMs / 1000f),
                style = MaterialTheme.typography.labelSmall,
                color = if (offsetMs == 0) VerseColors.TextSecondary else accent,
            )
            IconButton(onClick = { onAdjustOffset(OFFSET_STEP_MS) }, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.lyrics_offset_label),
                    tint = VerseColors.TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (onToggleFullscreen != null) {
            IconButton(onClick = onToggleFullscreen, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (isFullscreen) {
                        Icons.Rounded.FullscreenExit
                    } else {
                        Icons.Rounded.Fullscreen
                    },
                    contentDescription = stringResource(
                        if (isFullscreen) R.string.lyrics_exit_fullscreen else R.string.lyrics_fullscreen,
                    ),
                    tint = VerseColors.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private const val OFFSET_STEP_MS = 250

@Composable
private fun SyncedLyrics(
    lyrics: Lyrics.Synced,
    positionMs: Flow<Long>,
    offsetMs: Int,
    accent: Color,
    onSeek: (Long) -> Unit,
    onShareLine: ((String) -> Unit)?,
    beatTick: StateFlow<Int>?,
    modifier: Modifier = Modifier,
) {


    val position by positionMs.collectAsStateWithLifecycle(initialValue = 0L)
    val activeIndex by remember(lyrics, offsetMs) {
        derivedStateOf { lyrics.indexAt(position + offsetMs) }
    }

    val listState = rememberLazyListState()
    var programmaticScroll by remember { mutableStateOf(false) }
    var autoScrollPaused by remember { mutableStateOf(false) }
    var pauseGeneration by remember { mutableIntStateOf(0) }
    var lastScrolledIndex by remember { mutableIntStateOf(-1) }


    // when the drag settles (rehber.md §8.3).
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (scrolling && !programmaticScroll) autoScrollPaused = true
            if (!scrolling && autoScrollPaused) pauseGeneration++
        }
    }
    LaunchedEffect(pauseGeneration) {
        if (autoScrollPaused && pauseGeneration > 0) {
            delay(VerseMotion.LyricsAutoScrollResumeMs)
            autoScrollPaused = false
        }
    }

    BoxWithConstraints(modifier) {
        val focusPadTop = maxHeight / 3
        val focusPadBottom = maxHeight / 2


        LaunchedEffect(activeIndex, autoScrollPaused) {
            val index = activeIndex
            if (index < 0 || autoScrollPaused) return@LaunchedEffect
            if (index == lastScrolledIndex) return@LaunchedEffect
            programmaticScroll = true
            try {
                if (lastScrolledIndex >= 0 && abs(index - lastScrolledIndex) <= 3) {
                    listState.animateScrollToItem(index)
                } else {
                    listState.scrollToItem(index)
                }
                lastScrolledIndex = index
            } finally {
                programmaticScroll = false
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = focusPadTop, bottom = focusPadBottom),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(
                items = lyrics.lines,
                contentType = { _, _ -> "line" },
            ) { index, line ->
                LyricLineText(
                    text = line.text,
                    isActive = index == activeIndex,
                    accent = accent,


                    onClick = { onSeek((line.timeMs - offsetMs).coerceAtLeast(0)) },
                    onLongClick = onShareLine?.let { share -> { share(line.text) } },
                    beatTick = beatTick,
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun LyricLineText(
    text: String,
    isActive: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    beatTick: StateFlow<Int>? = null,
) {


    val color by animateColorAsState(
        targetValue = if (isActive) accent else VerseColors.TextSecondary.copy(alpha = 0.55f),
        animationSpec = tween(VerseMotion.StandardDurationMs, easing = VerseMotion.StandardEase),
        label = "lyricColor",
    )
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.04f else 1f,
        animationSpec = VerseMotion.springSnappy(),
        label = "lyricScale",
    )




    val beatBoost = remember { Animatable(1f) }
    if (isActive && beatTick != null) {
        val tick by beatTick.collectAsStateWithLifecycle()
        LaunchedEffect(tick) {
            if (tick > 0) {
                beatBoost.animateTo(1.04f, VerseMotion.springSnappy())
                beatBoost.animateTo(1f, VerseMotion.springSoft())
            }
        }
    }


    val style = if (isActive) {
        LyricLineStyle.copy(
            fontWeight = FontWeight.SemiBold,
            shadow = Shadow(color = accent.copy(alpha = 0.35f), blurRadius = 18f),
        )
    } else {
        LyricLineStyle
    }

    Text(
        text = text.ifBlank { "· · ·" },
        style = style,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 8.dp)
            .graphicsLayer {
                scaleX = scale * beatBoost.value
                scaleY = scale * beatBoost.value
                transformOrigin = TransformOrigin(0f, 0.5f)
            },
    )
}

@Composable
private fun PlainLyrics(text: String, modifier: Modifier = Modifier) {
    Box(modifier.verticalScroll(rememberScrollState()).padding(vertical = 32.dp)) {
        Text(
            text = text,
            style = LyricLineStyle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
