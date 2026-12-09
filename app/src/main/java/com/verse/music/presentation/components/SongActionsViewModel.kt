package com.verse.music.presentation.components

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.provider.MediaStore
import androidx.core.graphics.scale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.verse.music.data.local.SettingsStore
import com.verse.music.data.local.AudioTechInfo
import com.verse.music.data.local.LyricsTextDecoder
import com.verse.music.data.local.TagEdit
import com.verse.music.data.local.TagReader
import com.verse.music.data.local.TagWriteResult
import com.verse.music.data.local.TagWriter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import com.verse.music.domain.model.Playlist
import com.verse.music.domain.model.Song
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.domain.repository.PlaylistRepository
import com.verse.music.domain.repository.StatsRepository
import com.verse.music.playback.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject





@HiltViewModel
class SongActionsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playerConnection: PlayerConnection,
    private val playlists: PlaylistRepository,
    private val stats: StatsRepository,
    private val settings: SettingsStore,
    private val music: MusicRepository,
    private val tagWriter: TagWriter,
    private val tagReader: TagReader,
) : ViewModel() {

    val allPlaylists: StateFlow<List<Playlist>> = playlists.playlists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = stats.favoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun playNext(song: Song) = playerConnection.playNext(listOf(song))

    fun addToQueue(song: Song) = playerConnection.addToQueue(listOf(song))

    fun toggleFavorite(song: Song) {
        viewModelScope.launch { stats.toggleFavorite(song.id) }
    }

    fun addToPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch { playlists.addSongs(playlistId, listOf(song.id)) }
    }

    fun createPlaylistAndAdd(name: String, song: Song) {
        viewModelScope.launch {
            val id = playlists.create(name)
            playlists.addSongs(id, listOf(song.id))
        }
    }


    fun addToBlacklist(song: Song) {
        viewModelScope.launch {
            settings.addToBlacklist(song.filePath)
            music.rescan()
        }
    }







    fun deleteFromDevice(
        song: Song,
        onNeedsSystemConfirm: (IntentSender) -> Unit,
        onCompleted: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val uri = ContentUris.withAppendedId(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                song.id,
            )
            if (Build.VERSION.SDK_INT >= 30) {
                val request =
                    MediaStore.createTrashRequest(context.contentResolver, listOf(uri), true)
                withContext(Dispatchers.Main) { onNeedsSystemConfirm(request.intentSender) }
                return@launch
            }
            try {
                context.contentResolver.delete(uri, null, null)
                music.rescan()
                withContext(Dispatchers.Main) { onCompleted(true) }
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT == 29 && e is RecoverableSecurityException) {
                    val sender = e.userAction.actionIntent.intentSender
                    withContext(Dispatchers.Main) { onNeedsSystemConfirm(sender) }
                } else {
                    withContext(Dispatchers.Main) { onCompleted(false) }
                }
            }
        }
    }


    fun onDeleteConfirmed() {
        viewModelScope.launch { music.rescan() }
    }



    private var pendingTagEdit: Pair<Song, TagEdit>? = null





    suspend fun prepareArtwork(uri: android.net.Uri): File? = withContext(Dispatchers.IO) {
        runCatching {
            val source = context.contentResolver.openInputStream(uri)?.use { input ->
                android.graphics.BitmapFactory.decodeStream(input)
            } ?: return@runCatching null
            val maxSide = maxOf(source.width, source.height)
            val scaled = if (maxSide > ARTWORK_MAX_PX) {
                val ratio = ARTWORK_MAX_PX.toFloat() / maxSide
                source.scale(
                    (source.width * ratio).toInt().coerceAtLeast(1),
                    (source.height * ratio).toInt().coerceAtLeast(1),
                )
            } else {
                source
            }



            context.cacheDir.listFiles { f -> f.name.startsWith("tag_artwork_") }
                ?.forEach { it.delete() }
            val out = File(context.cacheDir, "tag_artwork_${System.currentTimeMillis()}.jpg")
            out.outputStream().use { stream ->
                scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, stream)
            }
            if (scaled !== source) source.recycle()
            scaled.recycle()
            out
        }.getOrNull()
    }





    fun saveTags(
        song: Song,
        edit: TagEdit,
        onNeedsSystemConfirm: (IntentSender) -> Unit,
        onDone: (Boolean) -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val writable = java.io.File(song.filePath).canWrite()
            if (!song.isMediaStoreAudio && !writable) {
                withContext(Dispatchers.Main) { onDone(false) }
                return@launch
            }
            if (Build.VERSION.SDK_INT >= 30 && !writable) {
                pendingTagEdit = song to edit
                val uri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    song.id,
                )
                val request = MediaStore.createWriteRequest(context.contentResolver, listOf(uri))
                withContext(Dispatchers.Main) { onNeedsSystemConfirm(request.intentSender) }
                return@launch
            }
            when (val result = performTagWrite(song, edit)) {


                is TagWriteResult.NeedsAccess -> {
                    pendingTagEdit = song to edit
                    withContext(Dispatchers.Main) { onNeedsSystemConfirm(result.intentSender) }
                }
                else -> withContext(Dispatchers.Main) { onDone(result == TagWriteResult.Ok) }
            }
        }
    }


    fun onWriteAccessGranted(onDone: (Boolean) -> Unit) {
        val (song, edit) = pendingTagEdit ?: return
        pendingTagEdit = null
        viewModelScope.launch(Dispatchers.IO) {
            val ok = performTagWrite(song, edit) == TagWriteResult.Ok
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    private suspend fun performTagWrite(song: Song, edit: TagEdit): TagWriteResult {
        val result = tagWriter.write(song.filePath, song.mediaUri, edit)
        if (result == TagWriteResult.Ok) {



            kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                android.media.MediaScannerConnection.scanFile(
                    context,
                    arrayOf(song.filePath),
                    null,
                ) { _, _ -> if (cont.isActive) cont.resume(Unit) {} }
            }
            music.rescan()
        }
        return result
    }







    fun importLyricsFile(song: Song, uri: android.net.Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    LyricsTextDecoder.decode(input.readBytes())
                }
            }.getOrNull()
            val ok = !text.isNullOrBlank() && music.importLyrics(song.id, text)
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }







    fun setAsRingtone(song: Song, onDone: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = runCatching {
                val uri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    song.id,
                )
                android.media.RingtoneManager.setActualDefaultRingtoneUri(
                    context,
                    android.media.RingtoneManager.TYPE_RINGTONE,
                    uri,
                )
                true
            }.getOrDefault(false)
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    fun canWriteSettings(): Boolean = android.provider.Settings.System.canWrite(context)



    suspend fun audioInfo(song: Song): AudioTechInfo? = withContext(Dispatchers.IO) {
        tagReader.readAudioInfo(song.filePath)
    }

    private companion object {
        const val ARTWORK_MAX_PX = 1024
    }
}
