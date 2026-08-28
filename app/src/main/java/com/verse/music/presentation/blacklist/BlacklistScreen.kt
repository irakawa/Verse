package com.verse.music.presentation.blacklist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.data.local.SettingsStore
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.presentation.components.BottomChromeSpacer
import com.verse.music.presentation.components.EmptyState
import com.verse.music.presentation.theme.VerseColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BlacklistViewModel @Inject constructor(
    private val settings: SettingsStore,
    private val repository: MusicRepository,
) : ViewModel() {

    val blocked: StateFlow<List<String>> = settings.blacklist
        .combine(repository.songs()) { set, _ -> set.sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())


    val libraryFolders: StateFlow<List<String>> =
        combine(repository.songs(), settings.blacklist) { songs, blockedSet ->
            songs.map { it.filePath.substringBeforeLast('/') }
                .distinct()
                .filter { it !in blockedSet }
                .sorted()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun block(path: String) {
        viewModelScope.launch {
            settings.addToBlacklist(path)
            repository.rescan()
        }
    }

    fun unblock(path: String) {
        viewModelScope.launch {
            settings.removeFromBlacklist(path)
            repository.rescan()
        }
    }
}


@Composable
fun BlacklistScreen(
    onBack: () -> Unit,
    viewModel: BlacklistViewModel = hiltViewModel(),
) {
    val blocked by viewModel.blocked.collectAsStateWithLifecycle()
    val folders by viewModel.libraryFolders.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            }
            Text(
                text = stringResource(R.string.blacklist_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        if (blocked.isEmpty() && folders.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Block,
                title = stringResource(R.string.blacklist_empty_title),
                body = stringResource(R.string.blacklist_empty_body),
            )
            return@Column
        }

        LazyColumn(Modifier.fillMaxSize()) {
            if (blocked.isNotEmpty()) {
                item(contentType = "header") {
                    SectionHeader(stringResource(R.string.blacklist_blocked_section))
                }
                items(blocked, key = { "b:$it" }, contentType = { "blocked" }) { path ->
                    PathRow(
                        path = path,
                        icon = if (path.likelyFile()) Icons.Rounded.MusicNote else Icons.Rounded.Folder,
                        iconTint = VerseColors.Danger,
                        actionIcon = Icons.Rounded.RemoveCircleOutline,
                        actionDescription = stringResource(R.string.blacklist_unblock),
                        onAction = { viewModel.unblock(path) },
                    )
                }
            }
            if (folders.isNotEmpty()) {
                item(contentType = "header") {
                    SectionHeader(stringResource(R.string.blacklist_folders_section))
                }
                items(folders, key = { "f:$it" }, contentType = { "folder" }) { path ->
                    PathRow(
                        path = path,
                        icon = Icons.Rounded.Folder,
                        iconTint = VerseColors.Steel,
                        actionIcon = Icons.Rounded.Block,
                        actionDescription = stringResource(R.string.blacklist_block_folder),
                        onAction = { viewModel.block(path) },
                    )
                }
            }
            item { BottomChromeSpacer() }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = VerseColors.Brass,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun PathRow(
    path: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    actionIcon: androidx.compose.ui.graphics.vector.ImageVector,
    actionDescription: String,
    onAction: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = path.substringAfterLast('/'),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = path,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onAction) {
            Icon(
                imageVector = actionIcon,
                contentDescription = actionDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}


private fun String.likelyFile(): Boolean = substringAfterLast('/').contains('.')
