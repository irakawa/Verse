package com.verse.music.data.repository

import com.verse.music.data.db.PlaylistDao
import com.verse.music.data.db.PlaylistEntity
import com.verse.music.data.db.SongEntity
import com.verse.music.data.db.toDomain
import com.verse.music.domain.model.Playlist
import com.verse.music.domain.model.Song
import com.verse.music.domain.repository.PlaylistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaylistRepositoryImpl @Inject constructor(
    private val dao: PlaylistDao,
) : PlaylistRepository {

    override fun playlists(): Flow<List<Playlist>> =
        dao.playlists().map { rows ->
            rows.map { row ->
                Playlist(
                    id = row.playlist.id,
                    name = row.playlist.name,
                    songCount = row.songCount,
                    durationMs = row.durationMs,
                    updatedAt = row.playlist.updatedAt,
                    coverAlbumIds = emptyList(),
                )
            }
        }.combineCovers().distinctUntilChanged()


    private fun Flow<List<Playlist>>.combineCovers(): Flow<List<Playlist>> =
        combine(dao.coverRows()) { lists, rows ->
            val covers = rows.groupBy({ it.playlistId }, { it.albumId })
                .mapValues { (_, albumIds) -> albumIds.distinct().take(4) }
            lists.map { it.copy(coverAlbumIds = covers[it.id].orEmpty()) }
        }

    override fun songsIn(playlistId: Long): Flow<List<Song>> =
        dao.songsIn(playlistId).map { list -> list.map(SongEntity::toDomain) }.distinctUntilChanged()

    override fun name(playlistId: Long): Flow<String?> = dao.name(playlistId)

    override fun coverAlbumIds(playlistId: Long): Flow<List<Long>> = dao.coverAlbumIds(playlistId)

    override suspend fun create(name: String): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.insertPlaylist(PlaylistEntity(name = name.trim(), createdAt = now, updatedAt = now))
    }

    override suspend fun rename(playlistId: Long, name: String) = withContext(Dispatchers.IO) {
        dao.rename(playlistId, name.trim(), System.currentTimeMillis())
    }

    override suspend fun delete(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylist(playlistId)
    }

    override suspend fun addSongs(playlistId: Long, songIds: List<Long>) = withContext(Dispatchers.IO) {
        if (songIds.isNotEmpty()) dao.addSongs(playlistId, songIds, System.currentTimeMillis())
    }

    override suspend fun removeSong(playlistId: Long, songId: Long) = withContext(Dispatchers.IO) {
        dao.removeAndClose(playlistId, songId, System.currentTimeMillis())
    }

    override suspend fun setOrder(playlistId: Long, orderedSongIds: List<Long>) =
        withContext(Dispatchers.IO) {
            dao.setOrder(playlistId, orderedSongIds, System.currentTimeMillis())
        }
}
