package com.verse.music.data.backup

import android.content.Context
import android.net.Uri
import com.verse.music.data.db.SongDao
import com.verse.music.data.local.SettingsStore
import com.verse.music.domain.model.AccentTheme
import com.verse.music.domain.model.ThemeMode
import com.verse.music.domain.model.ThemeScene
import com.verse.music.domain.model.WinterTint
import com.verse.music.domain.repository.PlaylistRepository
import com.verse.music.domain.repository.StatsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton


data class ImportResult(
    val playlists: Int,
    val favorites: Int,
    val missingSongs: Int,
)








@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val songDao: SongDao,
    private val playlists: PlaylistRepository,
    private val stats: StatsRepository,
    private val settings: SettingsStore,
) {

    suspend fun exportTo(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJson()
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(json.toString(2).toByteArray(Charsets.UTF_8))
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    private suspend fun buildBackupJson(): JSONObject {
        val songs = songDao.songs().first()
        val pathById = songs.associate { it.id to it.filePath }

        val favoritesJson = JSONArray()
        stats.favoriteIds().first().forEach { id ->
            pathById[id]?.let { favoritesJson.put(it) }
        }

        val playlistsJson = JSONArray()
        for (playlist in playlists.playlists().first()) {
            val entries = playlists.songsIn(playlist.id).first()
            playlistsJson.put(
                JSONObject().apply {
                    put("name", playlist.name)
                    put("songs", JSONArray().apply { entries.forEach { put(it.filePath) } })
                },
            )
        }

        val settingsJson = JSONObject().apply {
            put("themeMode", settings.themeMode.first().name)
            put("accent", settings.accentTheme.first().name)
            put("scene", settings.themeScene.first().name)
            put("winterTint", settings.winterTint.first().name)
            put("atmosphere", settings.atmosphereEffects.first())
            put("blacklist", JSONArray().apply { settings.blacklist.first().forEach { put(it) } })
        }

        return JSONObject().apply {
            put("app", "verse")
            put("version", 1)
            put("favorites", favoritesJson)
            put("playlists", playlistsJson)
            put("settings", settingsJson)
        }
    }

    suspend fun importFrom(uri: Uri): ImportResult? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: return@runCatching null
            val json = JSONObject(raw)
            if (json.optString("app") != "verse") return@runCatching null

            val songs = songDao.songs().first()
            val idByPath = songs.associate { it.filePath to it.id }

            val missingPaths = mutableSetOf<String>()




            var favorites = 0
            val favArray = json.optJSONArray("favorites") ?: JSONArray()
            val currentFavorites = stats.favoriteIds().first().toMutableSet()
            for (i in 0 until favArray.length()) {
                val path = favArray.optString(i)
                val id = idByPath[path]
                if (id == null) {
                    missingPaths += path
                } else if (id !in currentFavorites) {
                    stats.toggleFavorite(id)
                    currentFavorites += id
                    favorites++
                }
            }


            var created = 0
            val listArray = json.optJSONArray("playlists") ?: JSONArray()
            for (i in 0 until listArray.length()) {
                val entry = listArray.optJSONObject(i) ?: continue
                val name = entry.optString("name").ifBlank { continue }
                val pathArray = entry.optJSONArray("songs") ?: JSONArray()
                val ids = (0 until pathArray.length()).mapNotNull { j ->
                    val path = pathArray.optString(j)
                    idByPath[path].also { if (it == null) missingPaths += path }
                }
                if (ids.isEmpty()) continue
                val playlistId = playlists.create(name)
                playlists.addSongs(playlistId, ids)
                created++
            }


            json.optJSONObject("settings")?.let { s ->
                ThemeMode.entries.firstOrNull { it.name == s.optString("themeMode") }
                    ?.let { settings.setThemeMode(it) }
                AccentTheme.entries.firstOrNull { it.name == s.optString("accent") }
                    ?.let { settings.setAccentTheme(it) }
                ThemeScene.entries.firstOrNull { it.name == s.optString("scene") }
                    ?.let { settings.setThemeScene(it) }
                WinterTint.entries.firstOrNull { it.name == s.optString("winterTint") }
                    ?.let { settings.setWinterTint(it) }
                if (s.has("atmosphere")) settings.setAtmosphereEffects(s.optBoolean("atmosphere", true))
                val blacklist = s.optJSONArray("blacklist") ?: JSONArray()
                for (i in 0 until blacklist.length()) {
                    blacklist.optString(i).takeIf { it.isNotBlank() }
                        ?.let { settings.addToBlacklist(it) }
                }
            }

            ImportResult(playlists = created, favorites = favorites, missingSongs = missingPaths.size)
        }.getOrNull()
    }
}
