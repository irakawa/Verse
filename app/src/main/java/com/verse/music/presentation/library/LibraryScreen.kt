package com.verse.music.presentation.library

import android.app.Activity
import android.content.IntentSender
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.core.util.formatDuration
import com.verse.music.domain.model.Album
import com.verse.music.domain.model.Artist
import com.verse.music.domain.model.Playlist
import com.verse.music.domain.model.SmartListType
import com.verse.music.domain.model.Song
import com.verse.music.domain.model.SongSort
import com.verse.music.domain.model.SortMode
import com.verse.music.presentation.components.ALPHABET_INDEX
import com.verse.music.presentation.components.AlphabetScrollBar
import com.verse.music.presentation.components.ArtworkImage
import com.verse.music.presentation.components.indexLetterOf
import com.verse.music.presentation.components.BottomChromeSpacer
import com.verse.music.presentation.components.LocalBottomChromeInset
import com.verse.music.presentation.components.CollageArtwork
import com.verse.music.presentation.components.EmptyState
import com.verse.music.presentation.components.RevealItem
import com.verse.music.presentation.components.SongContextSheet
import com.verse.music.presentation.components.SongRow
import com.verse.music.presentation.smart.icon
import com.verse.music.presentation.smart.titleRes
import com.verse.music.presentation.theme.VerseColors
import com.verse.music.presentation.theme.labelRes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.material3.AlertDialog

private enum class LibraryTab(val labelRes: Int) {
    SONGS(R.string.tab_songs),
    ALBUMS(R.string.tab_albums),
    ARTISTS(R.string.tab_artists),
    GENRES(R.string.tab_genres),
    FOLDERS(R.string.tab_folders),
    PLAYLISTS(R.string.tab_playlists),
}

