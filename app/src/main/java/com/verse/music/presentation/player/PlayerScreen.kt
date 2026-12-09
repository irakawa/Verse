package com.verse.music.presentation.player

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.verse.music.R
import com.verse.music.core.util.formatDuration
import com.verse.music.domain.model.Song
import com.verse.music.presentation.components.AmbientBackdrop
import com.verse.music.presentation.components.ArtworkImage
import com.verse.music.presentation.components.AtmosphereParticles
import com.verse.music.presentation.components.SeekTrack
import com.verse.music.presentation.components.PlayPauseIcon
import com.verse.music.presentation.components.SongContextSheet
import com.verse.music.presentation.components.rememberArtworkColor
import com.verse.music.presentation.theme.VerseColors
import com.verse.music.presentation.theme.VerseMotion
import com.verse.music.presentation.theme.adaptiveAccent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun PlayerScreen(
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onGotoAlbum: (Long) -> Unit,
    onGotoArtist: (Long) -> Unit,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val song by viewModel.currentSong.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val shuffleEnabled by viewModel.shuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val durationMs by viewModel.durationMs.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyrics.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    val sleepRemainingMs by viewModel.sleepRemainingMs.collectAsStateWithLifecycle()
    val sleepAtEndOfTrack by viewModel.sleepAtEndOfTrack.collectAsStateWithLifecycle()

    val accent = adaptiveAccent(rememberArtworkColor(song?.artworkUri))
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var lyricsFullscreen by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showLyrics && lyricsFullscreen) { lyricsFullscreen = false }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var showSleep by rememberSaveable { mutableStateOf(false) }
    var showSpeed by rememberSaveable { mutableStateOf(false) }
    var showContext by remember { mutableStateOf(false) }
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()





    val context = LocalContext.current


    val shareFailedMsg = stringResource(R.string.share_failed)
    val shareChooserTitle = stringResource(R.string.share_lyric_card)
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> micGranted = granted }
    LaunchedEffect(Unit) {
        if (!micGranted) micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    DisposableEffect(micGranted) {
        if (micGranted) viewModel.startVisualizer()
        onDispose { viewModel.stopVisualizer() }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        AmbientBackdrop(artworkUri = song?.artworkUri)
        AtmosphereParticles(strength = 0.8f)

        val topBar: @Composable () -> Unit = {
            PlayerTopBar(
                album = song?.album.orEmpty(),
                onBack = onBack,


                onMore = { if (song != null) showContext = true },
            )
        }
        val stage: @Composable (Modifier) -> Unit = { stageModifier ->
            AnimatedContent(
                targetState = showLyrics,
                transitionSpec = {
                    (slideInVertically(VerseMotion.springSoft()) { it / 8 } + fadeIn())
                        .togetherWith(slideOutVertically { -it / 8 } + fadeOut())
                },
                label = "stage",
                modifier = stageModifier,
            ) { lyricsVisible ->
                if (lyricsVisible) {
                    LyricsPanel(
                        state = lyricsState,
                        positionMs = viewModel.positionMs,
                        accent = accent,
                        onSeek = viewModel::seekTo,
                        modifier = Modifier.fillMaxSize(),
                        offsetMs = song?.lyricsOffsetMs ?: 0,
                        onAdjustOffset = viewModel::adjustLyricsOffset,
                        isFullscreen = lyricsFullscreen,
                        onToggleFullscreen = { lyricsFullscreen = !lyricsFullscreen },
                        beatTick = if (micGranted) viewModel.beatTick else null,
                        onShareLine = { line ->

                            viewModel.renderLyricCard(line) { file ->
                                if (file == null) {
                                    Toast.makeText(context, shareFailedMsg, Toast.LENGTH_SHORT)
                                        .show()
                                } else {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "com.verse.music.fileprovider",
                                        file,
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(intent, shareChooserTitle),
                                    )
                                }
                            }
                        },
                    )
                } else {
                    ArtworkStage(
                        song = song,
                        isPlaying = isPlaying,
                        accent = accent,
                        visualizerBands = if (micGranted) viewModel.visualizerBands else null,
                        amplitude = if (micGranted) viewModel.amplitude else null,
                        beatTick = if (micGranted) viewModel.beatTick else null,
                        onClick = { showLyrics = true },
                    )
                }
            }
        }
        val controls: @Composable () -> Unit = {
            AnimatedVisibility(
                visible = !(showLyrics && lyricsFullscreen),
                enter = fadeIn(tween(VerseMotion.StandardDurationMs)),
                exit = fadeOut(tween(VerseMotion.FastDurationMs)),
            ) {
                Column {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song?.title.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = song?.artist ?: stringResource(R.string.unknown_artist),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val heartScale = remember { Animatable(1f) }
                LaunchedEffect(isFavorite) {
                    if (isFavorite) {
                        heartScale.snapTo(0.6f)
                        heartScale.animateTo(1f, VerseMotion.springSnappy())
                    }
                }
                IconButton(onClick = viewModel::toggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(
                            if (isFavorite) R.string.action_unfavorite else R.string.action_favorite,
                        ),
                        tint = if (isFavorite) VerseColors.Rose else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer {
                            scaleX = heartScale.value
                            scaleY = heartScale.value
                        },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            PlayerSeekBar(
                positionMs = viewModel.positionMs,
                durationMs = durationMs,
                accent = accent,
                beatTick = if (micGranted) viewModel.beatTick else null,
                onSeek = viewModel::seekTo,
            )

            Spacer(Modifier.height(8.dp))
            PlayerControls(
                isPlaying = isPlaying,
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
                accent = accent,
                onPlayPause = viewModel::playPause,
                onNext = viewModel::next,
                onPrevious = viewModel::previous,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeat,
            )


            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                IconButton(onClick = { showLyrics = !showLyrics }) {
                    Icon(
                        Icons.Rounded.Lyrics,
                        contentDescription = stringResource(
                            if (showLyrics) R.string.hide_lyrics else R.string.show_lyrics,
                        ),
                        tint = if (showLyrics) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showQueue = true }) {
                    Icon(
                        Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(R.string.queue_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showSleep = true }) {
                    Icon(
                        Icons.Rounded.Bedtime,
                        contentDescription = stringResource(R.string.sleep_timer),
                        tint = if (sleepRemainingMs != null || sleepAtEndOfTrack) {
                            accent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = onOpenEqualizer) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = stringResource(R.string.eq_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showSpeed = true }) {
                    Icon(
                        Icons.Rounded.Speed,
                        contentDescription = stringResource(R.string.speed_title),
                        tint = if (playbackSpeed != 1f) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
                }
            }
        }

        if (wide) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp),
            ) {
                topBar()
                Row(Modifier.weight(1f)) {
                    stage(Modifier.weight(1f).fillMaxHeight())
                    Spacer(Modifier.width(24.dp))
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        controls()
                    }
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp),
            ) {
                topBar()
                stage(Modifier.weight(1f).fillMaxWidth())
                controls()
            }
        }
    }

    if (showQueue) {
        QueueSheet(viewModel = viewModel, onDismiss = { showQueue = false })
    }
    if (showSpeed) {

        AlertDialog(
            onDismissRequest = { showSpeed = false },
            title = { Text(stringResource(R.string.speed_title)) },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                        val selected = playbackSpeed == speed
                        Surface(
                            onClick = { viewModel.setPlaybackSpeed(speed) },
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) accent else VerseColors.SurfaceHigh,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = if (speed == speed.toInt().toFloat()) {
                                    "${speed.toInt()}x"
                                } else {
                                    "${speed}x"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) VerseColors.OnBrass else VerseColors.TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeed = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
    if (showSleep) {
        SleepTimerDialog(
            remainingMs = sleepRemainingMs,
            atEndOfTrack = sleepAtEndOfTrack,
            onPick = { minutes -> viewModel.startSleepTimer(minutes); showSleep = false },
            onEndOfTrack = { viewModel.startSleepAtEndOfTrack(); showSleep = false },
            onCancelTimer = { viewModel.cancelSleepTimer(); showSleep = false },
            onDismiss = { showSleep = false },
        )
    }
    if (showContext) {
        song?.let { current ->
            SongContextSheet(
                song = current,
                onDismiss = { showContext = false },
                onGotoAlbum = { showContext = false; onGotoAlbum(it) },
                onGotoArtist = { showContext = false; onGotoArtist(it) },
            )
        }
    }
}

@Composable
private fun PlayerTopBar(
    album: String,
    onBack: () -> Unit,
    onMore: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.now_playing).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = album,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        IconButton(onClick = onMore) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ArtworkStage(
    song: Song?,
    isPlaying: Boolean,
    accent: Color,
    visualizerBands: StateFlow<FloatArray>?,
    amplitude: StateFlow<Float>?,
    beatTick: StateFlow<Int>?,
    onClick: () -> Unit,
) {



    val beatScale = remember { Animatable(1f) }
    if (beatTick != null) {
        val tick by beatTick.collectAsStateWithLifecycle()
        LaunchedEffect(tick) {
            if (tick > 0 && isPlaying) {
                beatScale.animateTo(
                    1.025f,
                    spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessHigh),
                )
                beatScale.animateTo(1f, VerseMotion.springSnappy())
            }
        }
    }





    val glowAlpha = remember { Animatable(0f) }
    LaunchedEffect(amplitude, isPlaying) {
        when {
            !isPlaying -> glowAlpha.animateTo(0f, tween(240))
            amplitude == null -> glowAlpha.animateTo(0.35f, tween(240))
            else -> amplitude.collect { amp ->
                glowAlpha.animateTo(0.35f + amp * 0.65f, tween(120))
            }
        }
    }



    // Read only inside graphicsLayer below; reading it in composition would recompose the
    // stage on every frame.
    val breathScale: State<Float>? = if (isPlaying) {
        val breath = rememberInfiniteTransition(label = "breath")
        breath.animateFloat(
            initialValue = 1f,
            targetValue = 1.015f,
            animationSpec = infiniteRepeatable(tween(6_000), RepeatMode.Reverse),
            label = "breathScale",
        )
    } else {
        null
    }


    val pauseScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.86f,
        animationSpec = VerseMotion.springSoft(),
        label = "pauseScale",
    )

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth * 0.88f, maxHeight - 56.dp).coerceAtLeast(0.dp)
        Box(
            Modifier
                .padding(bottom = 48.dp)
                .size(side * 1.09f)
                .graphicsLayer { alpha = glowAlpha.value }
                .background(
                    Brush.radialGradient(
                        0.55f to accent.copy(alpha = 0.30f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        ArtworkImage(
            uri = song?.artworkUri.orEmpty(),
            contentDescription = stringResource(R.string.album_art),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .padding(bottom = 48.dp)
                .size(side)
                .graphicsLayer {
                    val scale = (breathScale?.value ?: 1f) * pauseScale * beatScale.value
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(onClick = onClick),
        )



        if (visualizerBands != null) {
            VisualizerBars(
                bands = visualizerBands,
                accent = accent,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(side)
                    .height(44.dp)
                    .padding(bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun PlayerSeekBar(
    positionMs: Flow<Long>,
    durationMs: Long,
    accent: Color,
    beatTick: StateFlow<Int>?,
    onSeek: (Long) -> Unit,
) {
    val flash = remember { Animatable(1f) }
    if (beatTick != null) {
        val tick by beatTick.collectAsStateWithLifecycle()
        LaunchedEffect(tick) {
            if (tick > 0) {
                flash.snapTo(1f)
                flash.animateTo(0.72f, tween(180, easing = VerseMotion.StandardEase))
            }
        }
    }
    val position by positionMs.collectAsStateWithLifecycle(initialValue = 0L)
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val seekable = durationMs > 0
    LaunchedEffect(seekable) { if (!seekable) dragFraction = null }
    val fraction = dragFraction
        ?: if (durationMs > 0) (position.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Column {
        SeekTrack(
            fraction = fraction,
            dragging = dragFraction != null,
            accent = accent,
            enabled = seekable,
            label = stringResource(R.string.seek_position),
            onDrag = { dragFraction = it },
            onRelease = { released ->
                onSeek((released * durationMs).toLong())
                dragFraction = null
            },
            activeAlpha = { flash.value },
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            Text(
                text = formatDuration(dragFraction?.let { (it * durationMs).toLong() } ?: position),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatDuration(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlayerControls(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    accent: Color,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
) {
    val inactive = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        IconButton(onClick = onToggleShuffle) {
            Icon(
                Icons.Rounded.Shuffle,
                contentDescription = stringResource(R.string.shuffle),
                tint = if (shuffleEnabled) accent else inactive,
            )
        }
        IconButton(onClick = onPrevious) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.previous),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(36.dp),
            )
        }
        Surface(
            onClick = onPlayPause,


            shape = CircleShape,
            color = accent,
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PlayPauseIcon(
                    isPlaying = isPlaying,
                    tint = VerseColors.OnBrass,
                    iconSize = 36.dp,
                )
            }
        }
        IconButton(onClick = onNext) {
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.next),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(36.dp),
            )
        }
        IconButton(onClick = onCycleRepeat) {
            Icon(
                imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                },
                contentDescription = stringResource(R.string.repeat),
                tint = if (repeatMode != Player.REPEAT_MODE_OFF) accent else inactive,
            )
        }
    }
}
