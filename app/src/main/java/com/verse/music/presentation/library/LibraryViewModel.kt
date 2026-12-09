package com.verse.music.presentation.library

import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.app.RecoverableSecurityException
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.verse.music.data.local.SettingsStore
import com.verse.music.domain.model.Album
import com.verse.music.domain.model.Artist
import com.verse.music.domain.model.Playlist
import com.verse.music.domain.model.Song
import com.verse.music.domain.model.SongSort
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.domain.repository.PlaylistRepository
import com.verse.music.domain.repository.StatsRepository
import com.verse.music.domain.usecase.GetSortedSongsUseCase
import com.verse.music.domain.usecase.SortedSongs
import com.verse.music.playback.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    getSortedSongs: GetSortedSongsUseCase,
    @ApplicationContext private val context: Context,
    private val repository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    stats: StatsRepository,
    private val settings: SettingsStore,
    private val playerConnection: PlayerConnection,
) : ViewModel() {






    val library: StateFlow<SortedSongs?> = getSortedSongs(settings.songSort)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val songs: StateFlow<List<Song>> = library
        .map { it?.songs ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val albums: StateFlow<List<Album>> = repository.albums()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val artists: StateFlow<List<Artist>> = repository.artists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<Playlist>> = playlistRepository.playlists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = stats.favoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val currentMediaId: StateFlow<String?> = playerConnection.currentMediaId

    val isPlaying: StateFlow<Boolean> = playerConnection.isPlaying

    val isScanning: StateFlow<Boolean> = repository.isScanning

    fun setSort(sort: SongSort) {
        viewModelScope.launch { settings.setSongSort(sort) }
    }


    fun persistCustomOrder(orderedIds: List<Long>) {
        viewModelScope.launch { repository.setCustomOrder(orderedIds) }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch { playlistRepository.create(name) }
    }

    fun playFrom(list: List<Song>, index: Int) = playerConnection.playQueue(list, index)

    fun shuffleAll(list: List<Song>) = playerConnection.shuffleAll(list)



    private val _selection = MutableStateFlow<Set<Long>>(emptySet())
    val selection: StateFlow<Set<Long>> = _selection.asStateFlow()

    fun toggleSelected(id: Long) {
        _selection.update { if (id in it) it - id else it + id }
    }

    fun clearSelection() {
        _selection.value = emptySet()
    }

    fun selectAll() {
        _selection.value = songs.value.map(Song::id).toSet()
    }


    private fun selectedSongs(): List<Song> =
        songs.value.filter { it.id in _selection.value }

    fun playNextSelected() {
        playerConnection.playNext(selectedSongs())
        clearSelection()
    }

    fun queueSelected() {
        playerConnection.addToQueue(selectedSongs())
        clearSelection()
    }

    fun addSelectedToPlaylist(playlistId: Long) {
        val ids = selectedSongs().map(Song::id)
        clearSelection()
        viewModelScope.launch { playlistRepository.addSongs(playlistId, ids) }
    }

    fun createPlaylistWithSelected(name: String) {
        val ids = selectedSongs().map(Song::id)
        clearSelection()
        viewModelScope.launch {
            val id = playlistRepository.create(name)
            playlistRepository.addSongs(id, ids)
        }
    }

    fun blacklistSelected() {
        val paths = selectedSongs().map(Song::filePath)
        clearSelection()
        viewModelScope.launch {
            paths.forEach { settings.addToBlacklist(it) }
            repository.rescan()
        }
    }






    fun trashSelected(onNeedsSystemConfirm: (IntentSender) -> Unit) {
        val targets = selectedSongs().filter(Song::isMediaStoreAudio)
        if (targets.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val uris = targets.map {
                ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it.id)
            }
            if (Build.VERSION.SDK_INT >= 30) {
                val request =
                    MediaStore.createTrashRequest(context.contentResolver, uris, true)
                withContext(Dispatchers.Main) { onNeedsSystemConfirm(request.intentSender) }
            } else {



                pendingTrash.clear()
                pendingTrash.addAll(uris)
                withContext(Dispatchers.Main) { clearSelection() }
                processPendingTrash(onNeedsSystemConfirm)
            }
        }
    }

    private val pendingTrash = ArrayDeque<android.net.Uri>()

    private fun processPendingTrash(onNeedsSystemConfirm: (IntentSender) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            while (pendingTrash.isNotEmpty()) {
                val uri = pendingTrash.first()
                try {
                    context.contentResolver.delete(uri, null, null)
                    pendingTrash.removeFirst()
                } catch (e: SecurityException) {
                    if (Build.VERSION.SDK_INT == 29 && e is RecoverableSecurityException) {


                        val sender = e.userAction.actionIntent.intentSender
                        withContext(Dispatchers.Main) { onNeedsSystemConfirm(sender) }
                        return@launch
                    }
                    pendingTrash.removeFirst()
                }
            }
            repository.rescan()
        }
    }


    fun onTrashConfirmed(onNeedsSystemConfirm: (IntentSender) -> Unit = {}) {
        clearSelection()
        processPendingTrash(onNeedsSystemConfirm)
    }
}
