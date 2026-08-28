package com.verse.music.data.repository

import com.verse.music.domain.model.Song
import java.io.File


object VersionLrcMatcher {
    private val versionWords = Regex(
        "(?:remaster(?:ed)?|live|acoustic|instrumental|radio edit|extended|mono|stereo|version)",
        RegexOption.IGNORE_CASE,
    )

    fun find(song: Song): File? {
        if (song.filePath.startsWith("content:")) return null
        val audio = File(song.filePath)
        val directory = audio.parentFile?.takeIf(File::isDirectory) ?: return null
        val version = versionWords.find(audio.nameWithoutExtension)?.value ?: return null
        val titleStem = normalized(song.title.replace(versionWords, ""))
        return directory.listFiles { file -> file.isFile && file.extension.equals("lrc", true) }
            ?.asSequence()
            ?.filterNot { it.absolutePath == MusicRepositoryImpl.lrcPathFor(song.filePath) }
            ?.firstOrNull { candidate ->
                val name = candidate.nameWithoutExtension
                normalized(name.replace(versionWords, "")) == titleStem &&
                    name.contains(version, ignoreCase = true)
            }
    }

    private fun normalized(value: String): String = value.lowercase()
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
}
