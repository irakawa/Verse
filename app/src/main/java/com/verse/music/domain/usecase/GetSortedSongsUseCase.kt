package com.verse.music.domain.usecase

import androidx.compose.runtime.Immutable
import com.verse.music.domain.model.Song
import com.verse.music.domain.model.SongSort
import com.verse.music.domain.model.sortedWith
import com.verse.music.domain.repository.MusicRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject








@Immutable
data class SortedSongs(val sort: SongSort, val songs: List<Song>)

class GetSortedSongsUseCase @Inject constructor(
    private val repository: MusicRepository,
) {
    operator fun invoke(sort: Flow<SongSort>): Flow<SortedSongs> =
        combine(repository.songs(), sort) { songs, songSort ->
            SortedSongs(sort = songSort, songs = songs.sortedWith(songSort))
        }.distinctUntilChanged().flowOn(Dispatchers.Default)
}
