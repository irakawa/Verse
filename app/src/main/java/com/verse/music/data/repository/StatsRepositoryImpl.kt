package com.verse.music.data.repository

import com.verse.music.data.db.FavoriteEntity
import com.verse.music.data.db.PlayHistoryEntity
import com.verse.music.data.db.SongEntity
import com.verse.music.data.db.StatsDao
import com.verse.music.data.db.orUnknown
import com.verse.music.data.db.toDomain
import com.verse.music.domain.model.AlbumPlays
import com.verse.music.domain.model.ArtistPlays
import com.verse.music.domain.model.Song
import com.verse.music.domain.model.SongPlays
import com.verse.music.domain.model.StatsSummary
import com.verse.music.domain.repository.StatsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StatsRepositoryImpl @Inject constructor(
    private val dao: StatsDao,
) : StatsRepository {

    override fun favoriteSongs(): Flow<List<Song>> =
        dao.favoriteSongs().map { list -> list.map(SongEntity::toDomain) }.distinctUntilChanged()

    override fun favoriteIds(): Flow<Set<Long>> =
        dao.favoriteIds().map { it.toSet() }.distinctUntilChanged()

    override fun isFavorite(songId: Long): Flow<Boolean> =
        dao.isFavorite(songId).distinctUntilChanged()

    override suspend fun toggleFavorite(songId: Long) = withContext(Dispatchers.IO) {
        if (dao.isFavorite(songId).first()) {
            dao.removeFavorite(songId)
        } else {
            dao.addFavorite(FavoriteEntity(songId, System.currentTimeMillis()))
        }
    }

    override suspend fun recordPlay(songId: Long) = withContext(Dispatchers.IO) {
        dao.recordPlay(PlayHistoryEntity(songId = songId, playedAt = System.currentTimeMillis()))
    }

    override fun recentlyPlayed(limit: Int): Flow<List<Song>> =
        dao.recentlyPlayed(limit).map { list -> list.map(SongEntity::toDomain) }.distinctUntilChanged()

    override fun mostPlayed(limit: Int): Flow<List<Song>> =
        dao.mostPlayed(limit).map { list -> list.map(SongEntity::toDomain) }.distinctUntilChanged()

    override fun recentlyAdded(limit: Int): Flow<List<Song>> =
        dao.recentlyAdded(limit).map { list -> list.map(SongEntity::toDomain) }.distinctUntilChanged()

    override fun neverPlayed(limit: Int): Flow<List<Song>> =
        dao.neverPlayed(limit).map { list -> list.map(SongEntity::toDomain) }.distinctUntilChanged()



    override fun summary(since: Long): Flow<StatsSummary> =
        dao.statsSummary(since)
            .map { StatsSummary(it.totalPlays, it.distinctSongs, it.listenedMs) }
            .distinctUntilChanged()

    override fun topSongs(since: Long, limit: Int): Flow<List<SongPlays>> =
        dao.topSongs(since, limit)
            .map { rows -> rows.map { SongPlays(it.song.toDomain(), it.plays) } }
            .distinctUntilChanged()

    override fun topArtists(since: Long, limit: Int): Flow<List<ArtistPlays>> =
        dao.topArtists(since, limit)
            .map { rows -> rows.map { ArtistPlays(it.artistId, it.name.orUnknown(Song.UNKNOWN_ARTIST), it.plays) } }
            .distinctUntilChanged()

    override fun topAlbums(since: Long, limit: Int): Flow<List<AlbumPlays>> =
        dao.topAlbums(since, limit)
            .map { rows -> rows.map { AlbumPlays(
                        it.albumId,
                        it.title.orUnknown(Song.UNKNOWN_ALBUM),
                        it.artist.orUnknown(Song.UNKNOWN_ARTIST),
                        it.plays,
                    ) } }
            .distinctUntilChanged()
}
