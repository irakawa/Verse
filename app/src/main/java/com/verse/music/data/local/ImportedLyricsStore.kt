package com.verse.music.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton









@Singleton
class ImportedLyricsStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val dir = File(context.filesDir, "lyrics")

    fun read(songId: Long): String? {
        val file = File(dir, "$songId.lrc")
        if (!file.canRead()) return null
        return runCatching { file.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun write(songId: Long, text: String): Boolean = runCatching {
        dir.mkdirs()
        File(dir, "$songId.lrc").writeText(text)
        true
    }.getOrDefault(false)


    fun prune(keepIds: Set<Long>) {
        runCatching {
            dir.listFiles()?.forEach { file ->
                val id = file.nameWithoutExtension.toLongOrNull()
                if (id == null || id !in keepIds) file.delete()
            }
        }
    }
}
