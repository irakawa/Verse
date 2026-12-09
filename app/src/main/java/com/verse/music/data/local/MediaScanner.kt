package com.verse.music.data.local

import android.content.ContentResolver
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import javax.inject.Singleton


data class ScannedTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val filePath: String,
    val mimeType: String,
    val dateAdded: Long,
    val dateModified: Long,
    val track: Int,
    val year: Int,

    val genre: String?,
)


data class ScanOutcome(
    val tracks: List<ScannedTrack>,
    val dsdFound: Int,
    val dsdUnreadable: Int,
    val dsdUnparsed: Int,
    val dsdSearchBlocked: Boolean,
)

@Singleton
class MediaScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
) {

    private var dsdFound = 0
    private var dsdUnreadable = 0
    private var dsdUnparsed = 0
    private var dsdSearchBlocked = false
    suspend fun scan(): ScanOutcome {
        dsdFound = 0
        dsdUnreadable = 0
        dsdUnparsed = 0
        dsdSearchBlocked = false
        val resolver: ContentResolver = context.contentResolver


        val genreById: Map<Long, String>? =
            if (Build.VERSION.SDK_INT >= 30) null else legacyGenreMap(resolver)

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ARTIST_ID)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATA)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            if (Build.VERSION.SDK_INT >= 30) add(MediaStore.Audio.Media.GENRE)
        }.toTypedArray()



        val selection = buildString {
            append("${MediaStore.Audio.Media.IS_RINGTONE} = 0")
            append(" AND ${MediaStore.Audio.Media.IS_ALARM} = 0")
            append(" AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0")
        }

        val tracks = ArrayList<ScannedTrack>(512)
        resolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val artistIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val modifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val genreCol = if (Build.VERSION.SDK_INT >= 30) {
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.GENRE)
            } else {
                -1
            }

            while (cursor.moveToNext()) {
                val path = cursor.getString(dataCol) ?: continue
                tracks += ScannedTrack(
                    id = cursor.getLong(idCol),
                    title = cursor.getString(titleCol) ?: continue,
                    artist = cursor.getString(artistCol).orEmpty()
                        .ifBlank { UNKNOWN_MEDIA_VALUE },
                    artistId = cursor.getLong(artistIdCol),
                    album = cursor.getString(albumCol).orEmpty()
                        .ifBlank { UNKNOWN_MEDIA_VALUE },
                    albumId = cursor.getLong(albumIdCol),
                    durationMs = cursor.getLong(durationCol),
                    filePath = path,
                    mimeType = cursor.getString(mimeCol).orEmpty(),
                    dateAdded = cursor.getLong(addedCol),
                    dateModified = cursor.getLong(modifiedCol),
                    track = cursor.getInt(trackCol),
                    year = cursor.getInt(yearCol),
                    genre = when {
                        genreCol >= 0 -> cursor.getString(genreCol)?.takeIf { it.isNotBlank() }
                        else -> genreById?.get(cursor.getLong(idCol))
                    },
                )
            }
        }

        runCatching { tracks += dsdSupplement(resolver, tracks.mapTo(HashSet()) { it.id }) }
        return ScanOutcome(tracks, dsdFound, dsdUnreadable, dsdUnparsed, dsdSearchBlocked)
    }








    private suspend fun dsdSupplement(resolver: ContentResolver, knownIds: Set<Long>): List<ScannedTrack> {


        val byPath = LinkedHashMap<String, ScannedTrack>()
        mediaStoreDsd(resolver, knownIds, byPath)
        filesystemDsd(byPath)
        safDsd(resolver, byPath)
        return byPath.values.toList()
    }







    private suspend fun safDsd(
        resolver: ContentResolver,
        byPath: MutableMap<String, ScannedTrack>,
    ) {
        val folders = runCatching { settings.dsdFolders.first() }.getOrDefault(emptySet())
        if (folders.isEmpty()) return
        val budget = intArrayOf(MAX_WALK_ENTRIES)
        for (tree in folders) {
            runCatching {
                val treeUri = tree.toUri()
                val rootDoc = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
                walkSafDir(resolver, treeUri, rootDoc, 0, budget, byPath)
            }
        }
    }

    private fun walkSafDir(
        resolver: ContentResolver,
        treeUri: android.net.Uri,
        docId: String,
        depth: Int,
        budget: IntArray,
        byPath: MutableMap<String, ScannedTrack>,
    ) {
        if (depth > MAX_WALK_DEPTH || budget[0] <= 0) return
        val childrenUri = android.provider.DocumentsContract
            .buildChildDocumentsUriUsingTree(treeUri, docId)
        val projection = arrayOf(
            android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE,
            android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        resolver.query(childrenUri, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                if (budget[0]-- <= 0) return
                val childId = c.getString(0) ?: continue
                val name = c.getString(1).orEmpty()
                val mime = c.getString(2).orEmpty()
                val modified = c.getLong(3) / 1000
                if (mime == android.provider.DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (!name.startsWith(".")) {
                        walkSafDir(resolver, treeUri, childId, depth + 1, budget, byPath)
                    }
                } else if (name.endsWith(".dsf", true) || name.endsWith(".dff", true)) {
                    val uri = android.provider.DocumentsContract
                        .buildDocumentUriUsingTree(treeUri, childId)
                    val key = uri.toString()
                    if (key in byPath) continue
                    val info = DsdHeaderReader.read(resolver, uri)
                    if (info == null) {
                        dsdUnparsed++
                        continue
                    }
                    dsdFound++
                    byPath[key] = ScannedTrack(
                        id = synthesizedId(key),
                        title = name.substringBeforeLast('.'),
                        artist = UNKNOWN_MEDIA_VALUE,
                        artistId = DSD_UNKNOWN_GROUP_ID,
                        album = UNKNOWN_MEDIA_VALUE,
                        albumId = DSD_UNKNOWN_GROUP_ID,
                        durationMs = info.durationMs,
                        filePath = key,
                        mimeType = "audio/x-dsd",
                        dateAdded = modified,
                        dateModified = modified,
                        track = 0,
                        year = 0,
                        genre = null,
                    )
                }
            }
        }
    }

    private fun mediaStoreDsd(
        resolver: ContentResolver,
        knownIds: Set<Long>,
        byPath: MutableMap<String, ScannedTrack>,
    ) {
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.DATE_ADDED,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
        )
        val selection =
            "${MediaStore.Files.FileColumns.DATA} LIKE '%.dsf' OR " +
                "${MediaStore.Files.FileColumns.DATA} LIKE '%.dff'"
        runCatching {
            resolver.query(uri, projection, selection, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
                val modifiedCol =
                    cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    if (id in knownIds) continue
                    val path = cursor.getString(dataCol) ?: continue
                    val file = java.io.File(path)
                    val track = dsdTrack(file, id, cursor.getLong(addedCol), cursor.getLong(modifiedCol))
                        ?: continue
                    byPath[path] = track
                }
            }
        }
    }







    private fun filesystemDsd(byPath: MutableMap<String, ScannedTrack>) {


        if (Build.VERSION.SDK_INT >= 30 &&
            !android.os.Environment.isExternalStorageManager()
        ) {
            dsdSearchBlocked = true
            return
        }
        val budget = intArrayOf(MAX_WALK_ENTRIES)
        val onFile: (java.io.File) -> Unit = { file ->
            val path = file.absolutePath
            if (path !in byPath) {
                val mod = file.lastModified() / 1000
                dsdTrack(file, synthesizedId(path), mod, mod)?.let { byPath[path] = it }
            }
        }
        for (root in storageRoots()) {


            for (dirName in PRIORITY_DIRS) {
                val dir = java.io.File(root, dirName)
                if (dir.isDirectory) runCatching { walkDsd(dir, 0, budget, onFile) }
            }
            runCatching { walkDsd(root, 0, budget, onFile) }
        }
    }

    private fun dsdTrack(file: java.io.File, id: Long, added: Long, modified: Long): ScannedTrack? {
        if (!file.canRead()) {
            dsdUnreadable++
            return null
        }
        val info = DsdHeaderReader.read(file)
        if (info == null) {
            dsdUnparsed++
            return null
        }
        dsdFound++
        val tag = readDsdTags(file.absolutePath)
        return ScannedTrack(
            id = id,
            title = tag?.title ?: file.nameWithoutExtension,
            artist = tag?.artist ?: UNKNOWN_MEDIA_VALUE,
            artistId = tag?.artist?.let(::dsdGroupId) ?: DSD_UNKNOWN_GROUP_ID,
            album = tag?.album ?: UNKNOWN_MEDIA_VALUE,
            albumId = tag?.album?.let(::dsdGroupId) ?: DSD_UNKNOWN_GROUP_ID,
            durationMs = info.durationMs,
            filePath = file.absolutePath,
            mimeType = "audio/x-dsd",
            dateAdded = added,
            dateModified = modified,
            track = 0,
            year = 0,
            genre = null,
        )
    }


    private fun storageRoots(): Set<java.io.File> {
        val roots = LinkedHashSet<java.io.File>()
        @Suppress("DEPRECATION")
        android.os.Environment.getExternalStorageDirectory()?.let { roots += it }

        context.getExternalFilesDirs(null).filterNotNull().forEach { d ->
            var f: java.io.File? = d
            repeat(4) { f = f?.parentFile }
            f?.takeIf { it.isDirectory }?.let { roots += it }
        }
        return roots
    }

    private fun walkDsd(dir: java.io.File, depth: Int, budget: IntArray, onFile: (java.io.File) -> Unit) {
        if (depth > MAX_WALK_DEPTH || budget[0] <= 0) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (budget[0]-- <= 0) return
            val name = child.name
            if (child.isDirectory) {
                if (name.startsWith(".")) continue
                if (name == "Android") {

                    val media = java.io.File(child, "media")
                    if (media.isDirectory) walkDsd(media, depth + 2, budget, onFile)
                    continue
                }
                walkDsd(child, depth + 1, budget, onFile)
            } else if (name.endsWith(".dsf", true) || name.endsWith(".dff", true)) {
                onFile(child)
            }
        }
    }





    private fun synthesizedId(path: String): Long {
        var h = 1125899906842597L
        for (ch in path) h = 31 * h + ch.code
        return (1L shl 40) or (h and 0xFF_FFFF_FFFFL)
    }

    /**
     * Stable, name-derived group id for tagged DSD files, so distinct albums and artists do
     * not collapse into one row. Negative ids never collide with MediaStore ids or the -1/-2
     * sentinels.
     */
    private fun dsdGroupId(name: String): Long {
        var h = 1125899906842597L
        for (ch in name.trim().lowercase()) h = 31 * h + ch.code
        return -3L - (h and 0xFF_FFFF_FFFFL)
    }

    /**
     * A volume counts as unavailable only when its root is missing from the file system and
     * the system does not report it mounted. If either signal is wrong, the song is treated
     * as deleted, which is the previous behavior.
     */
    fun isVolumeUnavailable(root: String): Boolean {
        val dir = java.io.File(root)
        if (dir.exists()) return false
        return runCatching {
            android.os.Environment.getExternalStorageState(dir) !=
                android.os.Environment.MEDIA_MOUNTED
        }.getOrDefault(false)
    }

    private data class DsdTags(val title: String?, val artist: String?, val album: String?)


    private fun readDsdTags(path: String): DsdTags? = runCatching {
        val tag = org.jaudiotagger.audio.AudioFileIO.read(java.io.File(path)).tag ?: return null
        fun field(key: org.jaudiotagger.tag.FieldKey): String? =
            runCatching { tag.getFirst(key) }.getOrNull()?.takeIf { it.isNotBlank() }
        DsdTags(
            title = field(org.jaudiotagger.tag.FieldKey.TITLE),
            artist = field(org.jaudiotagger.tag.FieldKey.ARTIST),
            album = field(org.jaudiotagger.tag.FieldKey.ALBUM),
        )
    }.getOrNull()


    private fun legacyGenreMap(resolver: ContentResolver): Map<Long, String> {
        val result = HashMap<Long, String>(256)
        resolver.query(
            MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
            null,
            null,
            null,
        )?.use { genres ->
            val idCol = genres.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
            val nameCol = genres.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
            while (genres.moveToNext()) {
                val name = genres.getString(nameCol)?.takeIf { it.isNotBlank() } ?: continue
                val genreId = genres.getLong(idCol)
                resolver.query(
                    MediaStore.Audio.Genres.Members.getContentUri("external", genreId),
                    arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                    null,
                    null,
                    null,
                )?.use { members ->
                    val audioCol =
                        members.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
                    while (members.moveToNext()) {
                        result[members.getLong(audioCol)] = name
                    }
                }
            }
        }
        return result
    }

    companion object {

        const val UNKNOWN_MEDIA_VALUE = "<unknown>"

        /**
         * "/storage/emulated/0/Music/a.mp3" -> "/storage/emulated/0";
         * "/storage/1A2B-3C4D/x.flac" -> "/storage/1A2B-3C4D". Null for paths outside a
         * storage volume, including content URIs.
         */
        fun volumeRootOf(path: String): String? {
            if (!path.startsWith("/storage/")) return null
            val parts = path.split('/')
            return when {
                parts.size > 4 && parts[2] == "emulated" -> "/storage/emulated/${parts[3]}"
                parts.size > 3 && parts[2] != "emulated" && parts[2].isNotEmpty() ->
                    "/storage/${parts[2]}"
                else -> null
            }
        }


        const val DSD_UNKNOWN_GROUP_ID = -2L


        const val MAX_WALK_DEPTH = 12
        const val MAX_WALK_ENTRIES = 250_000


        val PRIORITY_DIRS = listOf(
            "Music", "Download", "Documents", "Audio",
            "Android/media",
        )
    }
}
