package com.verse.music.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class LyricsLine(
    val timeMs: Long,
    val text: String,
)


@Immutable
sealed interface Lyrics {

    @Immutable
    data class Plain(val text: String) : Lyrics


    @Immutable
    data class Synced(val lines: List<LyricsLine>) : Lyrics {


        fun indexAt(positionMs: Long): Int {
            var lo = 0
            var hi = lines.size - 1
            var result = -1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                if (lines[mid].timeMs <= positionMs) {
                    result = mid
                    lo = mid + 1
                } else {
                    hi = mid - 1
                }
            }
            return result
        }
    }

    data object NotFound : Lyrics
}
