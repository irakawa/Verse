package com.verse.music.presentation.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.domain.model.Song
import com.verse.music.domain.usecase.GlobalSearchUseCase
import com.verse.music.domain.usecase.SearchResults
import com.verse.music.playback.PlayerConnection
import com.verse.music.presentation.components.ArtworkImage
import com.verse.music.presentation.components.BottomChromeSpacer
import com.verse.music.presentation.components.CollageArtwork
import com.verse.music.presentation.components.EmptyState
import com.verse.music.presentation.components.SongContextSheet
import com.verse.music.presentation.components.SongRow
import com.verse.music.presentation.theme.VerseColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    globalSearch: GlobalSearchUseCase,
    private val playerConnection: PlayerConnection,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val results: StateFlow<SearchResults> = _query
        .debounce(300)
        .flatMapLatest { globalSearch(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchResults())

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun playSong(songs: List<Song>, index: Int) = playerConnection.playQueue(songs, index)
}

@Composable
fun SearchScreen(
    onGotoAlbum: (Long) -> Unit,
    onGotoArtist: (Long) -> Unit,
    onGotoPlaylist: (Long) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    var contextSong by remember { mutableStateOf<Song?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_search),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            placeholder = {
                Text(
                    stringResource(R.string.search_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VerseColors.BrassDim,
                unfocusedBorderColor = VerseColors.SurfaceHigh,
                focusedContainerColor = VerseColors.Surface,
                unfocusedContainerColor = VerseColors.Surface,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))

        when {
            query.isBlank() -> EmptyState(
                icon = Icons.Rounded.Search,
                title = stringResource(R.string.search_start_title),
                body = stringResource(R.string.search_start_body),
            )
            results.isEmpty -> EmptyState(
                icon = Icons.Rounded.SearchOff,
                title = stringResource(R.string.empty_search_title),
                body = stringResource(R.string.empty_search_body),
            )
            else -> ResultList(
                results = results,
                onPlaySong = viewModel::playSong,
                onLongPress = { contextSong = it },
                onGotoAlbum = onGotoAlbum,
                onGotoArtist = onGotoArtist,
                onGotoPlaylist = onGotoPlaylist,
            )
        }
    }

    contextSong?.let { song ->
        SongContextSheet(
            song = song,
            onDismiss = { contextSong = null },
            onPlay = {
                val songs = viewModel.results.value.songs
                viewModel.playSong(songs, songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0))
            },
            onGotoAlbum = onGotoAlbum,
            onGotoArtist = onGotoArtist,
        )
    }
}

@Composable
private fun ResultList(
    results: SearchResults,
    onPlaySong: (List<Song>, Int) -> Unit,
    onLongPress: (Song) -> Unit,
    onGotoAlbum: (Long) -> Unit,
    onGotoArtist: (Long) -> Unit,
    onGotoPlaylist: (Long) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize()) {
        if (results.songs.isNotEmpty()) {
            item(contentType = "header") { SectionHeader(stringResource(R.string.tab_songs)) }
            itemsIndexed(results.songs, key = { _, s -> "s${s.id}" }, contentType = { _, _ -> "song" }) { index, song ->
                SongRow(
                    song = song,
                    isCurrent = false,
                    isFavorite = false,
                    onClick = { onPlaySong(results.songs, index) },
                    onLongClick = { onLongPress(song) },
                )
            }
        }
        if (results.lyricsMatches.isNotEmpty()) {

            item(contentType = "header") { SectionHeader(stringResource(R.string.search_lyrics_section)) }
            itemsIndexed(
                results.lyricsMatches,
                key = { _, s -> "ly${s.id}" },
                contentType = { _, _ -> "song" },
            ) { index, song ->
                SongRow(
                    song = song,
                    isCurrent = false,
                    isFavorite = false,
                    onClick = { onPlaySong(results.lyricsMatches, index) },
                    onLongClick = { onLongPress(song) },
                )
            }
        }
        if (results.albums.isNotEmpty()) {
            item(contentType = "header") { SectionHeader(stringResource(R.string.tab_albums)) }
            items(results.albums, key = { "al${it.id}" }, contentType = { "album" }) { album ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable { onGotoAlbum(album.id) },
                ) {
                    ArtworkImage(
                        uri = album.artworkUri,
                        contentDescription = null,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.size(48.dp),
                    )
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = album.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (results.artists.isNotEmpty()) {
            item(contentType = "header") { SectionHeader(stringResource(R.string.tab_artists)) }
            items(results.artists, key = { "ar${it.id}" }, contentType = { "artist" }) { artist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable { onGotoArtist(artist.id) },
                ) {
                    ArtworkImage(
                        uri = artist.artworkUri,
                        contentDescription = null,
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
        }
        if (results.playlists.isNotEmpty()) {
            item(contentType = "header") { SectionHeader(stringResource(R.string.tab_playlists)) }
            items(results.playlists, key = { "p${it.id}" }, contentType = { "playlist" }) { playlist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable { onGotoPlaylist(playlist.id) },
                ) {
                    CollageArtwork(
                        albumIds = playlist.coverAlbumIds,
                        contentDescription = null,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.size(48.dp),
                    )
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(R.string.songs_count, playlist.songCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { BottomChromeSpacer() }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}
