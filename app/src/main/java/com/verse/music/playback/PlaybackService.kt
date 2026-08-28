package com.verse.music.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorsFactory
import com.verse.music.playback.dsd.DsdExtractor
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.verse.music.MainActivity
import com.verse.music.domain.repository.StatsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import javax.inject.Inject









@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject lateinit var statsRepository: StatsRepository
    @Inject lateinit var audioSessionHolder: AudioSessionHolder

    private var mediaSession: MediaSession? = null
    private var statsRecorder: PlaybackStatsRecorder? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()

        val renderersFactory = DefaultRenderersFactory(this)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)



        val extractorsFactory = ExtractorsFactory {
            arrayOf<Extractor>(DsdExtractor()) + DefaultExtractorsFactory().createExtractors()
        }

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(this, extractorsFactory))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                 true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        val statsRecorder = PlaybackStatsRecorder(statsRepository, serviceScope)
        statsRecorder.attach(player)
        this.statsRecorder = statsRecorder

        audioSessionHolder.update(player.audioSessionId)
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                audioSessionHolder.update(audioSessionId)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    statsRecorder.onDurationKnown(player.duration)
                }
            }
        })

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = mediaSession?.player
        when (intent?.action) {
            ACTION_WIDGET_TOGGLE -> player?.run { if (isPlaying) pause() else play() }
            ACTION_WIDGET_NEXT -> player?.seekToNextMediaItem()
            ACTION_WIDGET_PREV -> player?.seekToPreviousMediaItem()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {


        statsRecorder?.flushOnDestroy()
        statsRecorder = null
        audioSessionHolder.clear()
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE = "com.verse.music.widget.TOGGLE"
        const val ACTION_WIDGET_NEXT = "com.verse.music.widget.NEXT"
        const val ACTION_WIDGET_PREV = "com.verse.music.widget.PREV"
    }
}
