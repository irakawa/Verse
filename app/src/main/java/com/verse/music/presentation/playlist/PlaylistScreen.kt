package com.verse.music.presentation.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.core.util.formatDuration
import com.verse.music.domain.model.Song
import com.verse.music.presentation.components.ArtworkImage
import com.verse.music.presentation.components.BottomChromeSpacer
import com.verse.music.presentation.components.CollageArtwork
import com.verse.music.presentation.components.EmptyState
import com.verse.music.presentation.components.ExtraContextAction
import com.verse.music.presentation.components.SongContextSheet
import com.verse.music.presentation.components.SongRow
import com.verse.music.presentation.theme.VerseColors
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    onBack: () -> Unit,
    viewModel: PlaylistViewModel = hiltViewModel(),
) {
    val name by viewModel.name.collectAsStateWithLifecycle()
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val coverAlbumIds by viewModel.coverAlbumIds.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentMediaId by viewModel.currentMediaId.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()

    var contextSong by remember { mutableStateOf<Song?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showAddSongs by remember { mutableStateOf(false) }
    var renameValue by remember { mutableStateOf("") }


    var localSongs by remember(songs) { mutableStateOf(songs) }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->

        localSongs = localSongs.toMutableList().apply { add(to.index, removeAt(from.index)) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = null)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.add_songs)) },
                    leadingIcon = { Icon(Icons.Rounded.Add, null) },
                    onClick = { menuOpen = false; showAddSongs = true },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_rename)) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                    onClick = {
                        renameValue = name.orEmpty()
                        menuOpen = false
                        showRename = true
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_delete), color = VerseColors.Danger) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = VerseColors.Danger) },
                    onClick = { menuOpen = false; showDelete = true },
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        ) {
            CollageArtwork(
                albumIds = coverAlbumIds,
                contentDescription = null,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.size(180.dp),
            )
            Text(
                text = name.orEmpty(),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                text = stringResource(R.string.songs_count, localSongs.size) +
                    " · " + formatDuration(localSongs.sumOf { it.durationMs }),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(vertical = 12.dp),
            ) {
                Button(
                    onClick = { viewModel.playFrom(localSongs, 0) },
                    enabled = localSongs.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = VerseColors.Brass),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.play_all))
                }
                OutlinedButton(
                    onClick = { viewModel.shuffle(localSongs) },
                    enabled = localSongs.isNotEmpty(),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = VerseColors.Brass)
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.shuffle_all), color = VerseColors.Brass)
                }
            }
        }

        if (localSongs.isEmpty()) {
            EmptyState(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = stringResource(R.string.playlist_empty_title),
                body = stringResource(R.string.playlist_empty_body),
                actionLabel = stringResource(R.string.add_songs),
                onAction = { showAddSongs = true },
            )
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                itemsIndexed(localSongs, key = { _, s -> s.id }, contentType = { _, _ -> "song" }) { index, song ->
                    ReorderableItem(reorderState, key = song.id) { _ ->
                        SongRow(
                            song = song,
                            isCurrent = song.id.toString() == currentMediaId,

isPlaying = isPlaying && song.id.toString() == currentMediaId,
                            isFavorite = song.id in favoriteIds,
                            onClick = { viewModel.playFrom(localSongs, index) },
                            onLongClick = { contextSong = song },
                            trailing = {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = stringResource(R.string.drag_handle),
                                    tint = VerseColors.TextSecondary,
                                    modifier = Modifier.draggableHandle(
                                        onDragStopped = {
                                            viewModel.persistOrder(localSongs.map { it.id })
                                        },
                                    ),
                                )
                            },
                        )
                    }
                }
                item { BottomChromeSpacer() }
            }
        }
    }

    contextSong?.let { song ->
        SongContextSheet(
            song = song,
            onDismiss = { contextSong = null },
            onPlay = {
                viewModel.playFrom(localSongs, localSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0))
            },
            extraAction = ExtraContextAction(
                labelRes = R.string.action_remove_from_playlist,
                icon = Icons.Rounded.PlaylistRemove,
                onClick = { viewModel.removeSong(song.id) },
            ),
        )
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text(stringResource(R.string.playlist_rename)) },
            text = {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    label = { Text(stringResource(R.string.playlist_name_hint)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameValue.isNotBlank(),
                    onClick = {
                        viewModel.rename(renameValue)
                        showRename = false
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.playlist_delete)) },
            text = { Text(stringResource(R.string.playlist_delete_confirm, name.orEmpty())) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDelete = false
                        viewModel.delete()
                        onBack()
                    },
                ) { Text(stringResource(R.string.delete), color = VerseColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (showAddSongs) {
        AddSongsSheet(
            viewModel = viewModel,
            existingIds = localSongs.mapTo(mutableSetOf()) { it.id },
            onDismiss = { showAddSongs = false },
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSongsSheet(
    viewModel: PlaylistViewModel,
    existingIds: Set<Long>,
    onDismiss: () -> Unit,
) {
    val library by viewModel.allSongs.collectAsStateWithLifecycle()
    val selected = remember { mutableStateOf(setOf<Long>()) }
    val candidates = remember(library, existingIds) { library.filter { it.id !in existingIds } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { WindowInsets(0.dp) },
        containerColor = VerseColors.Surface,
    ) {
        Column(Modifier.navigationBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.add_songs),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    enabled = selected.value.isNotEmpty(),
                    onClick = {
                        viewModel.addSongs(selected.value.toList())
                        onDismiss()
                    },
                ) { Text(stringResource(R.string.done), color = VerseColors.Brass) }
            }
            LazyColumn {
                items(candidates, key = { it.id }, contentType = { "pick" }) { song ->
                    val isSelected = song.id in selected.value
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable {
                                selected.value = if (isSelected) {
                                    selected.value - song.id
                                } else {
                                    selected.value + song.id
                                }
                            }
                            .padding(horizontal = 20.dp),
                    ) {
                        ArtworkImage(
                            uri = song.artworkUri,
                            contentDescription = null,
                            shape = MaterialTheme.shapes.extraSmall,
                            modifier = Modifier.size(40.dp),
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) VerseColors.Brass else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (isSelected) VerseColors.Brass else VerseColors.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}
