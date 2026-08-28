package com.verse.music.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StatsDao {



    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun removeFavorite(songId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE songId = :songId)")
    fun isFavorite(songId: Long): Flow<Boolean>

    @Query("SELECT songId FROM favorites")
    fun favoriteIds(): Flow<List<Long>>

    @Query(
        """
        SELECT s.* FROM favorites f
        JOIN songs s ON s.id = f.songId
        ORDER BY f.addedAt DESC
        """,
    )
    fun favoriteSongs(): Flow<List<SongEntity>>



    @Insert
    suspend fun recordPlay(event: PlayHistoryEntity)

    @Query(
        """
        SELECT s.* FROM songs s
        JOIN (SELECT songId, MAX(playedAt) AS lastPlayed FROM play_history GROUP BY songId) h
          ON h.songId = s.id
        ORDER BY h.lastPlayed DESC
        LIMIT :limit
        """,
    )
    fun recentlyPlayed(limit: Int): Flow<List<SongEntity>>

    @Query(
        """
        SELECT s.* FROM songs s
        JOIN (SELECT songId, COUNT(*) AS plays FROM play_history GROUP BY songId) h
          ON h.songId = s.id
        ORDER BY h.plays DESC
        LIMIT :limit
        """,
    )
    fun mostPlayed(limit: Int): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs ORDER BY dateAdded DESC LIMIT :limit")
    fun recentlyAdded(limit: Int): Flow<List<SongEntity>>


    @Query(
        """
        SELECT * FROM songs
        WHERE id NOT IN (SELECT DISTINCT songId FROM play_history)
        ORDER BY title COLLATE NOCASE ASC
        LIMIT :limit
        """,
    )
    fun neverPlayed(limit: Int): Flow<List<SongEntity>>



    @Query(
        """
        SELECT COUNT(*) AS totalPlays,
               COUNT(DISTINCT h.songId) AS distinctSongs,
               IFNULL(SUM(s.durationMs), 0) AS listenedMs
        FROM play_history h
        JOIN songs s ON s.id = h.songId
        WHERE h.playedAt >= :since
        """,
    )
    fun statsSummary(since: Long): Flow<StatsSummaryRow>

    @Query(
        """
        SELECT s.*, COUNT(*) AS plays
        FROM play_history h JOIN songs s ON s.id = h.songId
        WHERE h.playedAt >= :since
        GROUP BY h.songId ORDER BY plays DESC LIMIT :limit
        """,
    )
    fun topSongs(since: Long, limit: Int): Flow<List<SongPlaysRow>>

    @Query(
        """
        SELECT s.artistId AS artistId, s.artist AS name, COUNT(*) AS plays
        FROM play_history h JOIN songs s ON s.id = h.songId
        WHERE h.playedAt >= :since
        GROUP BY s.artistId ORDER BY plays DESC LIMIT :limit
        """,
    )
    fun topArtists(since: Long, limit: Int): Flow<List<ArtistPlaysRow>>

    @Query(
        """
        SELECT s.albumId AS albumId, s.album AS title, s.artist AS artist, COUNT(*) AS plays
        FROM play_history h JOIN songs s ON s.id = h.songId
        WHERE h.playedAt >= :since
        GROUP BY s.albumId ORDER BY plays DESC LIMIT :limit
        """,
    )
    fun topAlbums(since: Long, limit: Int): Flow<List<AlbumPlaysRow>>

    /** Orphan cleanup after a rescan removes songs. */
    @Query("DELETE FROM play_history WHERE songId NOT IN (SELECT id FROM songs)")
    suspend fun pruneHistory()

    @Query("DELETE FROM favorites WHERE songId NOT IN (SELECT id FROM songs)")
    suspend fun pruneFavorites()
}

data class StatsSummaryRow(val totalPlays: Int, val distinctSongs: Int, val listenedMs: Long)

data class SongPlaysRow(@androidx.room.Embedded val song: SongEntity, val plays: Int)

data class ArtistPlaysRow(val artistId: Long, val name: String, val plays: Int)

data class AlbumPlaysRow(val albumId: Long, val title: String, val artist: String, val plays: Int)
