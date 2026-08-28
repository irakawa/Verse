package com.verse.music.playback

import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.verse.music.domain.repository.StatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch





class PlaybackStatsRecorder(
    private val stats: StatsRepository,
    private val scope: CoroutineScope,
) : Player.Listener {

    private var player: Player? = null
    private var currentMediaId: Long? = null
    private var currentDurationMs: Long = 0
    private var accumulatedMs: Long = 0
    private var playingSince: Long? = null

    fun attach(player: Player) {
        this.player = player
        player.addListener(this)
        currentMediaId = player.currentMediaItem?.mediaId?.toLongOrNull()
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) {
            playingSince = SystemClock.elapsedRealtime()
        } else {
            flushElapsed()
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {



        val wasPlaying = playingSince != null
        flushElapsed()
        commitIfListened()
        currentMediaId = mediaItem?.mediaId?.toLongOrNull()


        currentDurationMs = player?.duration?.takeIf { it > 0 } ?: 0
        accumulatedMs = 0

        if (wasPlaying) playingSince = SystemClock.elapsedRealtime()
    }

    override fun onPlaybackStateChanged(state: Int) {
        when (state) {
            Player.STATE_ENDED -> {
                flushElapsed()
                commitIfListened()
                accumulatedMs = 0
            }
            else -> Unit
        }
    }

    fun onDurationKnown(durationMs: Long) {
        if (durationMs > 0) currentDurationMs = durationMs
    }


    fun flushOnDestroy() {
        flushElapsed()
        commitIfListened()
        accumulatedMs = 0
    }

    private fun flushElapsed() {
        val since = playingSince ?: return
        accumulatedMs += SystemClock.elapsedRealtime() - since
        playingSince = null
    }

    private fun commitIfListened() {
        val id = currentMediaId ?: return
        val threshold = if (currentDurationMs > 0) {
            minOf(MIN_LISTEN_MS, (currentDurationMs * 3) / 10)
        } else {
            MIN_LISTEN_MS
        }
        if (accumulatedMs >= threshold) {


            scope.launch(NonCancellable) { stats.recordPlay(id) }
        }
    }

    private companion object {
        const val MIN_LISTEN_MS = 30_000L
    }
}
