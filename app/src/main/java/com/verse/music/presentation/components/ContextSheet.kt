package com.verse.music.presentation.components

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.core.util.formatDuration
import com.verse.music.data.local.AudioTechInfo
import com.verse.music.data.local.MediaScanner
import com.verse.music.data.local.TagEdit
import com.verse.music.domain.model.Song
import com.verse.music.presentation.theme.VerseColors
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date


data class ExtraContextAction(
    val labelRes: Int,
    val icon: ImageVector,
    val onClick: () -> Unit,
)





@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongContextSheet(
    song: Song,
    onDismiss: () -> Unit,
    onPlay: (() -> Unit)? = null,
    onGotoAlbum: ((Long) -> Unit)? = null,
    onGotoArtist: ((Long) -> Unit)? = null,
    extraAction: ExtraContextAction? = null,
    viewModel: SongActionsViewModel = hiltViewModel(),
) {
    var page by remember { mutableStateOf(ContextPage.ACTIONS) }
    var confirmDelete by remember { mutableStateOf(false) }
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val isFavorite = song.id in favoriteIds


    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onDeleteConfirmed()
            onDismiss()
        }
        onDismiss()
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,






        contentWindowInsets = { WindowInsets(0.dp) },
        containerColor = VerseColors.Surface,
    ) {
        when (page) {
            ContextPage.ACTIONS -> ActionList(
                song = song,
                isFavorite = isFavorite,
                onPlay = onPlay,
                onGotoAlbum = onGotoAlbum,
                onGotoArtist = onGotoArtist,
                extraAction = extraAction,
                viewModel = viewModel,
                onDismiss = onDismiss,
                onPickPlaylist = { page = ContextPage.PLAYLIST_PICKER },
                onShowInfo = { page = ContextPage.INFO },
                onEditTags = { page = ContextPage.EDIT_TAGS },
                onRequestDelete = { confirmDelete = true },
            )
            ContextPage.PLAYLIST_PICKER -> PlaylistPicker(
                song = song,
                viewModel = viewModel,
                onDone = onDismiss,
            )
            ContextPage.INFO -> SongInfo(song = song, viewModel = viewModel)
            ContextPage.EDIT_TAGS -> EditTags(
                song = song,
                viewModel = viewModel,
                onDone = onDismiss,
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_song_title)) },
            text = { Text(stringResource(R.string.delete_song_confirm, song.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false



                        viewModel.deleteFromDevice(
                            song,
                            onNeedsSystemConfirm = { sender ->
                                deleteLauncher.launch(
                                    IntentSenderRequest.Builder(sender).build(),
                                )
                            },
                            onCompleted = { onDismiss() },
                        )
                    },
                ) { Text(stringResource(R.string.delete), color = VerseColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private enum class ContextPage { ACTIONS, PLAYLIST_PICKER, INFO, EDIT_TAGS }

@Composable
private fun ActionList(
    song: Song,
    isFavorite: Boolean,
    onPlay: (() -> Unit)?,
    onGotoAlbum: ((Long) -> Unit)?,
    onGotoArtist: ((Long) -> Unit)?,
    extraAction: ExtraContextAction?,
    viewModel: SongActionsViewModel,
    onDismiss: () -> Unit,
    onPickPlaylist: () -> Unit,
    onShowInfo: () -> Unit,
    onEditTags: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Column(Modifier.navigationBarsPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            ArtworkImage(
                uri = song.artworkUri,
                contentDescription = null,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(44.dp),
            )
            Column(Modifier.padding(start = 12.dp)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider(color = VerseColors.SurfaceHigh)

        if (onPlay != null) {
            SheetAction(Icons.Rounded.PlayArrow, stringResource(R.string.action_play)) {
                onPlay(); onDismiss()
            }
        }
        SheetAction(Icons.Rounded.SkipNext, stringResource(R.string.action_play_next)) {
            viewModel.playNext(song); onDismiss()
        }
        SheetAction(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.action_add_queue)) {
            viewModel.addToQueue(song); onDismiss()
        }
        SheetAction(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.action_add_playlist), onClick = onPickPlaylist)
        SheetAction(
            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            label = stringResource(if (isFavorite) R.string.action_unfavorite else R.string.action_favorite),
        ) {
            viewModel.toggleFavorite(song); onDismiss()
        }
        if (extraAction != null) {
            SheetAction(extraAction.icon, stringResource(extraAction.labelRes)) {
                extraAction.onClick(); onDismiss()
            }
        }
        if (onGotoAlbum != null) {
            SheetAction(Icons.Rounded.Album, stringResource(R.string.action_goto_album)) {
                onDismiss(); onGotoAlbum(song.albumId)
            }
        }
        if (onGotoArtist != null) {
            SheetAction(Icons.Rounded.Person, stringResource(R.string.action_goto_artist)) {
                onDismiss(); onGotoArtist(song.artistId)
            }
        }
        if (song.isMediaStoreAudio) run {

            val context = LocalContext.current
            val ringtoneDoneMsg = stringResource(R.string.ringtone_done)
            val ringtoneFailedMsg = stringResource(R.string.ringtone_failed)
            val ringtonePermissionMsg = stringResource(R.string.ringtone_permission_hint)
            SheetAction(Icons.Rounded.RingVolume, stringResource(R.string.action_set_ringtone)) {
                if (viewModel.canWriteSettings()) {
                    viewModel.setAsRingtone(song) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) ringtoneDoneMsg else ringtoneFailedMsg,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                    onDismiss()
                } else {
                    Toast.makeText(context, ringtonePermissionMsg, Toast.LENGTH_LONG).show()
                    context.startActivity(
                        android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            "package:${context.packageName}".toUri(),
                        ),
                    )
                }
            }
        }
        // The tag writer works on file paths; SAF documents have none.
        if (!song.filePath.startsWith("content:")) {
            SheetAction(Icons.Rounded.Edit, stringResource(R.string.action_edit_tags), onClick = onEditTags)
        }
        run {

            val context = LocalContext.current
            val importedMsg = stringResource(R.string.lyrics_import_done)
            val importFailedMsg = stringResource(R.string.lyrics_import_failed)
            val lrcLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    viewModel.importLyricsFile(song, uri) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) importedMsg else importFailedMsg,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                    onDismiss()
                }
            }
            SheetAction(Icons.Rounded.Lyrics, stringResource(R.string.action_import_lyrics)) {
                lrcLauncher.launch(arrayOf("*/*"))
            }
        }
        SheetAction(Icons.Rounded.Info, stringResource(R.string.action_song_info), onClick = onShowInfo)
        SheetAction(Icons.Rounded.Block, stringResource(R.string.action_blacklist)) {
            viewModel.addToBlacklist(song); onDismiss()
        }
        if (song.isMediaStoreAudio) {
            SheetAction(
                icon = Icons.Rounded.Delete,
                label = stringResource(R.string.action_delete_device),
                tint = VerseColors.Danger,
                onClick = onRequestDelete,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = VerseColors.Steel,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (tint == VerseColors.Danger) VerseColors.Danger else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

@Composable
private fun PlaylistPicker(
    song: Song,
    viewModel: SongActionsViewModel,
    onDone: () -> Unit,
) {
    val playlists by viewModel.allPlaylists.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(Modifier.navigationBarsPadding()) {
        Text(
            text = stringResource(R.string.action_add_playlist),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        SheetAction(Icons.Rounded.Add, stringResource(R.string.playlist_new)) { showCreate = true }
        LazyColumn {
            items(playlists, key = { it.id }) { playlist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.addToPlaylist(playlist.id, song)
                            onDone()
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    CollageArtwork(
                        albumIds = playlist.coverAlbumIds,
                        contentDescription = null,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.size(44.dp),
                    )
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(R.string.songs_count, playlist.songCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(stringResource(R.string.playlist_new)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.playlist_name_hint)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        viewModel.createPlaylistAndAdd(newName, song)
                        showCreate = false
                        onDone()
                    },
                ) { Text(stringResource(R.string.playlist_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}






@Composable
private fun EditTags(
    song: Song,
    viewModel: SongActionsViewModel,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(song.title) }
    // MediaStore's "unknown" marker must not be written into the file as a tag: the field
    // starts empty, and the writer leaves empty fields untouched.
    var artist by remember { mutableStateOf(song.artist.takeUnless { it == MediaScanner.UNKNOWN_MEDIA_VALUE }.orEmpty()) }
    var album by remember { mutableStateOf(song.album.takeUnless { it == MediaScanner.UNKNOWN_MEDIA_VALUE }.orEmpty()) }
    var artworkFile by remember { mutableStateOf<File?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val savedMsg = stringResource(R.string.edit_saved)
    val failedMsg = stringResource(R.string.edit_failed)
    fun finish(ok: Boolean) {
        Toast.makeText(context, if (ok) savedMsg else failedMsg, Toast.LENGTH_SHORT).show()
        onDone()
    }

    val writeAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onWriteAccessGranted(::finish)
        } else {
            saving = false
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch { artworkFile = viewModel.prepareArtwork(uri) }
        }
    }

    Column(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = stringResource(R.string.edit_tags_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 8.dp),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    pickImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }
                .padding(vertical = 8.dp),
        ) {
            if (artworkFile != null) {
                AsyncImage(
                    model = artworkFile,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialTheme.shapes.small),
                )
            } else {
                ArtworkImage(
                    uri = song.artworkUri,
                    contentDescription = null,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.size(56.dp),
                )
            }
            Text(
                text = stringResource(R.string.edit_change_cover),
                style = MaterialTheme.typography.titleMedium,
                color = VerseColors.Brass,
                modifier = Modifier.padding(start = 12.dp),
            )
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.edit_field_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        OutlinedTextField(
            value = artist,
            onValueChange = { artist = it },
            label = { Text(stringResource(R.string.edit_field_artist)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        OutlinedTextField(
            value = album,
            onValueChange = { album = it },
            label = { Text(stringResource(R.string.edit_field_album)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )

        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        ) {
            TextButton(onClick = onDone) { Text(stringResource(R.string.cancel)) }
            TextButton(
                enabled = !saving && title.isNotBlank(),
                onClick = {
                    saving = true
                    viewModel.saveTags(
                        song = song,
                        edit = TagEdit(
                            title = title,
                            artist = artist,
                            album = album,
                            artworkFile = artworkFile,
                        ),
                        onNeedsSystemConfirm = { sender ->
                            writeAccessLauncher.launch(IntentSenderRequest.Builder(sender).build())
                        },
                        onDone = ::finish,
                    )
                },
            ) { Text(stringResource(R.string.edit_save), color = VerseColors.Brass) }
        }
    }
}

@Composable
private fun SongInfo(song: Song, viewModel: SongActionsViewModel) {

    val techInfo by produceState<AudioTechInfo?>(initialValue = null, song.id) {
        value = viewModel.audioInfo(song)
    }
    val stringResource_lossless = stringResource(R.string.info_lossless)
    Column(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 8.dp),
        )
        InfoRow(
            label = stringResource(R.string.info_format),
            value = techInfo?.format?.ifBlank { song.mimeType } ?: song.mimeType.ifBlank { "—" },
        )
        techInfo?.let { info ->
            val quality = buildString {
                if (info.bitrateKbps > 0) append("${info.bitrateKbps} kbps")
                if (info.sampleRateHz > 0) {
                    if (isNotEmpty()) append(" · ")
                    append(String.format(java.util.Locale.US, "%.1f kHz", info.sampleRateHz / 1000f))
                }
                if (info.lossless) {
                    if (isNotEmpty()) append(" · ")
                    append(stringResource_lossless)
                }
            }
            if (quality.isNotBlank()) InfoRow(stringResource(R.string.info_quality), quality)
        }
        InfoRow(stringResource(R.string.info_duration), formatDuration(song.durationMs))
        if (song.year > 0) InfoRow(stringResource(R.string.info_year), song.year.toString())
        InfoRow(
            label = stringResource(R.string.info_date_added),
            value = DateFormat.getDateInstance().format(Date(song.dateAdded * 1000)),
        )
        InfoRow(stringResource(R.string.info_path), song.filePath)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.padding(vertical = 6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 16.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
