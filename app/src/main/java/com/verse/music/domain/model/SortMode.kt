package com.verse.music.domain.model

import androidx.compose.runtime.Immutable

enum class SortMode { TITLE, ARTIST, ALBUM, DURATION, DATE_ADDED, DATE_MODIFIED, CUSTOM }

@Immutable
data class SongSort(val mode: SortMode, val ascending: Boolean) {
    companion object {
        val DEFAULT = SongSort(SortMode.TITLE, ascending = true)
    }
}






fun List<Song>.sortedWith(sort: SongSort): List<Song> {
    val comparator: Comparator<Song> = when (sort.mode) {
        SortMode.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        SortMode.ARTIST -> compareBy(String.CASE_INSENSITIVE_ORDER, Song::artist)
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        SortMode.ALBUM -> compareBy(String.CASE_INSENSITIVE_ORDER, Song::album)
            .thenBy(Song::track)
        SortMode.DURATION -> compareBy(Song::durationMs)
        SortMode.DATE_ADDED -> compareBy(Song::dateAdded)
        SortMode.DATE_MODIFIED -> compareBy(Song::dateModified)
        SortMode.CUSTOM -> compareBy<Song> { it.customPosition ?: Int.MAX_VALUE }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    }
    val sorted = sortedWith(comparator)
    return if (sort.ascending || sort.mode == SortMode.CUSTOM) sorted else sorted.asReversed()
}
