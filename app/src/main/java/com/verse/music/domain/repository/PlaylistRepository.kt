package com.verse.music.domain.repository

import com.verse.music.domain.model.Playlist
import com.verse.music.domain.model.Song
import kotlinx.coroutines.flow.Flow

interface PlaylistRepository {
    fun playlists(): Flow<List<Playlist>>

    fun songsIn(playlistId: Long): Flow<List<Song>>

    fun name(playlistId: Long): Flow<String?>

    fun coverAlbumIds(playlistId: Long): Flow<List<Long>>

    suspend fun create(name: String): Long

    suspend fun rename(playlistId: Long, name: String)

    suspend fun delete(playlistId: Long)

    suspend fun addSongs(playlistId: Long, songIds: List<Long>)

    suspend fun removeSong(playlistId: Long, songId: Long)


    suspend fun setOrder(playlistId: Long, orderedSongIds: List<Long>)
}
