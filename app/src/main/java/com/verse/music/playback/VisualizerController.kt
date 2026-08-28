package com.verse.music.playback

import android.media.audiofx.Visualizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt








private class BeatDetector {
    private val history = FloatArray(43)
    private var idx = 0
    private var filled = 0
    fun process(amplitude: Float): Boolean {
        val avg = history.average().toFloat()
        history[idx] = amplitude
        idx = (idx + 1) % history.size
        if (filled < history.size) {


            filled++
            return false
        }
        return amplitude > avg * 1.3f && amplitude > 0.15f
    }

    fun reset() {
        history.fill(0f)
        idx = 0
        filled = 0
    }
}

@Singleton
class VisualizerController @Inject constructor(
    private val sessions: AudioSessionHolder,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var attachJob: Job? = null


    @Volatile
    private var visualizer: Visualizer? = null

    private val smoothed = FloatArray(BAND_COUNT)
    private val _bands = MutableStateFlow(FloatArray(BAND_COUNT))


    val bands: StateFlow<FloatArray> = _bands.asStateFlow()



    private val beatDetector = BeatDetector()

    private val _amplitude = MutableStateFlow(0f)

    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _beatTick = MutableStateFlow(0)

    val beatTick: StateFlow<Int> = _beatTick.asStateFlow()


    fun start() {
        if (attachJob != null) return
        attachJob = scope.launch {
            sessions.sessionId.collect { id ->
                detach()
                if (id != null) attach(id)
            }
        }
    }

    fun stop() {
        attachJob?.cancel()
        attachJob = null
        detach()
        smoothed.fill(0f)
        _bands.value = FloatArray(BAND_COUNT)
        _amplitude.value = 0f
    }

    private fun attach(sessionId: Int) {
        runCatching {


            val v = Visualizer(sessionId)
            try {
                v.captureSize = CAPTURE_SIZE
                v.setDataCaptureListener(
                    captureListener,
                    Visualizer.getMaxCaptureRate(),
                    /* waveform = */ true,
                    /* fft = */ true,
                )
                v.enabled = true
            } catch (t: Throwable) {
                runCatching { v.release() }
                throw t
            }
            visualizer = v
        }.onFailure { visualizer = null }
    }

    private fun detach() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null

        beatDetector.reset()
    }

    private val captureListener = object : Visualizer.OnDataCaptureListener {
        override fun onWaveFormDataCapture(v: Visualizer, waveform: ByteArray, rate: Int) {
            if (visualizer == null) return




            var peak = 0
            for (b in waveform) {
                val d = abs((b.toInt() and 0xFF) - 128)
                if (d > peak) peak = d
            }
            val amp = min(peak, 127) / 127f
            _amplitude.value = amp
            if (beatDetector.process(amp)) _beatTick.value = _beatTick.value + 1
        }

        override fun onFftDataCapture(v: Visualizer, fft: ByteArray, samplingRate: Int) {
            if (visualizer == null) return
            val bins = fft.size / 2
            if (bins < 4) return
            val out = FloatArray(BAND_COUNT)
            val logLo = ln(2.0)
            val logHi = ln((bins - 1).toDouble())
            for (b in 0 until BAND_COUNT) {
                val from = exp(logLo + (logHi - logLo) * b / BAND_COUNT).toInt()
                val to = max(from + 1, exp(logLo + (logHi - logLo) * (b + 1) / BAND_COUNT).toInt())
                var sum = 0f
                for (k in from until min(to, bins)) {
                    val re = fft[2 * k].toFloat()
                    val im = fft[2 * k + 1].toFloat()
                    sum += sqrt(re * re + im * im) / 128f
                }
                val avg = sum / (to - from)

                val level = (ln(1f + avg * 9f) / ln(10f)).coerceIn(0f, 1f)

                smoothed[b] = max(level, smoothed[b] * DECAY)
                out[b] = smoothed[b]
            }
            _bands.value = out
        }
    }

    companion object {
        const val BAND_COUNT = 42
        private const val CAPTURE_SIZE = 512
        private const val DECAY = 0.82f
    }
}
