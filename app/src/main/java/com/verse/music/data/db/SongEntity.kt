package com.verse.music.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.verse.music.domain.model.LyricsState
import com.verse.music.domain.model.AudioCategory
import com.verse.music.domain.model.ClassificationConfidence
import com.verse.music.data.local.MediaScanner
import com.verse.music.domain.model.Song

@Entity(
    tableName = "songs",
    indices = [Index("title"), Index("artist"), Index("album"), Index("dateAdded")],
)
data class SongEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val filePath: String,
    val mimeType: String,
    val dateAdded: Long,
    val dateModified: Long,
    val track: Int,
    val year: Int,

    val lyricsState: Int,

    val customPosition: Int?,

    val replayGainDb: Double?,

    @ColumnInfo(defaultValue = "0")
    val lyricsOffsetMs: Int = 0,

    val genre: String? = null,
    @ColumnInfo(defaultValue = "0")
    val audioCategory: Int = AudioCategory.MUSIC.ordinal,
    @ColumnInfo(defaultValue = "1")
    val classificationConfidence: Int = ClassificationConfidence.HEURISTIC_FLAGGED.ordinal,
)


@Entity(tableName = "lyrics_text")
data class LyricsTextEntity(
    @PrimaryKey val songId: Long,

    val text: String,
)

fun SongEntity.toDomain(): Song = Song(
    id = id,
    title = title,
    artist = artist.orUnknown(Song.UNKNOWN_ARTIST),
    artistId = artistId,
    album = album.orUnknown(Song.UNKNOWN_ALBUM),
    albumId = albumId,
    durationMs = durationMs,
    filePath = filePath,
    mimeType = mimeType,
    dateAdded = dateAdded,
    dateModified = dateModified,
    track = track,
    year = year,
    lyricsState = LyricsState.entries.getOrElse(lyricsState) { LyricsState.UNKNOWN },
    customPosition = customPosition,
    replayGainDb = replayGainDb,
    lyricsOffsetMs = lyricsOffsetMs,
    genre = genre,
    audioCategory = AudioCategory.entries.getOrElse(audioCategory) { AudioCategory.MUSIC },
    classificationConfidence = ClassificationConfidence.entries.getOrElse(
        classificationConfidence,
    ) { ClassificationConfidence.HEURISTIC_FLAGGED },
)

fun String.orUnknown(label: String): String =
    if (this == MediaScanner.UNKNOWN_MEDIA_VALUE) label else this
