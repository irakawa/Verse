package com.verse.music.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {


    @Query("SELECT * FROM songs")
    fun songs(): Flow<List<SongEntity>>

    @Query(
        """
        SELECT * FROM songs
        WHERE title LIKE '%' || :query || '%' ESCAPE '\'
           OR artist LIKE '%' || :query || '%' ESCAPE '\'
           OR album LIKE '%' || :query || '%' ESCAPE '\'
        ORDER BY title COLLATE NOCASE ASC
        """,
    )
    fun search(query: String): Flow<List<SongEntity>>


    @Query(
        """
        SELECT s.* FROM songs s
        JOIN lyrics_text l ON l.songId = s.id
        WHERE l.text LIKE '%' || :query || '%' ESCAPE '\'
        ORDER BY s.title COLLATE NOCASE ASC
        LIMIT :limit
        """,
    )
    fun searchLyrics(query: String, limit: Int): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id IN (:ids)")
    suspend fun byIds(ids: List<Long>): List<SongEntity>

    @Query("SELECT id, dateModified, customPosition, lyricsOffsetMs FROM songs")
    suspend fun idAndModified(): List<IdModified>

    @Upsert
    suspend fun upsertAll(songs: List<SongEntity>)

    @Upsert
    suspend fun upsertLyricsText(rows: List<LyricsTextEntity>)

    @Query("DELETE FROM lyrics_text WHERE songId IN (:ids)")
    suspend fun deleteLyricsText(ids: List<Long>)

    @Query("DELETE FROM lyrics_text WHERE songId NOT IN (SELECT id FROM songs)")
    suspend fun pruneLyricsText()

    @Query("DELETE FROM songs WHERE id NOT IN (:keepIds)")
    suspend fun deleteNotIn(keepIds: List<Long>)

    @Query("UPDATE songs SET lyricsState = :state WHERE id = :id")
    suspend fun updateLyricsState(id: Long, state: Int)

    @Query("UPDATE songs SET lyricsOffsetMs = :offsetMs WHERE id = :id")
    suspend fun updateLyricsOffset(id: Long, offsetMs: Int)

    @Query("UPDATE songs SET customPosition = :position WHERE id = :id")
    suspend fun updateCustomPosition(id: Long, position: Int)


    @Transaction
    suspend fun setCustomOrder(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> updateCustomPosition(id, index) }
    }
}

data class IdModified(
    val id: Long,
    val dateModified: Long,
    val customPosition: Int?,
    val lyricsOffsetMs: Int,
)
