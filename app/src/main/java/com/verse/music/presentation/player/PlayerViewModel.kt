package com.verse.music.presentation.player

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.verse.music.domain.model.Lyrics
import com.verse.music.domain.model.Song
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.domain.repository.PlaylistRepository
import com.verse.music.domain.repository.StatsRepository
import com.verse.music.domain.usecase.GetLyricsUseCase
import com.verse.music.playback.PlayerConnection
import com.verse.music.playback.QueueItem
import com.verse.music.playback.VisualizerController
import com.verse.music.presentation.share.LyricsCardRenderer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
sealed interface LyricsUiState {
    data object Loading : LyricsUiState
    data class Loaded(val lyrics: Lyrics) : LyricsUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playerConnection: PlayerConnection,
    private val getLyrics: GetLyricsUseCase,
    private val stats: StatsRepository,
    private val visualizer: VisualizerController,
    private val repository: MusicRepository,
    private val playlists: PlaylistRepository,
    private val lyricsCardRenderer: LyricsCardRenderer,
) : ViewModel() {

    val currentSong: StateFlow<Song?> =
        combine(repository.songs(), playerConnection.currentMediaId) { all, mediaId ->
            mediaId?.let { id -> all.firstOrNull { it.id.toString() == id } }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isPlaying: StateFlow<Boolean> = playerConnection.isPlaying
    val shuffleEnabled: StateFlow<Boolean> = playerConnection.shuffleEnabled
    val repeatMode: StateFlow<Int> = playerConnection.repeatMode
    val durationMs: StateFlow<Long> = playerConnection.durationMs

    val queue: StateFlow<List<QueueItem>> = playerConnection.queue
    val queueIndex: StateFlow<Int> = playerConnection.currentIndex

    val sleepRemainingMs: StateFlow<Long?> = playerConnection.sleepRemainingMs
    val sleepAtEndOfTrack: StateFlow<Boolean> = playerConnection.sleepAtEndOfTrack

    val isFavorite: StateFlow<Boolean> = currentSong
        .flatMapLatest { song -> song?.let { stats.isFavorite(it.id) } ?: flowOf(false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)


    val positionMs: Flow<Long> = playerConnection.positionMs

    private val _lyrics = MutableStateFlow<LyricsUiState>(LyricsUiState.Loading)
    val lyrics: StateFlow<LyricsUiState> = _lyrics.asStateFlow()

    init {
        viewModelScope.launch {


            currentSong.distinctUntilChanged { old, new ->
                old?.id == new?.id && old?.lyricsState == new?.lyricsState
            }
                .collect { song ->
                    if (song == null) {
                        _lyrics.value = LyricsUiState.Loading
                    } else {
                        _lyrics.value = LyricsUiState.Loading
                        _lyrics.value = LyricsUiState.Loaded(getLyrics(song))
                    }
                }
        }
    }

    fun playPause() = playerConnection.playPause()
    fun next() = playerConnection.next()
    fun previous() = playerConnection.previous()
    fun seekTo(positionMs: Long) = playerConnection.seekTo(positionMs)
    fun toggleShuffle() = playerConnection.toggleShuffle()
    fun cycleRepeat() = playerConnection.cycleRepeat()

    fun toggleFavorite() {
        val song = currentSong.value ?: return
        viewModelScope.launch { stats.toggleFavorite(song.id) }
    }


    fun adjustLyricsOffset(deltaMs: Int) {
        val song = currentSong.value ?: return
        viewModelScope.launch {
            repository.setLyricsOffset(song.id, song.lyricsOffsetMs + deltaMs)
        }
    }

    // ---- Queue sheet ----
    fun playAt(index: Int) = playerConnection.playAt(index)


    fun saveQueueAsPlaylist(name: String) {
        val ids = playerConnection.queue.value.map { it.mediaId }.filter { it >= 0 }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val playlistId = playlists.create(name)
            playlists.addSongs(playlistId, ids)
        }
    }


    fun renderLyricCard(line: String, onDone: (java.io.File?) -> Unit) {
        val song = currentSong.value ?: return onDone(null)
        viewModelScope.launch { onDone(lyricsCardRenderer.render(song, line)) }
    }


    val playbackSpeed: StateFlow<Float> = playerConnection.playbackSpeed
    fun setPlaybackSpeed(speed: Float) = playerConnection.setPlaybackSpeed(speed)
    fun moveQueueItem(from: Int, to: Int) = playerConnection.moveQueueItem(from, to)
    fun removeQueueItem(index: Int) = playerConnection.removeQueueItem(index)


    fun startSleepTimer(minutes: Int) = playerConnection.startSleepTimer(minutes)
    fun startSleepAtEndOfTrack() = playerConnection.startSleepAtEndOfTrack()
    fun cancelSleepTimer() = playerConnection.cancelSleepTimer()




    val visualizerBands: StateFlow<FloatArray> = visualizer.bands


    val amplitude: StateFlow<Float> = visualizer.amplitude
    val beatTick: StateFlow<Int> = visualizer.beatTick

    fun startVisualizer() = visualizer.start()
    fun stopVisualizer() = visualizer.stop()

    override fun onCleared() {
        visualizer.stop()
        super.onCleared()
    }
}
