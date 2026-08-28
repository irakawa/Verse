package com.verse.music.domain.model

import androidx.compose.runtime.Immutable


@Immutable
data class StatsSummary(
    val totalPlays: Int,
    val distinctSongs: Int,
    val listenedMs: Long,
)

@Immutable
data class ArtistPlays(
    val artistId: Long,
    val name: String,
    val plays: Int,
)

@Immutable
data class AlbumPlays(
    val albumId: Long,
    val title: String,
    val artist: String,
    val plays: Int,
)

@Immutable
data class SongPlays(
    val song: Song,
    val plays: Int,
)
