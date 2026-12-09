package com.verse.music.data.local

import com.verse.music.domain.model.Lyrics
import com.verse.music.domain.model.LyricsLine

/**
 * Single decision point for embedded lyric candidates (ID3 SYLT, USLT / Vorbis LYRICS).
 * The library scan and playback-time resolution call the same functions, so the row badge
 * and the lyrics screen cannot disagree.
 *
 * Two contracts live here:
 *  - Text carrying time stamps is either parsed and shown synchronized or not shown at all;
 *    stamps are never rendered as plain text.
 *  - A candidate whose timeline does not fit the track duration belongs to another version
 *    of the song and is rejected. Showing nothing is preferred to showing the wrong lyrics.
 */
object EmbeddedLyricsResolver {

    /** The last stamp may exceed the duration by this much (encoder padding, rounding). */
    const val END_TOLERANCE_MS = 5_000L

    /**
     * The last stamp must reach at least this share of the duration. Kept low so real lyrics
     * with a long instrumental outro pass; only a clearly shorter version is rejected.
     */
    const val MIN_COVERAGE = 0.2

    fun fromSylt(lines: List<LyricsLine>?, durationMs: Long): Lyrics.Synced? =
        lines?.takeIf { it.isNotEmpty() && fitsDuration(it, durationMs) }?.let(Lyrics::Synced)

    fun fromText(text: String?, durationMs: Long): Lyrics? {
        val trimmed = text?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (!LrcParser.looksSynced(trimmed)) return Lyrics.Plain(trimmed)
        val lines = LrcParser.parse(trimmed) ?: return null
        return if (fitsDuration(lines, durationMs)) Lyrics.Synced(lines) else null
    }

    /** SYLT takes precedence; when it is invalid the unsynchronized candidate is still evaluated. */
    fun resolve(sylt: List<LyricsLine>?, text: String?, durationMs: Long): Lyrics? =
        fromSylt(sylt, durationMs) ?: fromText(text, durationMs)

    /** [lines] is sorted by time. An unknown duration (<= 0) cannot reject a candidate. */
    private fun fitsDuration(lines: List<LyricsLine>, durationMs: Long): Boolean {
        if (durationMs <= 0) return true
        val last = lines.last().timeMs
        return last <= durationMs + END_TOLERANCE_MS && last >= durationMs * MIN_COVERAGE
    }
}
