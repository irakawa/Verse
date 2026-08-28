package com.verse.music

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.verse.music.core.perf.DeviceTierProvider
import com.verse.music.data.artwork.EmbeddedArtFetcher
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class VerseApp : Application(), SingletonImageLoader.Factory {

    @Inject
    lateinit var tierProvider: DeviceTierProvider

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {

                add(EmbeddedArtFetcher.Factory(this@VerseApp))
            }
            .memoryCache {
                MemoryCache.Builder()

                    .maxSizePercent(context, tierProvider.profile.memoryCachePercent)
                    .build()
            }
            .crossfade(true)
            .build()
}
