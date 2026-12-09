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
        SELECT s.* FROM songs s
        JOIN lyrics_text l ON l.songId = s.id
        WHERE l.text LIKE '%' || :query || '%' ESCAPE '\'
        ORDER BY s.title COLLATE NOCASE ASC
        LIMIT :limit
        """,
    )
    fun searchLyrics(query: String, limit: Int): Flow<List<SongEntity>>

    /**
     * Callers chunk by [SQL_BIND_CHUNK]: SQLite on Android 11 and older allows 999 bound
     * variables per statement, and a longer list fails the query.
     */
    @Query("SELECT * FROM songs WHERE id IN (:ids)")
    suspend fun byIds(ids: List<Long>): List<SongEntity>

    @Query("SELECT id, dateModified, customPosition, lyricsOffsetMs, filePath FROM songs")
    suspend fun idAndModified(): List<IdModified>

    @Upsert
    suspend fun upsertAll(songs: List<SongEntity>)

    @Upsert
    suspend fun upsertLyricsText(rows: List<LyricsTextEntity>)

    /** Callers chunk by [SQL_BIND_CHUNK]; see [byIds]. */
    @Query("DELETE FROM lyrics_text WHERE songId IN (:ids)")
    suspend fun deleteLyricsText(ids: List<Long>)

    @Query("DELETE FROM lyrics_text WHERE songId NOT IN (SELECT id FROM songs)")
    suspend fun pruneLyricsText()

    /** Callers chunk by [SQL_BIND_CHUNK]; see [byIds]. */
    @Query("DELETE FROM songs WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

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
    val filePath: String,
)

/** Most ids bound in one statement; leaves headroom below the 999 limit. */
const val SQL_BIND_CHUNK = 900
