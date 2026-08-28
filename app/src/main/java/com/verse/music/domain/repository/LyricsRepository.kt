package com.verse.music.domain.repository

import com.verse.music.domain.model.Lyrics
import com.verse.music.domain.model.Song

interface LyricsRepository {

    suspend fun lyricsFor(song: Song): Lyrics
}
