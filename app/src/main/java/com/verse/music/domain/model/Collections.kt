package com.verse.music.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val songCount: Int,
    val durationMs: Long,
    val year: Int,
) {
    val artworkUri: String
        get() = "content://media/external/audio/albumart/$id"
}

@Immutable
data class Artist(
    val id: Long,
    val name: String,
    val songCount: Int,
    val albumCount: Int,

    val coverAlbumId: Long,
) {
    val artworkUri: String
        get() = "content://media/external/audio/albumart/$coverAlbumId"
}

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val songCount: Int,
    val durationMs: Long,
    val updatedAt: Long,

    val coverAlbumIds: List<Long>,
)
