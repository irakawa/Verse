package com.verse.music.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.glance.appwidget.updateAll
import com.verse.music.data.local.PersistedPlayback
import com.verse.music.data.local.SettingsStore
import com.verse.music.data.local.WidgetPlayback
import com.verse.music.widget.VerseWidget
import com.verse.music.domain.model.Song
import com.verse.music.domain.repository.MusicRepository
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow


@Immutable
data class QueueItem(
    val index: Int,
    val mediaId: Long,
    val title: String,
    val artist: String,
    val artworkUri: String?,
)






@Singleton
class PlayerConnection @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
    private val repository: Lazy<MusicRepository>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controller: MediaController? = null


    private val pendingCommands = mutableListOf<() -> Unit>()
    private val connected = CompletableDeferred<Unit>()
    private val widgetSnapshots = MutableStateFlow<WidgetPlayback?>(null)




    private var baseVolume = 1f
    private var fadeJob: Job? = null
    private var endFadeJob: Job? = null
    private var lastAlbumId: Long? = null

    private val _currentMediaId = MutableStateFlow<String?>(null)
    val currentMediaId: StateFlow<String?> = _currentMediaId.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
    val queue: StateFlow<List<QueueItem>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()



    private val _sleepRemainingMs = MutableStateFlow<Long?>(null)
    val sleepRemainingMs: StateFlow<Long?> = _sleepRemainingMs.asStateFlow()

    private val _sleepAtEndOfTrack = MutableStateFlow(false)
    val sleepAtEndOfTrack: StateFlow<Boolean> = _sleepAtEndOfTrack.asStateFlow()

    private var sleepJob: Job? = null

    init {
        scope.launch(Dispatchers.IO) {
            widgetSnapshots.filterNotNull().collectLatest { snapshot ->
                runCatching {
                    settings.saveWidgetState(snapshot)
                    VerseWidget().updateAll(context)
                }
            }
        }
        scope.launch {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val mediaController = MediaController.Builder(context, token).buildAsync().await()
            controller = mediaController
            mediaController.addListener(object : Player.Listener {
                override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                    _currentMediaId.value = item?.mediaId
                    _currentIndex.value = mediaController.currentMediaItemIndex
                    _durationMs.value = mediaController.duration.coerceAtLeast(0)
                    val trackEnded = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                        reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                    if (_sleepAtEndOfTrack.value && trackEnded) {
                        _sleepAtEndOfTrack.value = false
                        mediaController.pause()
                    }
                    onTrackChanged(mediaController, item, reason)
                    persistState()
                    pushWidgetState()
                    maybeExtendQueue(mediaController)
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _isPlaying.value = isPlaying
                    scheduleEndFade()
                    if (!isPlaying) persistState()
                    pushWidgetState()
                }

                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY) {
                        _durationMs.value = mediaController.duration.coerceAtLeast(0)
                        scheduleEndFade()
                    }


                    if (state == Player.STATE_ENDED && _sleepAtEndOfTrack.value) {
                        _sleepAtEndOfTrack.value = false
                    }
                }

                override fun onShuffleModeEnabledChanged(enabled: Boolean) {
                    _shuffleEnabled.value = enabled
                    persistState()
                }

                override fun onRepeatModeChanged(mode: Int) {
                    _repeatMode.value = mode
                    persistState()
                }

                override fun onPlaybackParametersChanged(
                    playbackParameters: androidx.media3.common.PlaybackParameters,
                ) {
                    _playbackSpeed.value = playbackParameters.speed


                    scheduleEndFade()
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int,
                ) {
                    if (reason == Player.DISCONTINUITY_REASON_SEEK) scheduleEndFade()
                }

                override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                    rebuildQueue(mediaController)
                    persistState()
                }
            })

            _currentMediaId.value = mediaController.currentMediaItem?.mediaId
            _currentIndex.value = mediaController.currentMediaItemIndex
            _isPlaying.value = mediaController.isPlaying
            _shuffleEnabled.value = mediaController.shuffleModeEnabled
            _repeatMode.value = mediaController.repeatMode
            _durationMs.value = mediaController.duration.coerceAtLeast(0)
            rebuildQueue(mediaController)
            baseVolume = baseVolumeFor(mediaController.currentMediaItem)
            lastAlbumId = mediaController.currentMediaItem?.albumIdExtra()


            val savedSpeed = settings.playbackSpeed.firstOrNull() ?: 1f
            if (savedSpeed != 1f) mediaController.setPlaybackSpeed(savedSpeed)
            _playbackSpeed.value = savedSpeed


            if (mediaController.mediaItemCount == 0) restorePersistedQueue(mediaController)


            launch {
                while (true) {
                    delay(PERSIST_INTERVAL_MS)
                    if (_isPlaying.value) persistState()
                }
            }

            val queued = pendingCommands.toList()
            pendingCommands.clear()
            queued.forEach { it.invoke() }
            connected.complete(Unit)
        }
    }



    private suspend fun restorePersistedQueue(c: MediaController) {
        val saved = settings.playbackState.firstOrNull() ?: return
        val songs = runCatching { repository.get().songsByIds(saved.queueIds) }
            .getOrNull().orEmpty()
        if (songs.isEmpty()) return


        if (c.mediaItemCount != 0) return
        val resume = c.playWhenReady


        val byId = songs.indexOfFirst { it.id == saved.currentId }
        val index = if (byId >= 0) byId else saved.index.coerceIn(0, songs.size - 1)
        val position = if (byId >= 0) saved.positionMs else 0L
        c.setMediaItems(songs.map { it.toMediaItem() }, index, position)
        c.shuffleModeEnabled = saved.shuffle
        c.repeatMode = saved.repeatMode
        c.playWhenReady = resume
        c.prepare()
    }



    private var extendingQueue = false







    private fun maybeExtendQueue(c: MediaController) {
        if (extendingQueue) return
        if (c.repeatMode != Player.REPEAT_MODE_OFF) return
        if (c.mediaItemCount == 0) return


        if (c.hasNextMediaItem()) return

        // buyutulmez.
        if (!c.playWhenReady) return

        extendingQueue = true
        scope.launch {
            try {
                val queuedIds = _queue.value.map { it.mediaId }.toHashSet()
                val library = runCatching { repository.get().songs().firstOrNull() }
                    .getOrNull().orEmpty()
                if (library.isEmpty()) return@launch
                val current = library.firstOrNull {
                    it.id.toString() == c.currentMediaItem?.mediaId
                }

                val pool = buildList {
                    if (current != null) {
                        addAll(library.filter { it.artistId == current.artistId }.shuffled())
                        addAll(library.filter { it.albumId == current.albumId }.shuffled())
                    }
                    addAll(library.shuffled())
                }
                val candidates = pool.asSequence()
                    .filter { it.id !in queuedIds }
                    .distinctBy { it.id }
                    .take(AUTOPLAY_BATCH)
                    .toList()

                if (candidates.isNotEmpty()) {
                    c.addMediaItems(candidates.map { it.toMediaItem() })
                }
            } finally {
                extendingQueue = false
            }
        }
    }



    private fun pushWidgetState() {
        val c = controller ?: return
        val meta = c.currentMediaItem?.mediaMetadata
        val snapshot = WidgetPlayback(
            title = meta?.title?.toString().orEmpty(),
            artist = meta?.artist?.toString().orEmpty(),
            artUri = meta?.extras?.getString(EXTRA_VERSE_ART),
            isPlaying = c.isPlaying,
        )
        widgetSnapshots.value = snapshot
    }

    private fun persistState() {
        val c = controller ?: return



        val ids = _queue.value.mapNotNull { it.mediaId.takeIf { id -> id >= 0 } }
        if (ids.isEmpty()) return

        val currentId = c.currentMediaItem?.mediaId?.toLongOrNull()?.takeIf { it >= 0 } ?: -1L
        val snapshot = PersistedPlayback(
            queueIds = ids,
            index = ids.indexOf(currentId).coerceAtLeast(0),
            positionMs = if (currentId >= 0) c.currentPosition.coerceAtLeast(0) else 0L,
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            currentId = currentId,
        )
        scope.launch(Dispatchers.IO) { settings.savePlaybackState(snapshot) }
    }








    private fun baseVolumeFor(item: MediaItem?): Float {
        val db = item?.mediaMetadata?.extras?.getDouble(EXTRA_RG_DB, Double.NaN)
        if (db == null || db.isNaN()) return 1f
        return 10.0.pow(db.coerceIn(-20.0, 20.0) / 20.0).toFloat().coerceIn(0.2f, 1f)
    }

    private fun MediaItem.albumIdExtra(): Long? =
        mediaMetadata.extras?.getLong(EXTRA_ALBUM_ID, -1L)?.takeIf { it >= 0 }


    private var fadeOwnedByEndFade = false


    private fun fadeTo(
        target: Float,
        durationMs: Long,
        isEndFade: Boolean = false,
        then: (() -> Unit)? = null,
    ) {
        val c = controller ?: return
        fadeJob?.cancel()
        fadeOwnedByEndFade = isEndFade
        fadeJob = scope.launch {
            val from = c.volume
            val steps = (durationMs / FADE_STEP_MS).toInt().coerceAtLeast(1)
            repeat(steps) { step ->
                c.volume = from + (target - from) * (step + 1) / steps
                delay(FADE_STEP_MS)
            }
            c.volume = target
            then?.invoke()
        }
    }

    private fun onTrackChanged(c: MediaController, item: MediaItem?, reason: Int) {
        endFadeJob?.cancel()
        baseVolume = baseVolumeFor(item)
        val album = item?.albumIdExtra()
        val gaplessContinuation =
            reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                album != null && album == lastAlbumId
        lastAlbumId = album
        fadeJob?.cancel()
        if (pendingPause) {


            pendingPause = false
            c.pause()
            c.volume = baseVolume
            return
        }
        if (gaplessContinuation) {

            c.volume = baseVolume
        } else {
            c.volume = 0f
            fadeTo(baseVolume, FADE_IN_MS)
        }
        scheduleEndFade()
    }






    private fun scheduleEndFade() {
        endFadeJob?.cancel()
        val c = controller ?: return
        if (!c.isPlaying) return



        if ((fadeJob?.isActive != true || fadeOwnedByEndFade) && c.volume < baseVolume * 0.95f) {
            fadeTo(baseVolume, 200)
        }
        val duration = c.duration
        if (duration <= 0) return
        if (c.repeatMode == Player.REPEAT_MODE_ONE) return
        if (!c.hasNextMediaItem()) return
        val nextIndex = c.nextMediaItemIndex
        if (nextIndex != androidx.media3.common.C.INDEX_UNSET) {
            val next = c.getMediaItemAt(nextIndex)
            val cur = c.currentMediaItem
            if (next.albumIdExtra() != null && next.albumIdExtra() == cur?.albumIdExtra()) return
        }
        val remaining = duration - c.currentPosition - END_FADE_MS
        if (remaining < 500) return


        val speed = c.playbackParameters.speed.takeIf { it > 0f } ?: 1f
        endFadeJob = scope.launch {
            delay((remaining / speed).toLong())
            if (controller?.isPlaying == true) {
                fadeTo(baseVolume * 0.12f, END_FADE_MS, isEndFade = true)
            }
        }
    }


    private fun rebuildQueue(c: MediaController) {
        _queue.value = List(c.mediaItemCount) { i ->
            val item = c.getMediaItemAt(i)
            QueueItem(
                index = i,
                mediaId = item.mediaId.toLongOrNull() ?: -1L,
                title = item.mediaMetadata.title?.toString().orEmpty(),
                artist = item.mediaMetadata.artist?.toString().orEmpty(),
                artworkUri = item.mediaMetadata.extras?.getString(EXTRA_VERSE_ART)
                    ?: item.mediaMetadata.artworkUri?.toString(),
            )
        }
        _currentIndex.value = c.currentMediaItemIndex
    }





    val positionMs: Flow<Long> = flow {
        while (true) {
            emit(controller?.currentPosition?.coerceAtLeast(0) ?: 0L)
            delay(POSITION_TICK_MS)
        }
    }

    fun playQueue(songs: List<Song>, startIndex: Int) {
        val c = controller
        if (c == null) {
            pendingCommands += { playQueue(songs, startIndex) }
            return
        }



        c.shuffleModeEnabled = false
        c.setMediaItems(songs.map { it.toMediaItem() }, startIndex,  0)
        c.prepare()
        c.play()
    }

    fun shuffleAll(songs: List<Song>) {
        if (songs.isEmpty()) return
        val c = controller
        if (c == null) {
            pendingCommands += { shuffleAll(songs) }
            return
        }
        c.shuffleModeEnabled = true
        c.setMediaItems(songs.map { it.toMediaItem() }, songs.indices.random(), 0)
        c.prepare()
        c.play()
    }



    fun playNext(songs: List<Song>) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        if (c.mediaItemCount == 0) {
            playQueue(songs, 0)
            return
        }
        c.addMediaItems(c.currentMediaItemIndex + 1, songs.map { it.toMediaItem() })
    }

    fun addToQueue(songs: List<Song>) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        if (c.mediaItemCount == 0) {
            playQueue(songs, 0)
            return
        }
        c.addMediaItems(songs.map { it.toMediaItem() })
    }

    fun moveQueueItem(from: Int, to: Int) {
        val c = controller ?: return
        if (from == to || from !in 0 until c.mediaItemCount || to !in 0 until c.mediaItemCount) return
        c.moveMediaItem(from, to)
    }

    fun removeQueueItem(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) c.removeMediaItem(index)
    }

    fun playAt(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, 0)
            c.play()
        }
    }

    // ---- Transport ----


    private var pendingPause = false

    fun playPause() {
        val c = controller ?: return
        if (pendingPause) {


            pendingPause = false
            fadeTo(baseVolume, RESUME_FADE_MS)
            return
        }
        if (c.isPlaying) {


            pendingPause = true
            fadeTo(0f, PAUSE_FADE_MS) {
                pendingPause = false
                c.pause()
                c.volume = baseVolume
            }
        } else {
            c.volume = 0f
            c.play()
            fadeTo(baseVolume, RESUME_FADE_MS)
        }
    }

    fun next() {
        val c = controller ?: return


        if (!c.hasNextMediaItem()) return

        fadeTo(0f, SKIP_FADE_MS) { c.seekToNextMediaItem() }
    }

    fun previous() {
        val c = controller ?: return



        if (c.currentPosition > 3_000 || !c.hasPreviousMediaItem()) {
            c.seekTo(0)
        } else {
            fadeTo(0f, SKIP_FADE_MS) { c.seekToPreviousMediaItem() }
        }
    }

    suspend fun widgetAction(action: String) {
        withTimeoutOrNull(WIDGET_CONNECT_TIMEOUT_MS) { connected.await() } ?: return
        when (action) {
            WIDGET_TOGGLE -> playPause()
            WIDGET_NEXT -> next()
            WIDGET_PREVIOUS -> previous()
        }
    }

    fun seekTo(positionMs: Long) = controller?.seekTo(positionMs) ?: Unit

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }


    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2f)
        controller?.setPlaybackSpeed(clamped)
        scope.launch(Dispatchers.IO) { settings.setPlaybackSpeed(clamped) }
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }



    fun startSleepTimer(minutes: Int) {
        cancelSleepTimer()
        val total = minutes * 60_000L
        sleepJob = scope.launch {
            var remaining = total
            _sleepRemainingMs.value = remaining
            while (remaining > 0) {
                delay(1_000)
                remaining -= 1_000
                _sleepRemainingMs.value = remaining
            }
            fadeOutAndPause()
            _sleepRemainingMs.value = null
        }
    }

    fun startSleepAtEndOfTrack() {
        cancelSleepTimer()
        _sleepAtEndOfTrack.value = true
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        _sleepRemainingMs.value = null
        _sleepAtEndOfTrack.value = false
    }




    private fun fadeOutAndPause() {
        val c = controller ?: return
        endFadeJob?.cancel()
        fadeTo(0f, SLEEP_FADE_MS) {
            c.pause()
            c.volume = baseVolume
        }
    }

    companion object {

        const val POSITION_TICK_MS = 100L
        const val WIDGET_TOGGLE = "toggle"
        const val WIDGET_NEXT = "next"
        const val WIDGET_PREVIOUS = "previous"
        private const val WIDGET_CONNECT_TIMEOUT_MS = 8_000L


        private const val FADE_STEP_MS = 16L
        private const val PAUSE_FADE_MS = 220L
        private const val RESUME_FADE_MS = 320L
        private const val SKIP_FADE_MS = 120L
        private const val FADE_IN_MS = 420L
        private const val END_FADE_MS = 1_200L
        private const val SLEEP_FADE_MS = 2_000L
        private const val PERSIST_INTERVAL_MS = 15_000L
        private const val AUTOPLAY_BATCH = 20
    }
}

private fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id.toString())
    .setUri(mediaUri.toUri())
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)


            .setArtworkUri(albumArtUri.toUri())
            .setExtras(
                Bundle().apply {
                    putString(EXTRA_VERSE_ART, artworkUri)
                    putDouble(EXTRA_RG_DB, replayGainDb ?: Double.NaN)
                    putLong(EXTRA_ALBUM_ID, albumId)
                },
            )
            .build(),
    )
    .build()

internal const val EXTRA_VERSE_ART = "verse_art_uri"
internal const val EXTRA_RG_DB = "verse_rg_db"
internal const val EXTRA_ALBUM_ID = "verse_album_id"
