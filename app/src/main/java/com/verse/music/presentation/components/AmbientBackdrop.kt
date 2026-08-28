package com.verse.music.presentation.components

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.BitmapImage
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Size
import androidx.compose.ui.unit.dp
import com.verse.music.core.util.stackBlur
import com.verse.music.presentation.theme.VerseColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext








@Composable
fun AmbientBackdrop(artworkUri: String?, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().background(VerseColors.Void)) {
        if (artworkUri != null) {
            if (Build.VERSION.SDK_INT >= 31) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(artworkUri)
                        .size(Size(512, 512))
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(25.dp),
                )
            } else {
                val context = LocalContext.current
                val blurred by produceState<ImageBitmap?>(initialValue = null, artworkUri) {
                    val result = context.imageLoader.execute(
                        ImageRequest.Builder(context)
                            .data(artworkUri)
                            .size(Size(256, 256))
                            .allowHardware(false)
                            .build(),
                    )
                    val bitmap = (result.image as? BitmapImage)?.bitmap ?: return@produceState
                    value = withContext(Dispatchers.Default) {
                        runCatching {
                            stackBlur(
                                bitmap.copy(android.graphics.Bitmap.Config.ARGB_8888, true),
                                25,
                            ).asImageBitmap()
                        }.getOrNull()
                    }
                }
                blurred?.let { image ->
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(VerseColors.SurfaceHigh, VerseColors.Void),
                    ),
                ),
            )
        }

        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to VerseColors.Void.copy(alpha = 0.55f),
                    0.55f to VerseColors.Void.copy(alpha = 0.80f),
                    1f to VerseColors.Void.copy(alpha = 0.95f),
                ),
            ),
        )
    }
}






@Composable
fun rememberArtworkColor(artworkUri: String?): Color? {
    val context = LocalContext.current
    val color by produceState<Color?>(initialValue = null, artworkUri) {
        value = null
        if (artworkUri == null) return@produceState
        val result = context.imageLoader.execute(
            ImageRequest.Builder(context)
                .data(artworkUri)
                .size(Size(96, 96))
                .allowHardware(false)
                .build(),
        )
        val bitmap = (result.image as? BitmapImage)?.bitmap ?: return@produceState
        value = withContext(Dispatchers.Default) {
            runCatching {
                val dominant = androidx.palette.graphics.Palette.from(bitmap)
                    .generate()
                    .getDominantColor(0)
                if (dominant == 0) null else Color(dominant)
            }.getOrNull()
        }
    }
    return color
}
