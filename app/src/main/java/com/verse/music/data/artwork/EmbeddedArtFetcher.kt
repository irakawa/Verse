package com.verse.music.data.artwork

import android.content.Context
import android.media.MediaMetadataRetriever
import coil3.ImageLoader
import coil3.Uri
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import okio.Buffer
import okio.FileSystem
import okio.buffer
import okio.source
import androidx.core.net.toUri
import java.net.URLDecoder










class EmbeddedArtFetcher(
    private val context: Context,
    private val data: Uri,
) : Fetcher {

    override suspend fun fetch(): FetchResult {



        val rawQuery = data.toString().substringAfter('?', "")
        val params = parseQuery(rawQuery)
        val path = params["path"]?.let { p ->
            runCatching { URLDecoder.decode(p, "UTF-8") }.getOrNull()
        }
        val albumId = params["album"]?.toLongOrNull()

        if (path != null) {
            embeddedPicture(path)?.let { bytes ->
                return SourceFetchResult(
                    source = ImageSource(Buffer().apply { write(bytes) }, FileSystem.SYSTEM),
                    mimeType = null,
                    dataSource = DataSource.DISK,
                )
            }
        }

        if (albumId != null) {
            val albumArt = "content://media/external/audio/albumart/$albumId".toUri()
            runCatching { context.contentResolver.openInputStream(albumArt) }
                .getOrNull()
                ?.let { input ->
                    return SourceFetchResult(
                        source = ImageSource(input.source().buffer(), FileSystem.SYSTEM),
                        mimeType = null,
                        dataSource = DataSource.DISK,
                    )
                }
        }

        error("No artwork for $data")
    }

    private fun embeddedPicture(path: String): ByteArray? = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(path)
            retriever.embeddedPicture
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()

    private fun parseQuery(query: String): Map<String, String> =
        query.split('&').mapNotNull { pair ->
            val i = pair.indexOf('=')
            if (i <= 0) null else pair.take(i) to pair.substring(i + 1)
        }.toMap()

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? =
            if (data.scheme == SCHEME) EmbeddedArtFetcher(context, data) else null
    }

    companion object {
        const val SCHEME = "verse-art"
    }
}
