package com.verse.music.presentation.smart

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.domain.model.SmartListType
import com.verse.music.domain.model.Song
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
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SmartListViewModel @Inject constructor(
    savedState: SavedStateHandle,
    stats: StatsRepository,
    private val playerConnection: PlayerConnection,
) : ViewModel() {

    val type: SmartListType = savedState.get<String>("type")
        ?.let { stored -> SmartListType.entries.firstOrNull { it.name == stored } }
        ?: SmartListType.MOST_PLAYED

    val songs: StateFlow<List<Song>> = when (type) {
        SmartListType.MOST_PLAYED -> stats.mostPlayed(SMART_LIST_LIMIT)
        SmartListType.RECENTLY_PLAYED -> stats.recentlyPlayed(SMART_LIST_LIMIT)
        SmartListType.RECENTLY_ADDED -> stats.recentlyAdded(SMART_LIST_LIMIT)
        SmartListType.NEVER_PLAYED -> stats.neverPlayed(SMART_LIST_LIMIT)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = stats.favoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val currentMediaId: StateFlow<String?> = playerConnection.currentMediaId
    val isPlaying: StateFlow<Boolean> = playerConnection.isPlaying

    fun playFrom(index: Int) = playerConnection.playQueue(songs.value, index)
    fun shuffle() = playerConnection.shuffleAll(songs.value)

    private companion object {
        const val SMART_LIST_LIMIT = 200
    }
}

fun SmartListType.titleRes(): Int = when (this) {
    SmartListType.MOST_PLAYED -> R.string.smart_most_played
    SmartListType.RECENTLY_PLAYED -> R.string.smart_recently_played
    SmartListType.RECENTLY_ADDED -> R.string.smart_recently_added
    SmartListType.NEVER_PLAYED -> R.string.smart_never_played
}

fun SmartListType.icon(): ImageVector = when (this) {
    SmartListType.MOST_PLAYED -> Icons.AutoMirrored.Rounded.TrendingUp
    SmartListType.RECENTLY_PLAYED -> Icons.Rounded.History
    SmartListType.RECENTLY_ADDED -> Icons.Rounded.NewReleases
    SmartListType.NEVER_PLAYED -> Icons.Rounded.AutoAwesome
}


@Composable
fun SmartListScreen(
    onBack: () -> Unit,
    onGotoAlbum: (Long) -> Unit,
    onGotoArtist: (Long) -> Unit,
    viewModel: SmartListViewModel = hiltViewModel(),
) {
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentMediaId by viewModel.currentMediaId.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    var contextSong by remember { mutableStateOf<Song?>(null) }
    val type = viewModel.type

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
                icon = type.icon(),
                title = stringResource(R.string.smart_empty_title),
                body = stringResource(R.string.smart_empty_body),
            )
            return@Column
        }

        LazyColumn(Modifier.fillMaxSize()) {
            item(contentType = "header") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(160.dp)
                            .background(VerseColors.SurfaceHigh, MaterialTheme.shapes.large),
                    ) {
                        Icon(
                            imageVector = type.icon(),
                            contentDescription = null,
                            tint = VerseColors.Brass,
                            modifier = Modifier.size(64.dp),
                        )
                    }
                    Text(
                        text = stringResource(type.titleRes()),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                    Text(
                        text = stringResource(R.string.songs_count, songs.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
