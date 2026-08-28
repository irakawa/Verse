package com.verse.music.presentation.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.domain.model.AccentTheme
import com.verse.music.domain.model.ThemeMode
import com.verse.music.presentation.components.BottomChromeSpacer
import com.verse.music.presentation.theme.VerseColors


@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenBlacklist: () -> Unit,
    onOpenStats: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val mode by viewModel.themeMode.collectAsStateWithLifecycle()
    val accent by viewModel.accentTheme.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {

            SectionHeader(stringResource(R.string.settings_section_appearance))

            Text(
                text = stringResource(R.string.settings_theme_mode),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { index, entry ->
                    SegmentedButton(
                        selected = mode == entry,
                        onClick = { viewModel.setThemeMode(entry) },
                        shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = VerseColors.SurfaceHigh,
                            activeContentColor = VerseColors.Brass,
                            inactiveContentColor = VerseColors.TextSecondary,
                        ),
                    ) {
                        Text(stringResource(entry.labelRes()))
                    }
                }
            }

            Text(
                text = stringResource(R.string.theme_accent),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AccentTheme.entries.forEach { entry ->
                    AccentSwatch(
                        entry = entry,
                        selected = accent == entry,
                        onClick = { viewModel.setAccentTheme(entry) },
                    )
                }
            }


            SectionHeader(stringResource(R.string.settings_section_library))

            SettingsRow(
                icon = Icons.Rounded.BarChart,
                title = stringResource(R.string.stats_title),
                subtitle = stringResource(R.string.stats_settings_body),
                onClick = onOpenStats,
                trailing = {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = VerseColors.TextSecondary,
                    )
                },
            )
            SettingsRow(
                icon = Icons.Rounded.Block,
                title = stringResource(R.string.blacklist_title),
                onClick = onOpenBlacklist,
                trailing = {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = VerseColors.TextSecondary,
                    )
                },
            )


            run {
                val folderContext = LocalContext.current
                val folderCount by viewModel.dsdFolderCount.collectAsStateWithLifecycle()
                val treeLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocumentTree(),
                ) { uri ->
                    if (uri != null) {
                        runCatching {
                            folderContext.contentResolver.takePersistableUriPermission(
                                uri,
                                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                            )
                        }
                        viewModel.addDsdFolder(uri.toString())
                    }
                }
                SettingsRow(
                    icon = Icons.Rounded.CreateNewFolder,
                    title = stringResource(R.string.settings_add_folder_title),
                    subtitle = if (folderCount > 0) {
                        stringResource(R.string.settings_add_folder_count, folderCount)
                    } else {
                        stringResource(R.string.settings_add_folder_body)
                    },
                    onClick = { runCatching { treeLauncher.launch(null) } },
                )
                if (folderCount > 0) {
                    SettingsRow(
                        icon = Icons.Rounded.FolderOff,
                        title = stringResource(R.string.settings_clear_folders_title),
                        onClick = viewModel::clearDsdFolders,
                    )
                }
            }


            if (android.os.Build.VERSION.SDK_INT >= 30) {
                var allFiles by remember {
                    mutableStateOf(android.os.Environment.isExternalStorageManager())
                }
                val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
                val settingsContext = LocalContext.current
                DisposableEffect(lifecycleOwner) {
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            val now = android.os.Environment.isExternalStorageManager()
                            if (now && !allFiles) viewModel.rescan()
                            allFiles = now
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                if (!allFiles) {
                    SettingsRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = stringResource(R.string.settings_all_files_title),
                        subtitle = stringResource(R.string.settings_all_files_body),
                        onClick = {
                            val intent = android.content.Intent(
                                android.provider.Settings
                                    .ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                "package:${settingsContext.packageName}".toUri(),
                            )
                            runCatching { settingsContext.startActivity(intent) }
                        },
                    )
                }
            }

            val diagState by viewModel.scanDiagnostics.collectAsStateWithLifecycle()
            val diag = diagState
            SettingsRow(
                icon = Icons.Rounded.Refresh,
                title = stringResource(R.string.menu_rescan),
                subtitle = when {
                    diag == null -> stringResource(R.string.settings_rescan_body)
                    diag.failed -> stringResource(R.string.scan_failed)
                    diag.dsdSearchBlocked ->
                        stringResource(R.string.scan_dsd_blocked)
                    diag.dsdUnreadable > 0 ->
                        stringResource(R.string.scan_dsd_unreadable, diag.dsdUnreadable)
                    diag.dsdUnparsed > 0 && diag.dsdFound == 0 ->
                        stringResource(R.string.scan_dsd_unparsed, diag.dsdUnparsed)
                    else ->
                        stringResource(R.string.scan_summary, diag.totalTracks, diag.dsdFound)
                },
                onClick = viewModel::rescan,
                trailing = {
                    if (isScanning) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = VerseColors.Brass,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
            )

            // ---- F7: Yedekleme ----
            SectionHeader(stringResource(R.string.settings_section_backup))

            val context = LocalContext.current
            val exportDoneMsg = stringResource(R.string.backup_export_done)
            val backupFailedMsg = stringResource(R.string.backup_failed)
            val importDoneTemplate = stringResource(R.string.backup_import_done)
            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri != null) {
                    viewModel.exportBackup(uri) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) exportDoneMsg else backupFailedMsg,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
            val importLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    viewModel.importBackup(uri) { result ->
                        Toast.makeText(
                            context,
                            if (result == null) {
                                backupFailedMsg
                            } else {
                                String.format(importDoneTemplate, result.playlists, result.favorites)
                            },
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            }
            SettingsRow(
                icon = Icons.Rounded.Upload,
                title = stringResource(R.string.backup_export),
                subtitle = stringResource(R.string.backup_export_body),
                onClick = { exportLauncher.launch("verse-yedek.json") },
            )
            SettingsRow(
                icon = Icons.Rounded.Download,
                title = stringResource(R.string.backup_import),
                subtitle = stringResource(R.string.backup_import_body),
                onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
            )


            SectionHeader(stringResource(R.string.settings_section_about))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_version),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = viewModel.versionName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(24.dp))

            run {
                val footerContext = LocalContext.current
                val versionName = remember {
                    runCatching {
                        footerContext.packageManager
                            .getPackageInfo(footerContext.packageName, 0).versionName
                    }.getOrNull() ?: "?"
                }
                Text(
                    text = "Verse $versionName",
                    style = MaterialTheme.typography.labelSmall,
                    color = VerseColors.TextSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, bottom = 4.dp),
                )
            }
            BottomChromeSpacer()
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = VerseColors.TextSecondary,
        modifier = Modifier.padding(top = 28.dp, bottom = 12.dp),
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = VerseColors.Steel)
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun AccentSwatch(
    entry: AccentTheme,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(Color(entry.accent), CircleShape)
                .border(
                    width = if (selected) 2.dp else 0.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        Color.Transparent
                    },
                    shape = CircleShape,
                )
                .clickable(onClick = onClick),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(entry.onAccent),
                )
            }
        }
        Text(
            text = stringResource(entry.labelRes()),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) VerseColors.Brass else VerseColors.TextSecondary,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.DARK -> R.string.theme_mode_dark
    ThemeMode.LIGHT -> R.string.theme_mode_light
    ThemeMode.SYSTEM -> R.string.theme_mode_system
}

private fun AccentTheme.labelRes(): Int = when (this) {
    AccentTheme.BRASS -> R.string.accent_brass
    AccentTheme.OCEAN -> R.string.accent_ocean
    AccentTheme.ORCHID -> R.string.accent_orchid
    AccentTheme.EMBER -> R.string.accent_ember
    AccentTheme.SAGE -> R.string.accent_sage
}
