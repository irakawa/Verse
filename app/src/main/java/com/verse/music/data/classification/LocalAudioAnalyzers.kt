package com.verse.music.data.classification

import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

/** Local OST database boundary. Empty databases truthfully produce no match. */
@Singleton
class LocalOstFingerprintMatcher @Inject constructor() : OstFingerprintMatcher {
    override fun matches(filePath: String, prioritize: Boolean): Boolean = false
}





@Singleton
class LocalAudioSignalAnalyzer @Inject constructor() : AudioSignalAnalyzer {
    override fun analyze(filePath: String): AudioSignals = runCatching {
        val file = File(filePath)
        if (!file.canRead() || !file.extension.equals("wav", true)) return AudioSignals()
        val bytes = file.inputStream().use { input ->
            val size = minOf(file.length(), MAX_BYTES.toLong()).toInt()
            val buffer = ByteArray(size)
            var offset = 0
            while (offset < size) {
                val count = input.read(buffer, offset, size - offset)
                if (count < 0) break
                offset += count
            }
            if (offset == size) buffer else buffer.copyOf(offset)
        }
        if (bytes.size < HEADER_BYTES + WINDOW_BYTES * 2) return AudioSignals()
        val start = bytes.copyOfRange(HEADER_BYTES, HEADER_BYTES + WINDOW_BYTES)
        val end = bytes.copyOfRange(bytes.size - WINDOW_BYTES, bytes.size)
        AudioSignals(loopBoundaryCorrelation = correlation(start, end))
    }.getOrDefault(AudioSignals())

    private fun correlation(a: ByteArray, b: ByteArray): Double {
        val count = minOf(a.size, b.size) / 2
        if (count == 0) return 0.0
        fun sample(bytes: ByteArray, i: Int): Double {
            val lo = bytes[i * 2].toInt() and 0xff
            val hi = bytes[i * 2 + 1].toInt()
            return ((hi shl 8) or lo).toShort().toDouble()
        }
        var meanA = 0.0
        var meanB = 0.0
        repeat(count) { i -> meanA += sample(a, i); meanB += sample(b, i) }
        meanA /= count
        meanB /= count
        var covariance = 0.0
        var varianceA = 0.0
        var varianceB = 0.0
        repeat(count) { i ->
            val da = sample(a, i) - meanA
            val db = sample(b, i) - meanB
            covariance += da * db
            varianceA += da * da
            varianceB += db * db
        }
        val denominator = sqrt(varianceA * varianceB)
        return if (denominator == 0.0) 0.0 else covariance / denominator
    }

    private companion object {
        const val HEADER_BYTES = 44
        const val WINDOW_BYTES = 17_640
        const val MAX_BYTES = 4 * 1024 * 1024
    }
}
