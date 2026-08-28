package com.verse.music.presentation.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.domain.model.Song
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.domain.repository.StatsRepository
import com.verse.music.playback.PlayerConnection
import com.verse.music.presentation.components.BottomChromeSpacer
import com.verse.music.presentation.components.EmptyState
import com.verse.music.presentation.components.SongContextSheet
import com.verse.music.presentation.components.SongRow
import com.verse.music.presentation.theme.VerseColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject


const val GENRE_NONE = "__none__"

@HiltViewModel
class GenreViewModel @Inject constructor(
    savedState: SavedStateHandle,
    repository: MusicRepository,
    stats: StatsRepository,
    private val playerConnection: PlayerConnection,
) : ViewModel() {

    val genreName: String = savedState.get<String>("name").orEmpty()

    val songs: StateFlow<List<Song>> = repository.songs()
        .map { library ->
            library
                .filter {
                    if (genreName == GENRE_NONE) it.genre == null else it.genre == genreName
                }
                .sortedBy { it.title.lowercase() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = stats.favoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val currentMediaId: StateFlow<String?> = playerConnection.currentMediaId
    val isPlaying: StateFlow<Boolean> = playerConnection.isPlaying

    fun playFrom(index: Int) = playerConnection.playQueue(songs.value, index)
    fun shuffle() = playerConnection.shuffleAll(songs.value)
}


@Composable
fun GenreScreen(
    onBack: () -> Unit,
    onGotoAlbum: (Long) -> Unit,
    onGotoArtist: (Long) -> Unit,
    viewModel: GenreViewModel = hiltViewModel(),
) {
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentMediaId by viewModel.currentMediaId.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    var contextSong by remember { mutableStateOf<Song?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
        }

        if (songs.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Category,
                title = stringResource(R.string.empty_library_title),
                body = stringResource(R.string.empty_library_body),
            )
            return@Column
        }

        LazyColumn(Modifier.fillMaxSize()) {
            item(contentType = "header") {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Category,
                            contentDescription = null,
                            tint = VerseColors.Steel,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = if (viewModel.genreName == GENRE_NONE) {
                                stringResource(R.string.genre_none)
                            } else {
                                viewModel.genreName
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.songs_count, songs.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 16.dp),
                    ) {
                        Button(
                            onClick = { viewModel.playFrom(0) },
                            colors = ButtonDefaults.buttonColors(containerColor = VerseColors.Brass),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.play_all))
                        }
                        OutlinedButton(onClick = viewModel::shuffle) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = VerseColors.Brass)
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.shuffle_all), color = VerseColors.Brass)
                        }
                    }
                }
            }
            itemsIndexed(songs, key = { _, s -> s.id }, contentType = { _, _ -> "song" }) { index, song ->
                SongRow(
                    song = song,
                    isCurrent = song.id.toString() == currentMediaId,

                    isPlaying = isPlaying && song.id.toString() == currentMediaId,
                    isFavorite = song.id in favoriteIds,
                    onClick = { viewModel.playFrom(index) },
                    onLongClick = { contextSong = song },
                )
            }
            item { BottomChromeSpacer() }
        }
    }

    contextSong?.let { song ->
        SongContextSheet(
            song = song,
            onDismiss = { contextSong = null },
            onPlay = { viewModel.playFrom(songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)) },
            onGotoAlbum = onGotoAlbum,
            onGotoArtist = onGotoArtist,
        )
    }
}
