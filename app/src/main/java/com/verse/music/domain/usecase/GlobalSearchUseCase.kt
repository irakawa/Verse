package com.verse.music.domain.usecase

import androidx.compose.runtime.Immutable
import com.verse.music.domain.model.Album
import com.verse.music.domain.model.Artist
import com.verse.music.domain.model.Playlist
import com.verse.music.domain.model.Song
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

@Immutable
data class SearchResults(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),

    val lyricsMatches: List<Song> = emptyList(),
) {
    val isEmpty: Boolean
        get() = songs.isEmpty() && albums.isEmpty() && artists.isEmpty() &&
            playlists.isEmpty() && lyricsMatches.isEmpty()
}

class GlobalSearchUseCase @Inject constructor(
    private val music: MusicRepository,
    private val playlists: PlaylistRepository,
) {
    operator fun invoke(query: String): Flow<SearchResults> {
        val q = query.trim()
        if (q.isEmpty()) return flowOf(SearchResults())
        return combine(
            music.search(q),
            music.albums(),
            music.artists(),
            playlists.playlists(),
            music.searchLyrics(q),
        ) { songs, albums, artists, lists, lyricHits ->
            val titleMatchIds = songs.map(Song::id).toHashSet()
            SearchResults(
                songs = songs.take(SONG_LIMIT),
                albums = albums.filter { it.title.contains(q, ignoreCase = true) }.take(ROW_LIMIT),
                artists = artists.filter { it.name.contains(q, ignoreCase = true) }.take(ROW_LIMIT),
                playlists = lists.filter { it.name.contains(q, ignoreCase = true) }.take(ROW_LIMIT),
                lyricsMatches = lyricHits.filter { it.id !in titleMatchIds },
            )
        }.distinctUntilChanged()
    }

    private companion object {
        const val SONG_LIMIT = 50
        const val ROW_LIMIT = 12
    }
}
