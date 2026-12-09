package com.verse.music.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.verse.music.core.util.LaunchActions
import com.verse.music.domain.model.Song
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.playback.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class ShellViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerConnection: PlayerConnection,
    private val launchActions: LaunchActions,
) : ViewModel() {



    val launchAction: StateFlow<String?> = launchActions.action

    fun clearLaunchAction() {
        launchActions.action.value = null
    }


    fun shuffleAllNow() {
        viewModelScope.launch {
            val songs = repository.songs().first { it.isNotEmpty() }
            playerConnection.shuffleAll(songs)
        }
    }


    private var scannedThisSession = false

    /**
     * Scans once per session. The permission gate calls this again on every activity
     * recreation; the ViewModel survives those, so the storage walk is not repeated.
     */
    fun onPermissionGranted() {
        if (scannedThisSession) return
        scannedThisSession = true
        viewModelScope.launch { repository.rescan() }
    }

    val currentSong: StateFlow<Song?> =
        combine(repository.songs(), playerConnection.currentMediaId) { all, mediaId ->
            mediaId?.let { id -> all.firstOrNull { it.id.toString() == id } }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isPlaying: StateFlow<Boolean> = playerConnection.isPlaying

    val durationMs: StateFlow<Long> = playerConnection.durationMs


    val positionMs = playerConnection.positionMs

    fun playPause() = playerConnection.playPause()
}
