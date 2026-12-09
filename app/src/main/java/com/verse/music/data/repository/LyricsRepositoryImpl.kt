package com.verse.music.data.repository

import com.verse.music.data.local.EmbeddedLyricsResolver
import com.verse.music.data.local.ImportedLyricsStore
import com.verse.music.data.local.LrcParser
import com.verse.music.data.local.LyricsTextDecoder
import com.verse.music.data.local.TagReader
import com.verse.music.domain.model.Lyrics
import com.verse.music.domain.model.Song
import com.verse.music.domain.model.AudioCategory
import com.verse.music.domain.repository.LyricsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton





@Singleton
class LyricsRepositoryImpl @Inject constructor(
    private val tagReader: TagReader,
    private val importedLyrics: ImportedLyricsStore,
) : LyricsRepository {

    override suspend fun lyricsFor(song: Song): Lyrics = withContext(Dispatchers.IO) {





        resolve(song)
    }

    private fun resolve(song: Song): Lyrics {

        importedLyrics.read(song.id)?.let { imported ->
            LrcParser.parse(imported)?.let { return Lyrics.Synced(it) }
            return Lyrics.Plain(imported.trim())
        }

        val lrcFile = File(MusicRepositoryImpl.lrcPathFor(song.filePath))
        resolveLrc(lrcFile)?.let { return it }

        if (song.audioCategory != AudioCategory.MUSIC) return Lyrics.NotFound

        EmbeddedLyricsResolver.fromSylt(tagReader.readSyltLyrics(song.filePath), song.durationMs)
            ?.let { return it }
        EmbeddedLyricsResolver.fromText(tagReader.readEmbeddedLyrics(song.filePath), song.durationMs)
            ?.let { return it }

        VersionLrcMatcher.find(song)?.let { resolveLrc(it)?.let { lyrics -> return lyrics } }

        return Lyrics.NotFound
    }

    private fun resolveLrc(file: File): Lyrics? {
        if (!file.canRead()) return null
        val text = runCatching { LyricsTextDecoder.decode(file.readBytes()) }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
        LrcParser.parse(text)?.let { return Lyrics.Synced(it) }
        return Lyrics.Plain(text.trim())
    }
}