@Composable
fun LibraryScreen(
    onGotoAlbum: (Long) -> Unit,
    onGotoArtist: (Long) -> Unit,
    onGotoPlaylist: (Long) -> Unit,
    onGotoFavorites: () -> Unit,
    onGotoSmart: (SmartListType) -> Unit,
    onGotoFolder: (String) -> Unit,
    onGotoGenre: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    var tab by rememberSaveable { mutableStateOf(LibraryTab.SONGS) }
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    var contextSong by remember { mutableStateOf<Song?>(null) }


    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val selectionMode = selection.isNotEmpty()
    BackHandler(enabled = selectionMode) { viewModel.clearSelection() }
    LaunchedEffect(tab) { viewModel.clearSelection() }
    var showBulkPlaylist by remember { mutableStateOf(false) }
    var confirmTrash by remember { mutableStateOf(false) }


    val relaunchTrash = remember { mutableStateOf<((IntentSender) -> Unit)?>(null) }
    val trashLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onTrashConfirmed { sender -> relaunchTrash.value?.invoke(sender) }
        }
    }
    relaunchTrash.value = { sender ->
        trashLauncher.launch(IntentSenderRequest.Builder(sender).build())
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {

        if (selectionMode) {
            SelectionTopBar(
                count = selection.size,
                onClose = viewModel::clearSelection,
                onSelectAll = viewModel::selectAll,
                onAddToPlaylist = { showBulkPlaylist = true },
                onQueue = viewModel::queueSelected,
                onPlayNext = viewModel::playNextSelected,
                onBlacklist = viewModel::blacklistSelected,
                onDelete = { confirmTrash = true },
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 20.dp, end = 4.dp, top = 24.dp, bottom = 8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    val today = remember {
                        SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date())
                    }
                    Text(
                        text = stringResource(VerseColors.scene.labelRes()) + "  ·  " + today,
                        style = MaterialTheme.typography.labelMedium,
                        color = VerseColors.Brass,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.music_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                if (isScanning) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = VerseColors.Brass,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }


        ScrollableTabRow(
            selectedTabIndex = tab.ordinal,
            containerColor = Color.Transparent,
            contentColor = VerseColors.Brass,
            edgePadding = 8.dp,
            divider = {},
            indicator = { positions ->
                Box(
                    Modifier
                        .tabIndicatorOffset(positions[tab.ordinal])
                        .padding(horizontal = 26.dp)
                        .height(3.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(VerseColors.Brass),
                )
            },
        ) {
            LibraryTab.entries.forEach { entry ->
                Tab(
                    selected = tab == entry,
                    onClick = { tab = entry },
                    text = {
                        Text(
                            text = stringResource(entry.labelRes),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (tab == entry) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                VerseColors.TextSecondary
                            },
                        )
                    },
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        when (tab) {
            LibraryTab.SONGS -> SongsTab(
                viewModel = viewModel,
                isScanning = isScanning,
                onLongPress = { contextSong = it },
            )
            LibraryTab.ALBUMS -> AlbumsTab(viewModel, onGotoAlbum)
            LibraryTab.ARTISTS -> ArtistsTab(viewModel, onGotoArtist)
            LibraryTab.GENRES -> GenresTab(viewModel, onGotoGenre)
            LibraryTab.FOLDERS -> FoldersTab(viewModel, onGotoFolder)
            LibraryTab.PLAYLISTS -> PlaylistsTab(viewModel, onGotoPlaylist, onGotoFavorites, onGotoSmart)
        }
    }

    if (confirmTrash) {
        AlertDialog(
            onDismissRequest = { confirmTrash = false },
            title = { Text(stringResource(R.string.bulk_trash_title)) },
            text = { Text(stringResource(R.string.bulk_trash_body, selection.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmTrash = false
                        viewModel.trashSelected { sender ->
                            trashLauncher.launch(IntentSenderRequest.Builder(sender).build())
                        }
                    },
                ) { Text(stringResource(R.string.delete), color = VerseColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmTrash = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showBulkPlaylist) {
        BulkPlaylistSheet(
            viewModel = viewModel,
            onDismiss = { showBulkPlaylist = false },
        )
    }

    contextSong?.let { song ->
        SongContextSheet(
            song = song,
            onDismiss = { contextSong = null },
            onPlay = {
                val songs = viewModel.songs.value
                viewModel.playFrom(songs, songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0))
            },
            onGotoAlbum = onGotoAlbum,
            onGotoArtist = onGotoArtist,
        )
    }

}

// ---- Songs ----

@Composable
private fun SongsTab(
    viewModel: LibraryViewModel,
    isScanning: Boolean,
    onLongPress: (Song) -> Unit,
) {



    val library by viewModel.library.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentMediaId by viewModel.currentMediaId.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()

    val snapshot = library ?: return
    val songs = snapshot.songs
    val sort = snapshot.sort

    Column(Modifier.fillMaxSize()) {

        RevealItem(index = 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = songs.isNotEmpty()) { viewModel.playFrom(songs, 0) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(VerseColors.Brass),
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.play_all_label),
                        tint = VerseColors.OnBrass,
                    )
                }
                Text(
                    text = stringResource(R.string.play_all_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 12.dp),
                )
                Text(
                    text = stringResource(R.string.songs_count, songs.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { viewModel.shuffleAll(songs) }) {
                    Icon(Icons.Rounded.Shuffle, stringResource(R.string.shuffle_all), tint = VerseColors.Steel)
                }
                SortMenu(sort = sort, onSortChange = viewModel::setSort)
            }
        }

        when {
            songs.isEmpty() && !isScanning -> EmptyState(
                icon = Icons.Rounded.LibraryMusic,
                title = stringResource(R.string.empty_library_title),
                body = stringResource(R.string.empty_library_body),
            )
            sort.mode == SortMode.CUSTOM -> ReorderableSongList(
                songs = songs,
                currentMediaId = currentMediaId,
                isPlaying = isPlaying,
                favoriteIds = favoriteIds,
                onPlay = viewModel::playFrom,
                onLongPress = onLongPress,
                onPersist = viewModel::persistCustomOrder,
            )
            else -> {
                val listState = rememberLazyListState()
                val scope = rememberCoroutineScope()
                val inSelection = selection.isNotEmpty()

                val alphabetEnabled = sort.mode == SortMode.TITLE ||
                    sort.mode == SortMode.ARTIST || sort.mode == SortMode.ALBUM
                val letterIndex = remember(songs, sort) {
                    if (!alphabetEnabled) {
                        emptyMap()
                    } else {
                        buildMap {
                            songs.forEachIndexed { index, song ->
                                val key = when (sort.mode) {
                                    SortMode.ARTIST -> song.artist
                                    SortMode.ALBUM -> song.album
                                    else -> song.title
                                }
                                putIfAbsent(indexLetterOf(key), index)
                            }
                        }
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(songs, key = { _, s -> s.id }, contentType = { _, _ -> "song" }) { index, song ->

                            RevealItem(index = index + 1, enabled = index < 9) {
                                SongRow(
                                    song = song,
                                    isCurrent = song.id.toString() == currentMediaId,

                                    isPlaying = isPlaying && song.id.toString() == currentMediaId,
                                    isFavorite = song.id in favoriteIds,
                                    selected = song.id in selection,

                                    onClick = {
                                        if (inSelection) {
                                            viewModel.toggleSelected(song.id)
                                        } else {
                                            viewModel.playFrom(songs, index)
                                        }
                                    },
                                    onLongClick = { viewModel.toggleSelected(song.id) },
                                    trailing = {

                                        IconButton(onClick = { onLongPress(song) }) {
                                            Icon(
                                                Icons.Rounded.MoreVert,
                                                contentDescription = stringResource(R.string.more_options),
                                                tint = VerseColors.TextSecondary,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                        item { BottomChromeSpacer() }
                    }
                    if (alphabetEnabled && !inSelection && songs.size > 30) {
                        AlphabetScrollBar(


                            letters = if (sort.ascending) {
                                ALPHABET_INDEX
                            } else {
                                ALPHABET_INDEX.reversed()
                            },
                            onLetterSelected = { letter ->


                                val start = ALPHABET_INDEX.indexOf(letter)
                                val forward = if (sort.ascending) {
                                    start until ALPHABET_INDEX.length
                                } else {
                                    start downTo 0
                                }
                                val backward = if (sort.ascending) {
                                    start downTo 0
                                } else {
                                    start until ALPHABET_INDEX.length
                                }
                                val target = forward
                                    .firstNotNullOfOrNull { letterIndex[ALPHABET_INDEX[it]] }
                                    ?: backward
                                        .firstNotNullOfOrNull { letterIndex[ALPHABET_INDEX[it]] }
                                if (target != null) {
                                    scope.launch { listState.scrollToItem(target) }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun ReorderableSongList(
    songs: List<Song>,
    currentMediaId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<Long>,
    onPlay: (List<Song>, Int) -> Unit,
    onLongPress: (Song) -> Unit,
    onPersist: (List<Long>) -> Unit,
) {


    var localSongs by remember(songs) { mutableStateOf(songs) }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        localSongs = localSongs.toMutableList().apply { add(to.index, removeAt(from.index)) }
    }

    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(localSongs, key = { _, s -> s.id }, contentType = { _, _ -> "song" }) { index, song ->
            ReorderableItem(reorderState, key = song.id) { isDragging ->
                SongRow(
                    song = song,
                    isCurrent = song.id.toString() == currentMediaId,

                    isPlaying = isPlaying && song.id.toString() == currentMediaId,
                    isFavorite = song.id in favoriteIds,
                    onClick = { onPlay(localSongs, index) },
                    onLongClick = { onLongPress(song) },
                    modifier = if (isDragging) {
                        Modifier.clip(MaterialTheme.shapes.medium)
                    } else {
                        Modifier
                    },
                    trailing = {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = stringResource(R.string.drag_handle),
                            tint = VerseColors.TextSecondary,
                            modifier = Modifier.draggableHandle(
                                onDragStopped = { onPersist(localSongs.map { it.id }) },
                            ),
                        )
                    },
                )
            }
        }
    }
}





@Composable
private fun SelectionTopBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onBlacklist: () -> Unit,
    onDelete: () -> Unit,
) {
    var overflowOpen by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 20.dp, bottom = 4.dp),
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
        }
        Text(
            text = stringResource(R.string.selection_count, count),
            style = MaterialTheme.typography.titleMedium,
            color = VerseColors.Brass,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onAddToPlaylist) {
            Icon(
                Icons.AutoMirrored.Rounded.PlaylistAdd,
                contentDescription = stringResource(R.string.action_add_playlist),
                tint = VerseColors.Steel,
            )
        }
        IconButton(onClick = onQueue) {
            Icon(
                Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = stringResource(R.string.action_add_queue),
                tint = VerseColors.Steel,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.delete),
                tint = VerseColors.Danger,
            )
        }
        Box {
            IconButton(onClick = { overflowOpen = true }) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    tint = VerseColors.Steel,
                )
            }
            DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.select_all)) },
                    leadingIcon = { Icon(Icons.Rounded.SelectAll, null, tint = VerseColors.Steel) },
                    onClick = { overflowOpen = false; onSelectAll() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_play_next)) },
                    leadingIcon = { Icon(Icons.Rounded.SkipNext, null, tint = VerseColors.Steel) },
                    onClick = { overflowOpen = false; onPlayNext() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_blacklist)) },
                    leadingIcon = { Icon(Icons.Rounded.Block, null, tint = VerseColors.Steel) },
                    onClick = { overflowOpen = false; onBlacklist() },
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BulkPlaylistSheet(
    viewModel: LibraryViewModel,
    onDismiss: () -> Unit,
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,

        contentWindowInsets = { WindowInsets(0.dp) },
        containerColor = VerseColors.Surface,
    ) {
        Column(Modifier.navigationBarsPadding()) {
            Text(
                text = stringResource(R.string.action_add_playlist),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCreate = true }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = VerseColors.Brass)
                Text(
                    text = stringResource(R.string.playlist_new),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp),
                )
            }

            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.addSelectedToPlaylist(playlist.id)
                                onDismiss()
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        CollageArtwork(
                            albumIds = playlist.coverAlbumIds,
                            contentDescription = null,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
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
                        viewModel.createPlaylistWithSelected(newName)
                        showCreate = false
                        onDismiss()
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
private fun SortMenu(sort: SongSort, onSortChange: (SongSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(
                Icons.Rounded.SwapVert,
                contentDescription = stringResource(R.string.sort_title),
                tint = VerseColors.Steel,
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(mode.labelRes()),
                            color = if (mode == sort.mode) VerseColors.Brass else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    onClick = {
                        onSortChange(SongSort(mode, ascending = sort.ascending))
                        open = false
                    },
                )
            }
            if (sort.mode != SortMode.CUSTOM) {
                HorizontalDivider(color = VerseColors.SurfaceHigh)
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (sort.ascending) R.string.sort_direction_desc else R.string.sort_direction_asc,
                            ),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (sort.ascending) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = VerseColors.Steel,
                        )
                    },
                    onClick = {
                        onSortChange(sort.copy(ascending = !sort.ascending))
                        open = false
                    },
                )
            }
        }
    }
}

