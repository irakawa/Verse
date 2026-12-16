package com.verse.music.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.verse.music.data.backup.BackupManager
import com.verse.music.data.backup.ImportResult
import com.verse.music.data.local.SettingsStore
import com.verse.music.domain.model.AccentTheme
import com.verse.music.domain.model.ThemeMode
import com.verse.music.domain.model.ThemeScene
import com.verse.music.domain.model.WinterTint
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.playback.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsStore,
    private val repository: MusicRepository,
    private val backup: BackupManager,
    private val playerConnection: PlayerConnection,
    @ApplicationContext context: Context,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.DARK)

    val accentTheme: StateFlow<AccentTheme> = settings.accentTheme
        .stateIn(viewModelScope, SharingStarted.Eagerly, AccentTheme.BRASS)

    val themeScene: StateFlow<ThemeScene> = settings.themeScene
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeScene.WINTER)

    val atmosphereEffects: StateFlow<Boolean> = settings.atmosphereEffects
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val winterTint: StateFlow<WinterTint> = settings.winterTint
        .stateIn(viewModelScope, SharingStarted.Eagerly, WinterTint.ICE)

    fun setWinterTint(tint: WinterTint) {
        viewModelScope.launch { settings.setWinterTint(tint) }
    }

    fun setThemeScene(scene: ThemeScene) {
        viewModelScope.launch { settings.setThemeScene(scene) }
    }

    fun setAtmosphereEffects(enabled: Boolean) {
        viewModelScope.launch { settings.setAtmosphereEffects(enabled) }
    }

    val isScanning: StateFlow<Boolean> = repository.isScanning


    val scanDiagnostics = repository.scanDiagnostics


    val dsdFolderCount = settings.dsdFolders
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun addDsdFolder(uri: String) {
        viewModelScope.launch {
            settings.addDsdFolder(uri)
            repository.rescan()
        }
    }

    fun clearDsdFolders() {
        viewModelScope.launch {
            settings.clearDsdFolders()
            repository.rescan()
        }
    }

    val versionName: String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "?"

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setAccentTheme(accent: AccentTheme) {
        viewModelScope.launch { settings.setAccentTheme(accent) }
    }

    fun rescan() {
        viewModelScope.launch { repository.rescan() }
    }


    // ---- F7: Yedekleme ----

    fun exportBackup(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(backup.exportTo(uri)) }
    }

    fun importBackup(uri: Uri, onDone: (ImportResult?) -> Unit) {
        viewModelScope.launch {
            val result = backup.importFrom(uri)

            if (result != null) repository.rescan()
            onDone(result)
        }
    }
}
