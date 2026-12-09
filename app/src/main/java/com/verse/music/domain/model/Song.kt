package com.verse.music.domain.model

import androidx.compose.runtime.Immutable


enum class LyricsState { UNKNOWN, NONE, PLAIN, SYNCED }

enum class AudioCategory { MUSIC, SFX, SHOW_EDIT }

enum class ClassificationConfidence { FINGERPRINT_CONFIRMED, HEURISTIC_FLAGGED }

@Immutable
data class Song(
    val id: Long,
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
    val lyricsState: LyricsState,

    val customPosition: Int?,

    val replayGainDb: Double? = null,

    val lyricsOffsetMs: Int = 0,

    val genre: String? = null,
    val audioCategory: AudioCategory = AudioCategory.MUSIC,
    val classificationConfidence: ClassificationConfidence =
        ClassificationConfidence.HEURISTIC_FLAGGED,
) {





    val artworkUri: String
        get() = "verse-art://song?path=" +
            java.net.URLEncoder.encode(filePath, "UTF-8") +
            "&album=$albumId&mod=$dateModified"


    val albumArtUri: String
        get() = "content://media/external/audio/albumart/$albumId"

    val mediaUri: String
        get() = if (filePath.startsWith("content:")) {

            filePath
        } else if (isDsd) {


            android.net.Uri.fromFile(java.io.File(filePath)).toString()
        } else {
            "content://media/external/audio/media/$id"
        }

    /**
     * Whether this row exists in the MediaStore audio table. Trash, ringtone and system
     * write requests address `audio/media/<id>`, which does not identify SAF documents or
     * DSD files found on the file system.
     */
    val isMediaStoreAudio: Boolean
        get() = !filePath.startsWith("content:") && !isDsd

    companion object {
        const val UNKNOWN_ARTIST = "Unknown artist"
        const val UNKNOWN_ALBUM = "Unknown album"
    }

    private val isDsd: Boolean
        get() = filePath.endsWith(".dsf", ignoreCase = true) ||
            filePath.endsWith(".dff", ignoreCase = true)
}