private fun SortMode.labelRes(): Int = when (this) {
    SortMode.TITLE -> R.string.sort_by_title
    SortMode.ARTIST -> R.string.sort_by_artist
    SortMode.ALBUM -> R.string.sort_by_album
    SortMode.DURATION -> R.string.sort_by_duration
    SortMode.DATE_ADDED -> R.string.sort_by_date_added
    SortMode.DATE_MODIFIED -> R.string.sort_by_date_modified
    SortMode.CUSTOM -> R.string.sort_custom
}

// ---- Albums ----

@Composable
private fun AlbumsTab(viewModel: LibraryViewModel, onGotoAlbum: (Long) -> Unit) {
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    if (albums.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.LibraryMusic,
            title = stringResource(R.string.empty_library_title),
            body = stringResource(R.string.empty_library_body),
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(156.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = LocalBottomChromeInset.current + 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(albums, key = { _, a -> a.id }) { index, album ->
            RevealItem(index = index, enabled = index < 8) {
                Column(Modifier.clickable { onGotoAlbum(album.id) }) {
                    ArtworkImage(
                        uri = album.artworkUri,
                        contentDescription = album.title,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        text = album.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}



@Composable
private fun ArtistsTab(viewModel: LibraryViewModel, onGotoArtist: (Long) -> Unit) {
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    if (artists.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.LibraryMusic,
            title = stringResource(R.string.empty_library_title),
            body = stringResource(R.string.empty_library_body),
        )
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(artists, key = Artist::id, contentType = { "artist" }) { artist ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clickable { onGotoArtist(artist.id) }
                    .padding(horizontal = 16.dp),
            ) {
                ArtworkImage(
                    uri = artist.artworkUri,
                    contentDescription = null,
                    shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier.size(48.dp),
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text(artist.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.songs_count, artist.songCount) +
                            " · " + stringResource(R.string.albums_count, artist.albumCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item { BottomChromeSpacer() }
    }
}


// ---- Genres (G2) ----

@Composable
private fun GenresTab(viewModel: LibraryViewModel, onGotoGenre: (String) -> Unit) {
    val songs by viewModel.songs.collectAsStateWithLifecycle()

    val genres = remember(songs) {
        songs.groupBy { it.genre }
            .map { (genre, list) -> GenreRowData(genre, list.size) }
            .sortedWith(compareBy({ it.name == null }, { it.name?.lowercase() }))
    }
    if (genres.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.LibraryMusic,
            title = stringResource(R.string.empty_library_title),
            body = stringResource(R.string.empty_library_body),
        )
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(genres, key = { it.name ?: GENRE_NONE }, contentType = { "genre" }) { genre ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clickable { onGotoGenre(genre.name ?: GENRE_NONE) }
                    .padding(horizontal = 16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(VerseColors.SurfaceHigh),
                ) {
                    Icon(Icons.Rounded.Category, contentDescription = null, tint = VerseColors.Steel)
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        text = genre.name ?: stringResource(R.string.genre_none),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.songs_count, genre.songCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item { BottomChromeSpacer() }
    }
}

private data class GenreRowData(val name: String?, val songCount: Int)

// ---- Folders (F4) ----

@Composable
private fun FoldersTab(viewModel: LibraryViewModel, onGotoFolder: (String) -> Unit) {
    val songs by viewModel.songs.collectAsStateWithLifecycle()

    val folders = remember(songs) {
        songs.groupBy { it.filePath.substringBeforeLast('/', missingDelimiterValue = "/") }
            .map { (path, list) -> FolderRowData(path, path.substringAfterLast('/'), list.size) }
            .sortedBy { it.name.lowercase() }
    }
    if (folders.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.LibraryMusic,
            title = stringResource(R.string.empty_library_title),
            body = stringResource(R.string.empty_library_body),
        )
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(folders, key = FolderRowData::path, contentType = { "folder" }) { folder ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clickable { onGotoFolder(folder.path) }
                    .padding(horizontal = 16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(VerseColors.SurfaceHigh),
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = VerseColors.Steel)
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        text = folder.name.ifBlank { folder.path },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.songs_count, folder.songCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item { BottomChromeSpacer() }
    }
}

private data class FolderRowData(val path: String, val name: String, val songCount: Int)



@Composable
private fun PlaylistsTab(
    viewModel: LibraryViewModel,
    onGotoPlaylist: (Long) -> Unit,
    onGotoFavorites: () -> Unit,
    onGotoSmart: (SmartListType) -> Unit,
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize()) {
        item(contentType = "action") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCreate = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(VerseColors.SurfaceHigh),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = VerseColors.Brass)
                }
                Text(
                    text = stringResource(R.string.playlist_new),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
        item(contentType = "action") {


            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clickable(onClick = onGotoFavorites)
                    .padding(horizontal = 16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(VerseColors.SurfaceHigh),
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = VerseColors.Rose)
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        text = stringResource(R.string.home_favorites),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.songs_count, favoriteIds.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        items(SmartListType.entries, key = { it.name }, contentType = { "smart" }) { type ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clickable { onGotoSmart(type) }
                    .padding(horizontal = 16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(VerseColors.SurfaceHigh),
                ) {
                    Icon(type.icon(), contentDescription = null, tint = VerseColors.Brass)
                }
                Text(
                    text = stringResource(type.titleRes()),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
        if (playlists.isEmpty()) {
            item(contentType = "empty") {
                EmptyState(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = stringResource(R.string.playlists_empty_title),
                    body = stringResource(R.string.playlists_empty_body),
                )
            }
        } else {
            items(playlists, key = Playlist::id, contentType = { "playlist" }) { playlist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable { onGotoPlaylist(playlist.id) }
                        .padding(horizontal = 16.dp),
                ) {
                    CollageArtwork(
                        albumIds = playlist.coverAlbumIds,
                        contentDescription = null,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.size(48.dp),
                    )
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(R.string.songs_count, playlist.songCount) +
                                " · " + formatDuration(playlist.durationMs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { BottomChromeSpacer() }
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
                        viewModel.createPlaylist(newName)
                        newName = ""
                        showCreate = false
                    },
                ) { Text(stringResource(R.string.playlist_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
