package com.verse.music.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import coil3.BitmapImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Size
import com.verse.music.MainActivity
import com.verse.music.R
import com.verse.music.data.local.SettingsStore
import com.verse.music.data.local.WidgetPlayback
import com.verse.music.domain.model.AccentTheme
import com.verse.music.domain.model.ThemeMode
import com.verse.music.domain.model.ThemeScene
import com.verse.music.domain.model.WinterTint
import com.verse.music.domain.model.resolved
import com.verse.music.playback.PlayerConnection
import com.verse.music.presentation.theme.VersePalette
import com.verse.music.presentation.theme.paletteFor
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Random

class VerseWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun settingsStore(): SettingsStore
        fun playerConnection(): PlayerConnection
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = EntryPointAccessors
            .fromApplication(context, WidgetEntryPoint::class.java)
            .settingsStore()
        val initial = runCatching { settings.widgetState.first() }
            .getOrDefault(WidgetPlayback("", "", null, false))
        val initialScene = runCatching { settings.themeScene.first() }.getOrDefault(ThemeScene.WINTER)
        val initialMode = runCatching { settings.themeMode.first() }.getOrDefault(ThemeMode.DARK)
        val initialAccent = runCatching { settings.accentTheme.first() }.getOrDefault(AccentTheme.BRASS)
        val initialTint = runCatching { settings.winterTint.first() }.getOrDefault(WinterTint.ICE)

        provideContent {
            val state by settings.widgetState.collectAsState(initial = initial)
            val scene by settings.themeScene.collectAsState(initial = initialScene)
            val mode by settings.themeMode.collectAsState(initial = initialMode)
            val accent by settings.accentTheme.collectAsState(initial = initialAccent)
            val tint by settings.winterTint.collectAsState(initial = initialTint)
            val palette = remember(scene, mode, accent, tint) {
                val month = Calendar.getInstance().get(Calendar.MONTH) + 1
                paletteFor(scene.resolved(month), isDark(context, mode), accent, tint)
            }
            val size = LocalSize.current
            val backdrop by produceState<Bitmap?>(initialValue = null, size, palette) {
                value = withContext(Dispatchers.Default) {
                    runCatching { renderBackdrop(context, size, palette) }.getOrNull()
                }
            }
            val artwork by produceState<Bitmap?>(initialValue = null, state.artUri) {
                value = runCatching { loadArtwork(context, state.artUri) }.getOrNull()
            }
            WidgetContent(context, state, palette, backdrop, artwork, tall = size.height >= 110.dp)
        }
    }

    private fun isDark(context: Context, mode: ThemeMode): Boolean = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM ->
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
    }

    private suspend fun loadArtwork(context: Context, artUri: String?): Bitmap? {
        if (artUri == null) return null
        val result = context.imageLoader.execute(
            ImageRequest.Builder(context)
                .data(artUri)
                .size(Size(ART_PX, ART_PX))
                .allowHardware(false)
                .build(),
        )
        val source = (result.image as? BitmapImage)?.bitmap ?: return null
        return withContext(Dispatchers.Default) { rounded(source) }
    }

    private fun rounded(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        val output = createBitmap(side, side)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = side * 0.2f
        Canvas(output).drawRoundRect(RectF(0f, 0f, side.toFloat(), side.toFloat()), radius, radius, paint)
        return output
    }

    private fun renderBackdrop(context: Context, size: DpSize, palette: VersePalette): Bitmap {
        val density = context.resources.displayMetrics.density.coerceAtMost(MAX_BACKDROP_DENSITY)
        val width = (size.width.value * density).toInt().coerceIn(1, MAX_BACKDROP_PX)
        val height = (size.height.value * density).toInt().coerceIn(1, MAX_BACKDROP_PX)
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val radius = CORNER_DP * density
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            palette.skyTop.toArgb(), palette.skyBottom.toArgb(),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(bounds, radius, radius, paint)

        val clip = Path().apply { addRoundRect(bounds, radius, radius, Path.Direction.CW) }
        canvas.withClip(clip) {
            val glowRadius = width * 0.6f
            paint.shader = RadialGradient(
                width * 0.12f, 0f, glowRadius,
                palette.glowA.copy(alpha = palette.glowA.alpha * 0.75f).toArgb(), 0,
                Shader.TileMode.CLAMP,
            )
            drawRect(bounds, paint)
            paint.shader = RadialGradient(
                width * 0.95f, height.toFloat(), glowRadius * 0.8f,
                palette.glowB.copy(alpha = palette.glowB.alpha * 0.6f).toArgb(), 0,
                Shader.TileMode.CLAMP,
            )
            drawRect(bounds, paint)

            paint.shader = null
            val random = Random(palette.scene.ordinal + 5L)
            repeat(PARTICLES) {
                val depth = random.nextFloat()
                paint.color = palette.particle.copy(alpha = 0.16f + 0.4f * depth).toArgb()
                drawCircle(
                    random.nextFloat() * width,
                    random.nextFloat() * height,
                    (0.7f + 1.5f * depth) * density,
                    paint,
                )
            }
        }

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density
        paint.color = palette.textPrimary.copy(alpha = if (palette.isDark) 0.14f else 0.10f).toArgb()
        val inset = density / 2f
        canvas.drawRoundRect(
            RectF(inset, inset, width - inset, height - inset),
            radius - inset, radius - inset, paint,
        )
        return bitmap
    }

    private companion object {
        const val ART_PX = 192
        const val CORNER_DP = 24f
        const val MAX_BACKDROP_DENSITY = 2.5f
        const val MAX_BACKDROP_PX = 1400
        const val PARTICLES = 16
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    state: WidgetPlayback,
    palette: VersePalette,
    backdrop: Bitmap?,
    artwork: Bitmap?,
    tall: Boolean,
) {
    val root = GlanceModifier
        .fillMaxSize()
        .clickable(actionStartActivity<MainActivity>())
    Box(
        modifier = if (backdrop == null) root.background(ColorProvider(palette.surface)) else root,
        contentAlignment = Alignment.Center,
    ) {
        if (backdrop != null) {
            Image(
                provider = ImageProvider(backdrop),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize(),
            )
        }
        if (tall) {
            Column(GlanceModifier.fillMaxSize().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.fillMaxWidth()) {
                    Cover(artwork, palette, 56.dp)
                    Titles(context, state, palette, GlanceModifier.defaultWeight().padding(start = 14.dp))
                }
                Spacer(GlanceModifier.defaultWeight())
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = GlanceModifier.fillMaxWidth(),
                ) {
                    Controls(context, state, palette, gap = 22.dp)
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp),
            ) {
                Cover(artwork, palette, 46.dp)
                Titles(context, state, palette, GlanceModifier.defaultWeight().padding(horizontal = 12.dp))
                Controls(context, state, palette, gap = 4.dp)
            }
        }
    }
}

