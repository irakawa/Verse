package com.verse.music.presentation.playlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.verse.music.domain.model.Song
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.domain.repository.PlaylistRepository
import com.verse.music.domain.repository.StatsRepository
import com.verse.music.playback.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val playlists: PlaylistRepository,
    repository: MusicRepository,
    stats: StatsRepository,
    private val playerConnection: PlayerConnection,
) : ViewModel() {
    private val playlistId: Long = checkNotNull(savedStateHandle["playlistId"])

    val name: StateFlow<String?> = playlists.name(playlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val songs: StateFlow<List<Song>> = playlists.songsIn(playlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val coverAlbumIds: StateFlow<List<Long>> = playlists.coverAlbumIds(playlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())


    val allSongs: StateFlow<List<Song>> = repository.songs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = stats.favoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val currentMediaId: StateFlow<String?> = playerConnection.currentMediaId

    val isPlaying: StateFlow<Boolean> = playerConnection.isPlaying

    fun rename(newName: String) {
        viewModelScope.launch { playlists.rename(playlistId, newName) }
    }

    fun delete() {
        viewModelScope.launch { playlists.delete(playlistId) }
    }

    fun addSongs(songIds: List<Long>) {
        viewModelScope.launch { playlists.addSongs(playlistId, songIds) }
    }

    fun removeSong(songId: Long) {
        viewModelScope.launch { playlists.removeSong(playlistId, songId) }
    }


    fun persistOrder(orderedIds: List<Long>) {
        viewModelScope.launch { playlists.setOrder(playlistId, orderedIds) }
    }

    fun playFrom(list: List<Song>, index: Int) = playerConnection.playQueue(list, index)

    fun shuffle(list: List<Song>) = playerConnection.shuffleAll(list)
}
