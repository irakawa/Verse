package com.verse.music.playback.dsd

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin












internal class DsdPcmConverter(
    private val channels: Int,
    inputRateBits: Int,
    private val lsbFirst: Boolean,
) {

    val decimationBits: Int = chooseDecimation(inputRateBits)
    val outputRate: Int = inputRateBits / decimationBits
    val stepBytes: Int = decimationBits / 8

    private val taps = minOf(MAX_TAPS, 16 * decimationBits)
    private val windowBytes = taps / 8
    private val tables = buildTables(taps, inputRateBits)

    private val history = Array(channels) { ByteArray(windowBytes) }
    private val writePos = IntArray(channels)
    private val pending = IntArray(channels)

    init {
        reset()
    }


    fun reset() {
        for (ch in 0 until channels) {
            history[ch].fill(DSD_SILENCE)
            writePos[ch] = 0
            pending[ch] = 0
        }
    }





    fun pushByte(ch: Int, byteValue: Int): Boolean {
        val h = history[ch]
        var p = writePos[ch]
        val normalized = if (lsbFirst) BIT_REVERSE[byteValue and 0xFF] else (byteValue and 0xFF)
        h[p] = normalized.toByte()
        p++
        if (p == windowBytes) p = 0
        writePos[ch] = p
        val pend = pending[ch] + 1
        if (pend < stepBytes) {
            pending[ch] = pend
            return false
        }
        pending[ch] = 0
        return true
    }


    fun sample(ch: Int): Float {
        val h = history[ch]
        var p = writePos[ch]
        var acc = 0f
        for (i in 0 until windowBytes) {
            acc += tables[i][h[p].toInt() and 0xFF]
            p++
            if (p == windowBytes) p = 0
        }
        return acc
    }

    private companion object {

        const val DSD_SILENCE: Byte = 0x55


        const val TARGET_OUTPUT_HZ = 88_200



        const val MAX_TAPS = 512

        const val CUTOFF_HZ = 24_000.0

        val BIT_REVERSE = IntArray(256) { v ->
            var b = v
            b = (b and 0xF0 shr 4) or (b and 0x0F shl 4)
            b = (b and 0xCC shr 2) or (b and 0x33 shl 2)
            b = (b and 0xAA shr 1) or (b and 0x55 shl 1)
            b
        }

        fun chooseDecimation(inputRateBits: Int): Int {

            var best = 32
            var bestDiff = Long.MAX_VALUE
            var d = 16
            while (d <= 512) {
                val out = inputRateBits / d
                val diff = abs(out.toLong() - TARGET_OUTPUT_HZ)
                if (diff < bestDiff) {
                    bestDiff = diff
                    best = d
                }
                d *= 2
            }
            return best
        }






        fun buildTables(taps: Int, inputRateBits: Int): Array<FloatArray> {
            val h = DoubleArray(taps)
            val fc = CUTOFF_HZ / inputRateBits
            val center = (taps - 1) / 2.0
            var sum = 0.0
            for (k in 0 until taps) {
                val x = k - center
                val sinc = if (x == 0.0) 2 * fc else sin(2 * PI * fc * x) / (PI * x)
                val blackman = 0.42 -
                    0.5 * cos(2 * PI * k / (taps - 1)) +
                    0.08 * cos(4 * PI * k / (taps - 1))
                h[k] = sinc * blackman
                sum += h[k]
            }
            for (k in 0 until taps) h[k] /= sum

            val windowBytes = taps / 8
            return Array(windowBytes) { i ->
                FloatArray(256) { b ->
                    var acc = 0.0
                    for (j in 0 until 8) {
                        val sign = if ((b shr (7 - j)) and 1 == 1) 1.0 else -1.0
                        acc += h[i * 8 + j] * sign
                    }
                    acc.toFloat()
                }
            }
        }
    }
}