@Composable
private fun Cover(artwork: Bitmap?, palette: VersePalette, side: Dp) {
    if (artwork != null) {
        Image(
            provider = ImageProvider(artwork),
            contentDescription = null,
            modifier = GlanceModifier.size(side),
        )
    } else {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_note),
            contentDescription = null,
            colorFilter = ColorFilter.tint(ColorProvider(palette.accent)),
            modifier = GlanceModifier.size(side).padding(8.dp),
        )
    }
}

@Composable
private fun Titles(context: Context, state: WidgetPlayback, palette: VersePalette, modifier: GlanceModifier) {
    Column(modifier = modifier) {
        Text(
            text = state.title.ifBlank { context.getString(R.string.app_name) },
            style = TextStyle(
                color = ColorProvider(palette.textEmphasis),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
        if (state.artist.isNotBlank()) {
            Text(
                text = state.artist,
                style = TextStyle(color = ColorProvider(palette.textSecondary), fontSize = 12.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Controls(context: Context, state: WidgetPlayback, palette: VersePalette, gap: Dp) {
    WidgetButton(
        iconRes = R.drawable.ic_widget_prev,
        description = context.getString(R.string.previous),
        tint = palette.textPrimary,
        action = PlayerConnection.WIDGET_PREVIOUS,
    )
    Spacer(GlanceModifier.width(gap))
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier
            .size(44.dp)
            .clickable(widgetAction(PlayerConnection.WIDGET_TOGGLE)),
    ) {
        Image(
            provider = ImageProvider(R.drawable.widget_circle),
            contentDescription = null,
            colorFilter = ColorFilter.tint(ColorProvider(palette.accent)),
            modifier = GlanceModifier.size(44.dp),
        )
        Image(
            provider = ImageProvider(
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            ),
            contentDescription = context.getString(if (state.isPlaying) R.string.pause else R.string.play),
            colorFilter = ColorFilter.tint(ColorProvider(palette.onAccent)),
            modifier = GlanceModifier.size(24.dp),
        )
    }
    Spacer(GlanceModifier.width(gap))
    WidgetButton(
        iconRes = R.drawable.ic_widget_next,
        description = context.getString(R.string.next),
        tint = palette.textPrimary,
        action = PlayerConnection.WIDGET_NEXT,
    )
}

@Composable
private fun WidgetButton(iconRes: Int, description: String, tint: Color, action: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier.size(40.dp).clickable(widgetAction(action)),
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = description,
            colorFilter = ColorFilter.tint(ColorProvider(tint)),
            modifier = GlanceModifier.size(26.dp),
        )
    }
}

private fun widgetAction(action: String) =
    actionRunCallback<WidgetActionCallback>(actionParametersOf(WidgetActionKey to action))

private val WidgetActionKey = ActionParameters.Key<String>("action")

class WidgetActionCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val action = parameters[WidgetActionKey] ?: return
        val connection = EntryPointAccessors
            .fromApplication(context.applicationContext, VerseWidget.WidgetEntryPoint::class.java)
            .playerConnection()
        withContext(Dispatchers.Main) { connection.widgetAction(action) }
    }
}

class VerseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VerseWidget()
}
