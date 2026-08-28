package com.verse.music.domain.repository

import com.verse.music.domain.model.AlbumPlays
import com.verse.music.domain.model.ArtistPlays
import com.verse.music.domain.model.Song
import com.verse.music.domain.model.SongPlays
import com.verse.music.domain.model.StatsSummary
import kotlinx.coroutines.flow.Flow

interface StatsRepository {
    fun favoriteSongs(): Flow<List<Song>>

    fun favoriteIds(): Flow<Set<Long>>

    fun isFavorite(songId: Long): Flow<Boolean>

    suspend fun toggleFavorite(songId: Long)


    suspend fun recordPlay(songId: Long)

    fun recentlyPlayed(limit: Int): Flow<List<Song>>

    fun mostPlayed(limit: Int): Flow<List<Song>>

    fun recentlyAdded(limit: Int): Flow<List<Song>>

    fun neverPlayed(limit: Int): Flow<List<Song>>


    fun summary(since: Long): Flow<StatsSummary>
    fun topSongs(since: Long, limit: Int): Flow<List<SongPlays>>
    fun topArtists(since: Long, limit: Int): Flow<List<ArtistPlays>>
    fun topAlbums(since: Long, limit: Int): Flow<List<AlbumPlays>>
}
