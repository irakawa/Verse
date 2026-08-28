package com.verse.music.presentation.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.graphics.withTranslation
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import coil3.BitmapImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Size
import com.verse.music.domain.model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton






@Singleton
class LyricsCardRenderer @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun render(song: Song, line: String): File? = withContext(Dispatchers.Default) {
        runCatching {
            val bitmap = createBitmap(WIDTH, HEIGHT)
            val canvas = Canvas(bitmap)
            canvas.drawColor(COLOR_VOID)


            val artwork = loadArtwork(song.artworkUri)
            val artSize = 560f
            val artLeft = (WIDTH - artSize) / 2f
            val artTop = 110f
            if (artwork != null) {
                drawRoundedBitmap(canvas, artwork, RectF(artLeft, artTop, artLeft + artSize, artTop + artSize), 32f)
            } else {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SURFACE }
                canvas.drawRoundRect(
                    RectF(artLeft, artTop, artLeft + artSize, artTop + artSize),
                    32f,
                    32f,
                    paint,
                )
            }


            val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_EMPHASIS
                textSize = 64f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val lyricLayout = StaticLayout.Builder
                .obtain(line, 0, line.length, lyricPaint, TEXT_WIDTH)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.25f)
                .setMaxLines(5)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .build()
            val lyricTop = artTop + artSize + 110f
            canvas.withTranslation((WIDTH - TEXT_WIDTH) / 2f, lyricTop) {
                lyricLayout.draw(this)
            }


            val ruleY = lyricTop + lyricLayout.height + 70f
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BRASS }
            canvas.drawRoundRect(
                RectF(WIDTH / 2f - 36f, ruleY, WIDTH / 2f + 36f, ruleY + 6f),
                3f,
                3f,
                rulePaint,
            )
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT
                textSize = 44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_SECONDARY
                textSize = 36f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(ellipsize(song.title, titlePaint), WIDTH / 2f, ruleY + 84f, titlePaint)
            canvas.drawText(ellipsize(song.artist, artistPaint), WIDTH / 2f, ruleY + 140f, artistPaint)


            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_BRASS
                textSize = 30f
                letterSpacing = 0.35f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("VERSE", WIDTH / 2f, HEIGHT - 64f, brandPaint)

            val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val out = File(shareDir, "lyric_card.png")
            out.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bitmap.recycle()
            artwork?.recycle()
            out
        }.getOrNull()
    }

    private fun ellipsize(text: String, paint: TextPaint): String =
        android.text.TextUtils.ellipsize(text, paint, TEXT_WIDTH.toFloat(), android.text.TextUtils.TruncateAt.END)
            .toString()

    private suspend fun loadArtwork(artworkUri: String): Bitmap? {
        val result = context.imageLoader.execute(
            ImageRequest.Builder(context)
                .data(artworkUri)
                .size(Size(640, 640))
                .allowHardware(false)
                .build(),
        )
        return (result.image as? BitmapImage)?.bitmap
    }

    private fun drawRoundedBitmap(canvas: Canvas, bitmap: Bitmap, target: RectF, radius: Float) {
        val shaderBitmap = bitmap.scale(
            target.width().toInt().coerceAtLeast(1),
            target.height().toInt().coerceAtLeast(1),
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(shaderBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.withTranslation(target.left, target.top) {
            drawRoundRect(RectF(0f, 0f, target.width(), target.height()), radius, radius, paint)
        }
        shaderBitmap.recycle()
    }


    private companion object {
        const val WIDTH = 1080
        const val HEIGHT = 1350
        const val TEXT_WIDTH = 920
        const val COLOR_VOID = 0xFF0A0A0F.toInt()
        const val COLOR_SURFACE = 0xFF1A1A24.toInt()
        const val COLOR_BRASS = 0xFFC9A84C.toInt()
        const val COLOR_TEXT = 0xFFE8E8F0.toInt()
        const val COLOR_TEXT_EMPHASIS = 0xFFF5F5FF.toInt()
        const val COLOR_TEXT_SECONDARY = 0xFF8A8AAA.toInt()
    }
}
