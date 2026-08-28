package com.verse.music.di

import com.verse.music.data.repository.LyricsRepositoryImpl
import com.verse.music.data.repository.MusicRepositoryImpl
import com.verse.music.data.repository.PlaylistRepositoryImpl
import com.verse.music.data.repository.StatsRepositoryImpl
import com.verse.music.domain.repository.LyricsRepository
import com.verse.music.domain.repository.MusicRepository
import com.verse.music.domain.repository.PlaylistRepository
import com.verse.music.domain.repository.StatsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMusicRepository(impl: MusicRepositoryImpl): MusicRepository

    @Binds
    @Singleton
    abstract fun bindLyricsRepository(impl: LyricsRepositoryImpl): LyricsRepository

    @Binds
    @Singleton
    abstract fun bindPlaylistRepository(impl: PlaylistRepositoryImpl): PlaylistRepository

    @Binds
    @Singleton
    abstract fun bindStatsRepository(impl: StatsRepositoryImpl): StatsRepository
}
