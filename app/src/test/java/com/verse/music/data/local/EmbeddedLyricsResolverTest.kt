package com.verse.music.data.local

import com.verse.music.domain.model.Lyrics
import com.verse.music.domain.model.LyricsLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmbeddedLyricsResolverTest {

    private val threeMinutes = 180_000L

    private fun sylt(vararg timesMs: Long) = timesMs.map { LyricsLine(it, "line@$it") }

    @Test fun `lrc text embedded as unsynced lyrics is shown synced, never as raw stamps`() {
        val text = "[00:12.60]first line\n[01:30.00]second line\n[02:40.00]last line"

        val result = EmbeddedLyricsResolver.fromText(text, threeMinutes)

        assertTrue(result is Lyrics.Synced)
        val lines = (result as Lyrics.Synced).lines
        assertEquals(listOf(12_600L, 90_000L, 160_000L), lines.map { it.timeMs })
        assertFalse(lines.any { '[' in it.text })
    }

    @Test fun `text without time tags stays plain`() {
        val result = EmbeddedLyricsResolver.fromText("  first line\nsecond line  ", threeMinutes)

        assertEquals(Lyrics.Plain("first line\nsecond line"), result)
    }

    @Test fun `blank text is no candidate`() {
        assertNull(EmbeddedLyricsResolver.fromText("  \n ", threeMinutes))
        assertNull(EmbeddedLyricsResolver.fromText(null, threeMinutes))
    }

    @Test fun `synced text for a longer version is rejected, not shown as plain`() {
        val text = "[00:10.00]a\n[04:30.00]b"

        assertNull(EmbeddedLyricsResolver.fromText(text, threeMinutes))
    }

    @Test fun `sylt ending within tolerance of the track end is accepted`() {
        val lines = sylt(1_000, threeMinutes + EmbeddedLyricsResolver.END_TOLERANCE_MS)

        assertEquals(Lyrics.Synced(lines), EmbeddedLyricsResolver.fromSylt(lines, threeMinutes))
    }

    @Test fun `sylt running past the track end is rejected`() {
        val lines = sylt(1_000, threeMinutes + EmbeddedLyricsResolver.END_TOLERANCE_MS + 1)

        assertNull(EmbeddedLyricsResolver.fromSylt(lines, threeMinutes))
    }

    @Test fun `sylt covering only the start of the track is rejected`() {
        assertNull(EmbeddedLyricsResolver.fromSylt(sylt(1_000, 20_000), threeMinutes))
    }

    @Test fun `long instrumental outro does not reject real lyrics`() {
        val lines = sylt(1_000, 60_000)

        assertEquals(Lyrics.Synced(lines), EmbeddedLyricsResolver.fromSylt(lines, threeMinutes))
    }

    @Test fun `unknown duration cannot reject a candidate`() {
        val lines = sylt(1_000, 900_000)

        assertEquals(Lyrics.Synced(lines), EmbeddedLyricsResolver.fromSylt(lines, 0))
    }

    @Test fun `empty or missing sylt is no candidate`() {
        assertNull(EmbeddedLyricsResolver.fromSylt(emptyList(), threeMinutes))
        assertNull(EmbeddedLyricsResolver.fromSylt(null, threeMinutes))
    }

    @Test fun `invalid sylt falls through to the unsynced candidate`() {
        val wrongVersion = sylt(1_000, 400_000)

        val result = EmbeddedLyricsResolver.resolve(wrongVersion, "plain words", threeMinutes)

        assertEquals(Lyrics.Plain("plain words"), result)
    }

    @Test fun `valid sylt wins over the unsynced candidate`() {
        val lines = sylt(1_000, 170_000)

        val result = EmbeddedLyricsResolver.resolve(lines, "plain words", threeMinutes)

        assertEquals(Lyrics.Synced(lines), result)
    }
}
