package com.verse.music.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SongSortTest {

    private fun song(id: Long, title: String, customPosition: Int? = null) = Song(
        id = id,
        title = title,
        artist = "artist",
        artistId = 1,
        album = "album",
        albumId = 1,
        durationMs = 60_000,
        filePath = "/storage/emulated/0/Music/$id.mp3",
        mimeType = "audio/mpeg",
        dateAdded = id,
        dateModified = id,
        track = 0,
        year = 0,
        lyricsState = LyricsState.NONE,
        customPosition = customPosition,
    )

    private fun titles(sort: SongSort, vararg input: String): List<String> =
        input.mapIndexed { i, t -> song(i.toLong(), t) }.sortedWith(sort).map(Song::title)

    @Test fun `accented initials sort beside their base letter, not after Z`() {
        val sorted = titles(
            SongSort(SortMode.TITLE, ascending = true),
            "Zeytin", "Çilek", "Dut", "Şeftali", "Armut", "Özlem", "Üzüm",
        )

        assertEquals(listOf("Armut", "Çilek", "Dut", "Özlem", "Şeftali", "Üzüm", "Zeytin"), sorted)
    }

    @Test fun `title order ignores case`() {
        val sorted = titles(SongSort(SortMode.TITLE, ascending = true), "banana", "Apple", "cherry")

        assertEquals(listOf("Apple", "banana", "cherry"), sorted)
    }

    @Test fun `descending reverses the text order`() {
        val sorted = titles(SongSort(SortMode.TITLE, ascending = false), "Armut", "Çilek", "Zeytin")

        assertEquals(listOf("Zeytin", "Çilek", "Armut"), sorted)
    }

    @Test fun `custom order places positioned songs first and the rest by title`() {
        val songs = listOf(
            song(1, "Zeytin"),
            song(2, "Çilek"),
            song(3, "Dut", customPosition = 1),
            song(4, "Armut", customPosition = 0),
        )

        val sorted = songs.sortedWith(SongSort(SortMode.CUSTOM, ascending = false)).map(Song::title)

        assertEquals(listOf("Armut", "Dut", "Çilek", "Zeytin"), sorted)
    }
}
