package com.verse.music.data.repository

import com.verse.music.data.db.IdModified
import com.verse.music.data.db.LyricsTextEntity
import com.verse.music.data.db.SongDao
import com.verse.music.data.db.SQL_BIND_CHUNK
import com.verse.music.data.db.SongEntity
import com.verse.music.data.db.StatsDao
import com.verse.music.data.db.toDomain
import com.verse.music.data.classification.AudioClassifier
import com.verse.music.data.local.ImportedLyricsStore
import com.verse.music.data.local.EmbeddedLyricsResolver
import com.verse.music.data.local.LrcParser
import com.verse.music.data.local.LyricsTextDecoder
import com.verse.music.data.local.MediaScanner
import com.verse.music.data.local.ScannedTrack
import com.verse.music.data.local.SettingsStore
import com.verse.music.data.local.TagReader
import com.verse.music.domain.model.Album
import com.verse.music.domain.model.Artist
import com.verse.music.domain.model.LyricsState
import com.verse.music.domain.model.Lyrics
import com.verse.music.domain.model.ScanDiagnostics
import com.verse.music.domain.model.Song
import com.verse.music.domain.model.textCollator
import com.verse.music.domain.repository.MusicRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    private val scanner: MediaScanner,
    private val dao: SongDao,
    private val statsDao: StatsDao,
    private val tagReader: TagReader,
    private val settings: SettingsStore,
    private val importedLyrics: ImportedLyricsStore,
    private val audioClassifier: AudioClassifier,
) : MusicRepository {

    private val _isScanning = MutableStateFlow(false)
    override val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanDiagnostics = MutableStateFlow<ScanDiagnostics?>(null)
    override val scanDiagnostics: StateFlow<ScanDiagnostics?> = _scanDiagnostics.asStateFlow()

    override fun songs(): Flow<List<Song>> =
        dao.songs().map { list -> list.map(SongEntity::toDomain) }.distinctUntilChanged()

    // Filtered in memory: SQLite LIKE is case-insensitive for ASCII only, so a lowercase
    // query missed titles starting with a non-ASCII capital.
    override fun search(query: String): Flow<List<Song>> =
        songs().map { library ->
            library.filter { song ->
                song.title.contains(query, ignoreCase = true) ||
                    song.artist.contains(query, ignoreCase = true) ||
                    song.album.contains(query, ignoreCase = true)
            }.sortedWith(compareBy(textCollator(), Song::title))
        }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override fun searchLyrics(query: String): Flow<List<Song>> =
        combine(songs(), dao.lyricsText()) { library, lyrics ->
            val hits = lyrics
                .filter { it.text.contains(query, ignoreCase = true) }
                .mapTo(HashSet()) { it.songId }
            library.filter { it.id in hits }
                .sortedWith(compareBy(textCollator(), Song::title))
                .take(LYRICS_SEARCH_LIMIT)
        }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun setLyricsOffset(songId: Long, offsetMs: Int) {
        withContext(Dispatchers.IO) {
            dao.updateLyricsOffset(songId, offsetMs.coerceIn(-MAX_LYRICS_OFFSET_MS, MAX_LYRICS_OFFSET_MS))
        }
    }

    override suspend fun importLyrics(songId: Long, text: String): Boolean =
        withContext(Dispatchers.IO) {
            if (!importedLyrics.write(songId, text)) return@withContext false


            val state = if (LrcParser.looksSynced(text)) LyricsState.SYNCED else LyricsState.PLAIN
            dao.updateLyricsState(songId, state.ordinal)
            LrcParser.stripTimestamps(text).takeIf { it.isNotBlank() }?.let { stripped ->
                dao.upsertLyricsText(listOf(LyricsTextEntity(songId, stripped)))
            }
            true
        }



    override fun albums(): Flow<List<Album>> = songs().map { library ->
        library.groupBy { it.albumId }.map { (albumId, songs) ->
            Album(
                id = albumId,
                title = songs.first().album,
                artist = songs.map { it.artist }.distinct()
                    .singleOrNull() ?: VARIOUS_ARTISTS,
                songCount = songs.size,
                durationMs = songs.sumOf { it.durationMs },
                year = songs.maxOf { it.year },
            )
        }.sortedWith(compareBy(textCollator(), Album::title))
    }.distinctUntilChanged()

    override fun artists(): Flow<List<Artist>> = songs().map { library ->
        library.groupBy { it.artistId }.map { (artistId, songs) ->
            Artist(
                id = artistId,
                name = songs.first().artist,
                songCount = songs.size,
                albumCount = songs.distinctBy { it.albumId }.size,
                coverAlbumId = songs.first().albumId,
            )
        }.sortedWith(compareBy(textCollator(), Artist::name))
    }.distinctUntilChanged()

    override fun songsByAlbum(albumId: Long): Flow<List<Song>> = songs().map { library ->
        library.filter { it.albumId == albumId }.sortedBy(Song::track)
    }.distinctUntilChanged()

    override fun songsByArtist(artistId: Long): Flow<List<Song>> = songs().map { library ->
        library.filter { it.artistId == artistId }
            .sortedWith(compareBy(Song::album, Song::track))
    }.distinctUntilChanged()

    override suspend fun songsByIds(ids: List<Long>): List<Song> {
        if (ids.isEmpty()) return emptyList()
        val byId = ids.distinct().chunked(SQL_BIND_CHUNK)
            .flatMap { dao.byIds(it) }
            .associateBy(SongEntity::id)
        return ids.mapNotNull { byId[it]?.toDomain() }
    }

    override suspend fun setCustomOrder(orderedIds: List<Long>) {
        withContext(Dispatchers.IO) { dao.setCustomOrder(orderedIds) }
    }

    override suspend fun rescan() {
        if (!_isScanning.compareAndSet(expect = false, update = true)) return
        try {
            withContext(Dispatchers.IO) {


                val blocked = settings.blacklist.first()


                val outcome = runCatching { scanner.scan() }.getOrElse { _ ->
                    _scanDiagnostics.value = ScanDiagnostics(0, 0, 0, 0, false, failed = true)
                    return@withContext
                }
                val scannedRaw = outcome.tracks
                val scanned = scannedRaw.filter { track -> !isBlocked(track.filePath, blocked) }
                val known = dao.idAndModified().associateBy { it.id }



                val fullReprocess = settings.tagScanVersion.first() < TAG_SCAN_VERSION
                val dirty = if (fullReprocess) {
                    scanned
                } else {
                    scanned.filter { known[it.id]?.dateModified != it.dateModified }
                }
                val enriched = enrichWithTags(dirty, known)
                if (enriched.isNotEmpty()) {
                    dao.upsertAll(enriched.map { it.entity })
                    dao.upsertLyricsText(
                        enriched.mapNotNull { r ->
                            r.searchableLyrics?.let { LyricsTextEntity(r.entity.id, it) }
                        },
                    )
                    val withoutLyrics = enriched.filter { it.searchableLyrics == null }
                        .map { it.entity.id }
                    withoutLyrics.chunked(SQL_BIND_CHUNK).forEach { dao.deleteLyricsText(it) }
                }





                val libraryVanished = scannedRaw.isEmpty() && known.isNotEmpty()
                if (!libraryVanished) {
                    // Songs on an unmounted volume are absent from the scan but not deleted.
                    // Their rows stay, so favorites, history and imported lyrics are not pruned.
                    val scannedIds = scanned.mapTo(HashSet()) { it.id }
                    val volumeGone = HashMap<String, Boolean>()
                    val removed = known.values.filter { row ->
                        row.id !in scannedIds &&
                            MediaScanner.volumeRootOf(row.filePath)?.let { root ->
                                volumeGone.getOrPut(root) { scanner.isVolumeUnavailable(root) }
                            } != true
                    }.map { it.id }
                    removed.chunked(SQL_BIND_CHUNK).forEach { dao.deleteByIds(it) }
                    dao.pruneLyricsText()
                    statsDao.pruneHistory()
                    statsDao.pruneFavorites()
                    importedLyrics.prune(scannedIds + known.keys - removed.toSet())
                }

                if (fullReprocess) settings.setTagScanVersion(TAG_SCAN_VERSION)

                _scanDiagnostics.value = ScanDiagnostics(
                    totalTracks = scanned.size,
                    dsdFound = outcome.dsdFound,
                    dsdUnreadable = outcome.dsdUnreadable,
                    dsdUnparsed = outcome.dsdUnparsed,
                    dsdSearchBlocked = outcome.dsdSearchBlocked,
                    failed = false,
                )
            }
        } finally {
            _isScanning.value = false
        }
    }

    private data class EnrichedSong(val entity: SongEntity, val searchableLyrics: String?)


    private suspend fun enrichWithTags(
        tracks: List<ScannedTrack>,
        known: Map<Long, IdModified>,
    ): List<EnrichedSong> = coroutineScope {
        val gate = Semaphore(permits = 4)
        tracks.map { track ->
            async(Dispatchers.IO) {
                gate.withPermit {

                    val info = tagReader.readScanInfo(track.filePath)
                    val lrcText = readLrcFileText(track.filePath)
                    val imported = importedLyrics.read(track.id)
                    val classification = audioClassifier.classify(track)
                    val state = when {
                        imported != null ->
                            if (LrcParser.looksSynced(imported)) {
                                LyricsState.SYNCED
                            } else {
                                LyricsState.PLAIN
                            }
                        lrcText != null ->
                            if (LrcParser.looksSynced(lrcText)) {
                                LyricsState.SYNCED
                            } else {
                                LyricsState.PLAIN
                            }
                        classification.category != com.verse.music.domain.model.AudioCategory.MUSIC ->
                            LyricsState.NONE
                        else -> when (
                            EmbeddedLyricsResolver.resolve(
                                info.syltLines,
                                info.embeddedLyrics,
                                track.durationMs,
                            )
                        ) {
                            is Lyrics.Synced -> LyricsState.SYNCED
                            is Lyrics.Plain -> LyricsState.PLAIN
                            else -> LyricsState.NONE
                        }
                    }
                    val prev = known[track.id]
                    EnrichedSong(

                        entity = track.toEntity(
                            lyricsState = state,
                            customPosition = prev?.customPosition,
                            replayGainDb = info.replayGainDb,
                            lyricsOffsetMs = prev?.lyricsOffsetMs ?: 0,
                            audioCategory = classification.category,
                            classificationConfidence = classification.confidence,
                        ),
                        searchableLyrics = (imported ?: lrcText ?: info.embeddedLyrics)
                            ?.let(LrcParser::stripTimestamps)
                            ?.takeIf { it.isNotBlank() },
                    )
                }
            }
        }.awaitAll()
    }

    private fun readLrcFileText(audioPath: String): String? {
        val lrc = File(lrcPathFor(audioPath))
        if (!lrc.canRead()) return null
        return runCatching { LyricsTextDecoder.decode(lrc.readBytes()) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    companion object {
        const val VARIOUS_ARTISTS = "Various Artists"



        const val TAG_SCAN_VERSION = 5

        private const val LYRICS_SEARCH_LIMIT = 30
        private const val MAX_LYRICS_OFFSET_MS = 10_000

        fun isBlocked(filePath: String, blocked: Set<String>): Boolean =
            blocked.any { entry ->
                filePath == entry || filePath.startsWith("$entry/")
            }

        fun lrcPathFor(audioPath: String): String {
            val dot = audioPath.lastIndexOf('.')
            return if (dot > audioPath.lastIndexOf('/')) {
                audioPath.substring(0, dot) + ".lrc"
            } else {
                "$audioPath.lrc"
            }
        }
    }
}

private fun ScannedTrack.toEntity(
    lyricsState: LyricsState,
    customPosition: Int?,
    replayGainDb: Double?,
    lyricsOffsetMs: Int,
    audioCategory: com.verse.music.domain.model.AudioCategory,
    classificationConfidence: com.verse.music.domain.model.ClassificationConfidence,
) = SongEntity(
    id = id,
    title = title,
    artist = artist,
    artistId = artistId,
    album = album,
    albumId = albumId,
    durationMs = durationMs,
    filePath = filePath,
    mimeType = mimeType,
    dateAdded = dateAdded,
    dateModified = dateModified,
    track = track,
    year = year,
    lyricsState = lyricsState.ordinal,
    customPosition = customPosition,
    replayGainDb = replayGainDb,
    lyricsOffsetMs = lyricsOffsetMs,
    genre = genre,
    audioCategory = audioCategory.ordinal,
    classificationConfidence = classificationConfidence.ordinal,
)
