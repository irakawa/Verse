package com.verse.music.data.local

import android.app.RecoverableSecurityException
import android.content.Context
import android.content.IntentSender
import android.os.Build
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.images.AndroidArtwork
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton


data class TagEdit(
    val title: String,
    val artist: String,
    val album: String,

    val artworkFile: File?,
)


sealed interface TagWriteResult {
    data object Ok : TagWriteResult
    data object Fail : TagWriteResult


    data class NeedsAccess(val intentSender: IntentSender) : TagWriteResult
}













@Singleton
class TagWriter @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun write(filePath: String, mediaUri: String, edit: TagEdit): TagWriteResult = try {
        val src = File(filePath)
        when {
            !src.canRead() -> TagWriteResult.Fail

            Build.VERSION.SDK_INT < 30 && src.canWrite() -> {
                applyEdit(src, edit)
                TagWriteResult.Ok
            }
            else -> writeViaCacheCopy(src, mediaUri, edit)
        }
    } catch (e: SecurityException) {
        if (Build.VERSION.SDK_INT == 29 && e is RecoverableSecurityException) {
            TagWriteResult.NeedsAccess(e.userAction.actionIntent.intentSender)
        } else {
            TagWriteResult.Fail
        }
    } catch (t: Throwable) {
        TagWriteResult.Fail
    }

    private fun writeViaCacheCopy(src: File, mediaUri: String, edit: TagEdit): TagWriteResult {
        val work = File(context.cacheDir, "tagwrite_${src.name}")
        return try {
            src.copyTo(work, overwrite = true)
            applyEdit(work, edit)

            val out = context.contentResolver.openOutputStream(mediaUri.toUri(), "rwt")
                ?: return TagWriteResult.Fail
            out.use { o -> work.inputStream().use { it.copyTo(o) } }
            TagWriteResult.Ok
        } finally {
            work.delete()
        }
    }

    private fun applyEdit(file: File, edit: TagEdit) {
        val audio = AudioFileIO.read(file)
        val tag = audio.tagOrCreateAndSetDefault
        if (edit.title.isNotBlank()) tag.setField(FieldKey.TITLE, edit.title.trim())
        if (edit.artist.isNotBlank()) tag.setField(FieldKey.ARTIST, edit.artist.trim())
        if (edit.album.isNotBlank()) tag.setField(FieldKey.ALBUM, edit.album.trim())
        edit.artworkFile?.let { art ->
            tag.deleteArtworkField()
            tag.setField(AndroidArtwork.createArtworkFromFile(art))
        }
        audio.commit()
    }
}
