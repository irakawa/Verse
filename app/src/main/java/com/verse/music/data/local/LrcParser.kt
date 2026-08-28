package com.verse.music.data.local

import com.verse.music.domain.model.LyricsLine








object LrcParser {

    private val TIME_TAG = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET_TAG = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)
    private val WORD_TAG = Regex("""<\d{1,3}:\d{2}(?:[.:]\d{1,3})?>""")





    fun stripTimestamps(text: String): String = buildString(text.length) {
        for (rawLine in text.lineSequence()) {
            val line = rawLine
                .replace(TIME_TAG, "")
                .replace(WORD_TAG, "")
                .trim()
            if (line.isEmpty()) continue

            if (line.startsWith('[') && line.endsWith(']')) continue
            append(line).append('\n')
        }
    }.trim()


    fun looksSynced(text: String): Boolean {
        var count = 0
        for (line in text.lineSequence()) {
            if (TIME_TAG.containsMatchIn(line)) count++
            if (count >= 2) return true
        }
        return false
    }


    fun parse(text: String): List<LyricsLine>? {
        var offsetMs = 0L
        val result = ArrayList<LyricsLine>(128)

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val offsetMatch = OFFSET_TAG.find(line)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                continue
            }

            val tags = TIME_TAG.findAll(line).toList()
            if (tags.isEmpty()) continue

            val content = line
                .substring(tags.last().range.last + 1)
                .replace(WORD_TAG, "")
                .trim()

            for (tag in tags) {
                val minutes = tag.groupValues[1].toLongOrNull() ?: continue
                val seconds = tag.groupValues[2].toLongOrNull() ?: continue
                if (seconds >= 60) continue
                val fraction = tag.groupValues[3]
                val fractionMs = when (fraction.length) {
                    0 -> 0L
                    2 -> fraction.toLong() * 10
                    3 -> fraction.toLong()
                    1 -> fraction.toLong() * 100
                    else -> continue
                }

                val timeMs = (minutes * 60_000 + seconds * 1_000 + fractionMs - offsetMs)
                    .coerceAtLeast(0)
                result += LyricsLine(timeMs = timeMs, text = content)
            }
        }

        if (result.isEmpty()) return null
        result.sortBy { it.timeMs }
        return result
    }
}
