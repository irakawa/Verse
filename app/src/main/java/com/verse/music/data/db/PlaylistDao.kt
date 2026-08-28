package com.verse.music.data.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow


data class PlaylistWithStats(
    @Embedded val playlist: PlaylistEntity,
    val songCount: Int,
    val durationMs: Long,
)

data class PlaylistCoverRow(val playlistId: Long, val albumId: Long)

@Dao
interface PlaylistDao {

    @Query(
        """
        SELECT p.*, COUNT(s.id) AS songCount, IFNULL(SUM(s.durationMs), 0) AS durationMs
        FROM playlists p
        LEFT JOIN playlist_entries e ON e.playlistId = p.id
        LEFT JOIN songs s ON s.id = e.songId
        GROUP BY p.id
        ORDER BY p.updatedAt DESC
        """,
    )
    fun playlists(): Flow<List<PlaylistWithStats>>

    @Query(
        """
        SELECT s.* FROM playlist_entries e
        JOIN songs s ON s.id = e.songId
        WHERE e.playlistId = :playlistId
        ORDER BY e.position ASC
        """,
    )
    fun songsIn(playlistId: Long): Flow<List<SongEntity>>


    @Query(
        """
        SELECT DISTINCT s.albumId FROM playlist_entries e
        JOIN songs s ON s.id = e.songId
        WHERE e.playlistId = :playlistId
        ORDER BY e.position ASC
        LIMIT 4
        """,
    )
    fun coverAlbumIds(playlistId: Long): Flow<List<Long>>


    @Query(
        """
        SELECT e.playlistId AS playlistId, s.albumId AS albumId
        FROM playlist_entries e
        JOIN songs s ON s.id = e.songId
        ORDER BY e.playlistId ASC, e.position ASC
        """,
    )
    fun coverRows(): Flow<List<PlaylistCoverRow>>

    @Query("SELECT name FROM playlists WHERE id = :id")
    fun name(id: Long): Flow<String?>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: Long, name: String, now: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("UPDATE playlists SET updatedAt = :now WHERE id = :id")
    suspend fun touch(id: Long, now: Long)

    @Query("SELECT IFNULL(MAX(position) + 1, 0) FROM playlist_entries WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntries(entries: List<PlaylistEntryEntity>)

    @Query("SELECT id FROM playlist_entries WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun entryIds(playlistId: Long): List<Long>

    @Query("SELECT id, songId FROM playlist_entries WHERE playlistId = :playlistId")
    suspend fun entryRows(playlistId: Long): List<EntryRow>

    @Query("UPDATE playlist_entries SET position = :position WHERE id = :entryId")
    suspend fun updatePosition(entryId: Long, position: Int)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSong(playlistId: Long, songId: Long)

    @Transaction
    suspend fun addSongs(playlistId: Long, songIds: List<Long>, now: Long) {
        var position = nextPosition(playlistId)
        insertEntries(songIds.map { PlaylistEntryEntity(playlistId = playlistId, songId = it, position = position++) })
        touch(playlistId, now)
    }






    @Transaction
    suspend fun setOrder(playlistId: Long, orderedSongIds: List<Long>, now: Long) {
        val entryBySong = entryRows(playlistId).associate { it.songId to it.id }
        orderedSongIds.forEachIndexed { index, songId ->
            entryBySong[songId]?.let { entryId -> updatePosition(entryId, index) }
        }
        touch(playlistId, now)
    }

    @Transaction
    suspend fun removeAndClose(playlistId: Long, songId: Long, now: Long) {
        removeSong(playlistId, songId)
        entryIds(playlistId).forEachIndexed { index, entryId -> updatePosition(entryId, index) }
        touch(playlistId, now)
    }
}

data class EntryRow(val id: Long, val songId: Long)
