package com.verse.music.domain.usecase

import com.verse.music.domain.model.Lyrics
import com.verse.music.domain.model.Song
import com.verse.music.domain.repository.LyricsRepository
import javax.inject.Inject

class GetLyricsUseCase @Inject constructor(
    private val repository: LyricsRepository,
) {
    suspend operator fun invoke(song: Song): Lyrics = repository.lyricsFor(song)
}
