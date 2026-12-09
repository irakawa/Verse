package com.verse.music.domain.model

import androidx.compose.runtime.Immutable
import java.text.Collator

enum class SortMode { TITLE, ARTIST, ALBUM, DURATION, DATE_ADDED, DATE_MODIFIED, CUSTOM }

@Immutable
data class SongSort(val mode: SortMode, val ascending: Boolean) {
    companion object {
        val DEFAULT = SongSort(SortMode.TITLE, ascending = true)
    }
}






/**
 * Locale-aware, case-insensitive text order. Code-point order placed names starting with an
 * accented letter after Z, while the alphabet index folds them onto their base letter.
 * Collator is not thread-safe, so every sort takes its own instance.
 */
fun textCollator(): Collator = Collator.getInstance().apply { strength = Collator.SECONDARY }

fun List<Song>.sortedWith(sort: SongSort): List<Song> {
    val text = textCollator()
    val comparator: Comparator<Song> = when (sort.mode) {
        SortMode.TITLE -> compareBy(text) { it.title }
        SortMode.ARTIST -> compareBy(text, Song::artist)
            .thenBy(text) { it.title }
        SortMode.ALBUM -> compareBy(text, Song::album)
            .thenBy(Song::track)
        SortMode.DURATION -> compareBy(Song::durationMs)
        SortMode.DATE_ADDED -> compareBy(Song::dateAdded)
        SortMode.DATE_MODIFIED -> compareBy(Song::dateModified)
        SortMode.CUSTOM -> compareBy<Song> { it.customPosition ?: Int.MAX_VALUE }
            .thenBy(text) { it.title }
    }
    val sorted = sortedWith(comparator)
    return if (sort.ascending || sort.mode == SortMode.CUSTOM) sorted else sorted.asReversed()
}
