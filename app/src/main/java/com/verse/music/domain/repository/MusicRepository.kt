package com.verse.music.domain.repository

import com.verse.music.domain.model.Album
import com.verse.music.domain.model.Artist
import com.verse.music.domain.model.ScanDiagnostics
import com.verse.music.domain.model.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface MusicRepository {

    fun songs(): Flow<List<Song>>

    fun search(query: String): Flow<List<Song>>


    fun searchLyrics(query: String): Flow<List<Song>>


    suspend fun setLyricsOffset(songId: Long, offsetMs: Int)





    suspend fun importLyrics(songId: Long, text: String): Boolean

    fun albums(): Flow<List<Album>>

    fun artists(): Flow<List<Artist>>

    fun songsByAlbum(albumId: Long): Flow<List<Song>>

    fun songsByArtist(artistId: Long): Flow<List<Song>>

    suspend fun songsByIds(ids: List<Long>): List<Song>


    suspend fun setCustomOrder(orderedIds: List<Long>)


    val isScanning: StateFlow<Boolean>


    val scanDiagnostics: StateFlow<ScanDiagnostics?>





    suspend fun rescan()
}
