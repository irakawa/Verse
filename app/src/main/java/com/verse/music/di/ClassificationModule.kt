package com.verse.music.di

import com.verse.music.data.classification.AudioSignalAnalyzer
import com.verse.music.data.classification.LocalAudioSignalAnalyzer
import com.verse.music.data.classification.LocalOstFingerprintMatcher
import com.verse.music.data.classification.OstFingerprintMatcher
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ClassificationModule {
    @Binds @Singleton
    abstract fun bindFingerprintMatcher(impl: LocalOstFingerprintMatcher): OstFingerprintMatcher

    @Binds @Singleton
    abstract fun bindSignalAnalyzer(impl: LocalAudioSignalAnalyzer): AudioSignalAnalyzer
}
