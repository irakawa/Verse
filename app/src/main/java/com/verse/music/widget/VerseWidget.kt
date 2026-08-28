package com.verse.music.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.BitmapImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Size
import com.verse.music.MainActivity
import com.verse.music.R
import com.verse.music.data.local.SettingsStore
import com.verse.music.data.local.WidgetPlayback
import com.verse.music.playback.PlaybackService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first






class VerseWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun settingsStore(): SettingsStore
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = EntryPointAccessors
            .fromApplication(context, WidgetEntryPoint::class.java)
            .settingsStore()
        val state = runCatching { settings.widgetState.first() }
            .getOrDefault(WidgetPlayback("", "", null, false))
        val artwork = loadArtwork(context, state.artUri)

        provideContent {
            WidgetContent(context, state, artwork)
        }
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
        return (result.image as? BitmapImage)?.bitmap
    }

    private companion object {
        const val ART_PX = 128
    }
}

@androidx.compose.runtime.Composable
private fun WidgetContent(context: Context, state: WidgetPlayback, artwork: Bitmap?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF15171D)))
            .cornerRadius(16.dp)
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        if (artwork != null) {
            Image(
                provider = ImageProvider(artwork),
                contentDescription = null,
                modifier = GlanceModifier.size(48.dp).cornerRadius(8.dp),
            )
        } else {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_note),
                contentDescription = null,
                modifier = GlanceModifier.size(48.dp),
            )
        }
        Column(
            modifier = GlanceModifier.defaultWeight().padding(horizontal = 12.dp),
        ) {
            Text(
                text = state.title.ifBlank { context.getString(R.string.app_name) },
                style = TextStyle(color = ColorProvider(Color(0xFFE8E8F0)), fontSize = 14.sp),
                maxLines = 1,
            )
            Text(
                text = state.artist,
                style = TextStyle(color = ColorProvider(Color(0xFF8A8AAA)), fontSize = 12.sp),
                maxLines = 1,
            )
        }
        WidgetButton(context, R.drawable.ic_widget_prev, PlaybackService.ACTION_WIDGET_PREV)
        Spacer(GlanceModifier.width(4.dp))
        WidgetButton(
            context,
            if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            PlaybackService.ACTION_WIDGET_TOGGLE,
        )
        Spacer(GlanceModifier.width(4.dp))
        WidgetButton(context, R.drawable.ic_widget_next, PlaybackService.ACTION_WIDGET_NEXT)
    }
}

@androidx.compose.runtime.Composable
private fun WidgetButton(context: Context, iconRes: Int, action: String) {
    Image(
        provider = ImageProvider(iconRes),
        contentDescription = null,
        modifier = GlanceModifier
            .size(36.dp)
            .clickable(
                actionStartService(
                    Intent(context, PlaybackService::class.java).setAction(action),
                ),
            ),
    )
}

class VerseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VerseWidget()
}
