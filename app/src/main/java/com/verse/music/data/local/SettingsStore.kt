package com.verse.music.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.verse.music.domain.model.AccentTheme
import com.verse.music.domain.model.SongSort
import com.verse.music.domain.model.SortMode
import com.verse.music.domain.model.ThemeMode
import com.verse.music.domain.model.ThemeScene
import com.verse.music.domain.model.WinterTint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore by preferencesDataStore(name = "settings")


@Singleton
class SettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val songSort: Flow<SongSort> = context.settingsDataStore.data.map { prefs ->
        val mode = prefs[KEY_SORT_MODE]?.let { stored ->
            SortMode.entries.firstOrNull { it.name == stored }
        } ?: SongSort.DEFAULT.mode
        SongSort(mode, prefs[KEY_SORT_ASC] ?: true)
    }.distinctUntilChanged()

    suspend fun setSongSort(sort: SongSort) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_SORT_MODE] = sort.mode.name
            prefs[KEY_SORT_ASC] = sort.ascending
        }
    }





    val blacklist: Flow<Set<String>> = context.settingsDataStore.data
        .map { prefs -> prefs[KEY_BLACKLIST] ?: emptySet() }
        .distinctUntilChanged()

    suspend fun addToBlacklist(path: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_BLACKLIST] = (prefs[KEY_BLACKLIST] ?: emptySet()) + path
        }
    }

    suspend fun removeFromBlacklist(path: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_BLACKLIST] = (prefs[KEY_BLACKLIST] ?: emptySet()) - path
        }
    }



    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data
        .map { prefs ->
            prefs[KEY_THEME_MODE]?.let { stored ->
                ThemeMode.entries.firstOrNull { it.name == stored }
            } ?: ThemeMode.DARK
        }
        .distinctUntilChanged()

    val accentTheme: Flow<AccentTheme> = context.settingsDataStore.data
        .map { prefs ->
            prefs[KEY_ACCENT]?.let { stored ->
                AccentTheme.entries.firstOrNull { it.name == stored }
            } ?: AccentTheme.BRASS
        }
        .distinctUntilChanged()

    val themeScene: Flow<ThemeScene> = context.settingsDataStore.data
        .map { prefs ->
            prefs[KEY_THEME_SCENE]?.let { stored ->
                ThemeScene.entries.firstOrNull { it.name == stored }
            } ?: ThemeScene.WINTER
        }
        .distinctUntilChanged()

    val atmosphereEffects: Flow<Boolean> = context.settingsDataStore.data
        .map { prefs -> prefs[KEY_ATMOSPHERE] ?: true }
        .distinctUntilChanged()

    val winterTint: Flow<WinterTint> = context.settingsDataStore.data
        .map { prefs ->
            prefs[KEY_WINTER_TINT]?.let { stored ->
                WinterTint.entries.firstOrNull { it.name == stored }
            } ?: WinterTint.ICE
        }
        .distinctUntilChanged()

    suspend fun setWinterTint(tint: WinterTint) {
        context.settingsDataStore.edit { it[KEY_WINTER_TINT] = tint.name }
    }

    suspend fun setThemeScene(scene: ThemeScene) {
        context.settingsDataStore.edit { it[KEY_THEME_SCENE] = scene.name }
    }

    suspend fun setAtmosphereEffects(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_ATMOSPHERE] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setAccentTheme(accent: AccentTheme) {
        context.settingsDataStore.edit { it[KEY_ACCENT] = accent.name }
    }




    val tagScanVersion: Flow<Int> = context.settingsDataStore.data
        .map { prefs -> prefs[KEY_TAG_SCAN_VERSION] ?: 0 }
        .distinctUntilChanged()

    suspend fun setTagScanVersion(version: Int) {
        context.settingsDataStore.edit { it[KEY_TAG_SCAN_VERSION] = version }
    }



    val dsdFolders: Flow<Set<String>> = context.settingsDataStore.data
        .map { prefs -> prefs[KEY_DSD_FOLDERS] ?: emptySet() }
        .distinctUntilChanged()

    suspend fun addDsdFolder(uri: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_DSD_FOLDERS] = (prefs[KEY_DSD_FOLDERS] ?: emptySet()) + uri
        }
    }

    suspend fun clearDsdFolders() {
        context.settingsDataStore.edit { it.remove(KEY_DSD_FOLDERS) }
    }




    val playbackState: Flow<PersistedPlayback?> = context.settingsDataStore.data
        .map { prefs ->
            val ids = prefs[KEY_QUEUE_IDS]
                ?.split(',')
                ?.mapNotNull(String::toLongOrNull)
                .orEmpty()
            if (ids.isEmpty()) {
                null
            } else {
                PersistedPlayback(
                    queueIds = ids,
                    index = (prefs[KEY_QUEUE_INDEX] ?: 0).coerceIn(0, ids.size - 1),
                    positionMs = prefs[KEY_QUEUE_POSITION] ?: 0L,
                    shuffle = prefs[KEY_QUEUE_SHUFFLE] ?: false,
                    repeatMode = prefs[KEY_QUEUE_REPEAT] ?: 0,
                    currentId = prefs[KEY_QUEUE_CURRENT_ID] ?: -1L,
                )
            }
        }
        .distinctUntilChanged()

    suspend fun savePlaybackState(state: PersistedPlayback) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_QUEUE_IDS] = state.queueIds.joinToString(",")
            prefs[KEY_QUEUE_CURRENT_ID] = state.currentId
            prefs[KEY_QUEUE_INDEX] = state.index
            prefs[KEY_QUEUE_POSITION] = state.positionMs
            prefs[KEY_QUEUE_SHUFFLE] = state.shuffle
            prefs[KEY_QUEUE_REPEAT] = state.repeatMode
        }
    }



    val playbackSpeed: Flow<Float> = context.settingsDataStore.data
        .map { prefs -> prefs[KEY_PLAYBACK_SPEED] ?: 1f }
        .distinctUntilChanged()

    suspend fun setPlaybackSpeed(speed: Float) {
        context.settingsDataStore.edit { it[KEY_PLAYBACK_SPEED] = speed }
    }



    val widgetState: Flow<WidgetPlayback> = context.settingsDataStore.data
        .map { prefs ->
            WidgetPlayback(
                title = prefs[KEY_WIDGET_TITLE].orEmpty(),
                artist = prefs[KEY_WIDGET_ARTIST].orEmpty(),
                artUri = prefs[KEY_WIDGET_ART],
                isPlaying = prefs[KEY_WIDGET_PLAYING] ?: false,
            )
        }
        .distinctUntilChanged()

    suspend fun saveWidgetState(state: WidgetPlayback) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_WIDGET_TITLE] = state.title
            prefs[KEY_WIDGET_ARTIST] = state.artist
            if (state.artUri != null) {
                prefs[KEY_WIDGET_ART] = state.artUri
            } else {
                prefs.remove(KEY_WIDGET_ART)
            }
            prefs[KEY_WIDGET_PLAYING] = state.isPlaying
        }
    }

    private companion object {
        val KEY_PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val KEY_WIDGET_TITLE = stringPreferencesKey("widget_title")
        val KEY_WIDGET_ARTIST = stringPreferencesKey("widget_artist")
        val KEY_WIDGET_ART = stringPreferencesKey("widget_art")
        val KEY_WIDGET_PLAYING = booleanPreferencesKey("widget_playing")
        val KEY_SORT_MODE = stringPreferencesKey("song_sort_mode")
        val KEY_SORT_ASC = booleanPreferencesKey("song_sort_asc")
        val KEY_BLACKLIST = stringSetPreferencesKey("blacklist_paths")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_ACCENT = stringPreferencesKey("accent_theme")
        val KEY_THEME_SCENE = stringPreferencesKey("theme_scene")
        val KEY_WINTER_TINT = stringPreferencesKey("winter_tint")
        val KEY_ATMOSPHERE = booleanPreferencesKey("atmosphere_effects")
        val KEY_TAG_SCAN_VERSION = intPreferencesKey("tag_scan_version")
        val KEY_DSD_FOLDERS = stringSetPreferencesKey("dsd_folders")
        val KEY_QUEUE_IDS = stringPreferencesKey("queue_ids")
        val KEY_QUEUE_CURRENT_ID = longPreferencesKey("queue_current_id")
        val KEY_QUEUE_INDEX = intPreferencesKey("queue_index")
        val KEY_QUEUE_POSITION = longPreferencesKey("queue_position")
        val KEY_QUEUE_SHUFFLE = booleanPreferencesKey("queue_shuffle")
        val KEY_QUEUE_REPEAT = intPreferencesKey("queue_repeat")
    }
}


data class PersistedPlayback(
    val queueIds: List<Long>,
    val index: Int,
    val positionMs: Long,
    val shuffle: Boolean,
    val repeatMode: Int,


    val currentId: Long = -1L,
)


data class WidgetPlayback(
    val title: String,
    val artist: String,
    val artUri: String?,
    val isPlaying: Boolean,
)
