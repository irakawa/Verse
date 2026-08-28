package com.verse.music.playback.dsd

import kotlin.math.abs
import kotlin.math.min










internal class DstDecoder(
    private val channels: Int,
    inputRateBits: Int,
) {
    class DstDecodeException(message: String) : Exception(message)


    val bitsPerFrame = inputRateBits / 75


    val outputBytes = bitsPerFrame / 8 * channels

    init {
        require(channels in 1..MAX_CHANNELS)
        require(bitsPerFrame % 8 == 0)
    }



    private lateinit var buf: ByteArray
    private var bufBits = 0
    private var bitPos = 0

    private fun readBit(): Int {
        if (bitPos >= bufBits) {




            bitPos++
            return 0
        }
        val b = (buf[bitPos ushr 3].toInt() ushr (7 - (bitPos and 7))) and 1
        bitPos++
        return b
    }

    private fun readBits(n: Int): Int {
        var v = 0
        repeat(n) { v = (v shl 1) or readBit() }
        return v
    }

    private fun readSignedBits(n: Int): Int {
        val v = readBits(n)
        return (v shl (32 - n)) shr (32 - n)
    }


    private fun readUrGolomb(k: Int): Int {
        var q = 0
        while (readBit() == 0) {
            q++
            if (q > MAX_GOLOMB_PREFIX) throw DstDecodeException("Golomb prefix overflow")
        }
        val rem = if (k > 0) readBits(k) else 0
        return (q shl k) + rem
    }

    private fun readSrGolomb(k: Int): Int {
        var v = readUrGolomb(k)
        if (v != 0 && readBit() == 1) v = -v
        return v
    }

    // ---- tablolar ----

    private class Table {
        var elements = 1
        val length = IntArray(MAX_ELEMENTS)
        val coeff = Array(MAX_ELEMENTS) { IntArray(128) }
    }

    private val fsets = Table()
    private val probs = Table()
    private val mapChToFelem = IntArray(MAX_CHANNELS)
    private val mapChToPelem = IntArray(MAX_CHANNELS)
    private val halfProb = IntArray(MAX_CHANNELS)


    private val filters = Array(MAX_ELEMENTS) { ShortArray(16 * 256) }

    private val statusLo = LongArray(MAX_CHANNELS)
    private val statusHi = LongArray(MAX_CHANNELS)

    private var acA = 0
    private var acC = 0

    private fun readMap(t: Table, map: IntArray) {
        t.elements = 1
        map[0] = 0
        if (readBit() == 0) {
            for (ch in 1 until channels) {
                val bits = log2i(t.elements) + 1
                val v = readBits(bits)
                map[ch] = v
                if (v == t.elements) {
                    t.elements++
                    if (t.elements >= MAX_ELEMENTS) throw DstDecodeException("Invalid map element count")
                } else if (v > t.elements) {
                    throw DstDecodeException("map indeksi")
                }
            }
        } else {
            map.fill(0, 0, channels)
        }
    }

    private fun readTable(
        t: Table,
        codePred: Array<IntArray>,
        lengthBits: Int,
        coeffBits: Int,
        isSigned: Boolean,
        offset: Int,
    ) {
        for (i in 0 until t.elements) {
            t.length[i] = readBits(lengthBits) + 1
            if (readBit() == 0) {
                for (j in 0 until t.length[i]) {
                    t.coeff[i][j] =
                        (if (isSigned) readSignedBits(coeffBits) else readBits(coeffBits)) + offset
                }
            } else {
                val method = readBits(2)
                if (method == 3) throw DstDecodeException("Unsupported table method")
                for (j in 0..method) {
                    t.coeff[i][j] =
                        (if (isSigned) readSignedBits(coeffBits) else readBits(coeffBits)) + offset
                }
                val lsbSize = readBits(3)
                for (j in method + 1 until t.length[i]) {
                    var x = 0
                    for (k in 0..method) x += codePred[method][k] * t.coeff[i][j - k - 1]
                    var c = readSrGolomb(lsbSize)
                    if (x >= 0) c -= (x + 4) / 8 else c += (-x + 3) / 8
                    if (!isSigned && (c < offset || c >= offset + (1 shl coeffBits))) {
                        throw DstDecodeException("Table coefficient out of range")
                    }
                    t.coeff[i][j] = c
                }
            }
        }
    }

    private fun acInit() {
        acA = 4095
        acC = readBits(12)
    }

    private fun acGet(p: Int): Int {
        val k = (acA ushr 8) or ((acA ushr 7) and 1)
        val q = k * p
        val aq = acA - q
        val e: Int
        if (acC < aq) {
            acA = aq
            e = 1
        } else {
            acA = q
            acC -= aq
            e = 0
        }
        if (acA < 2048) {
            val n = 11 - log2i(acA)
            acA = acA shl n
            acC = (acC shl n) or readBits(n)
        }
        return e
    }

    private fun buildFilters() {
        for (i in 0 until fsets.elements) {
            val length = fsets.length[i]
            val table = filters[i]
            for (j in 0 until 16) {
                val total = (length - j * 8).coerceIn(0, 8)
                val base = j shl 8
                for (k in 0 until 256) {
                    var v = 0L
                    for (l in 0 until total) {
                        v += (((k shr l) and 1) * 2 - 1) * fsets.coeff[i][j * 8 + l].toLong()
                    }
                    if (v.toShort().toLong() != v) throw DstDecodeException("Filter overflow")
                    table[base or k] = v.toShort()
                }
            }
        }
    }





    fun decode(frame: ByteArray, frameLength: Int, out: ByteArray) {
        if (frameLength <= 1) throw DstDecodeException("Frame is too short")
        buf = frame
        bufBits = frameLength shl 3
        bitPos = 0
        out.fill(0)

        if (readBit() == 0) {

            readBit()
            if (readBits(6) != 0) throw DstDecodeException("Invalid raw frame header")
            val n = min(frameLength - 1, out.size)
            System.arraycopy(frame, 1, out, 0, n)
            return
        }


                if (readBit() == 0) throw DstDecodeException("Different segmentation is unsupported")
        if (readBit() == 0) throw DstDecodeException("Per-channel segmentation is unsupported")
        if (readBit() == 0) throw DstDecodeException("Invalid segmentation end flag")


        val sameMap = readBit() == 1
        readMap(fsets, mapChToFelem)
        if (sameMap) {
            probs.elements = fsets.elements
            System.arraycopy(mapChToFelem, 0, mapChToPelem, 0, MAX_CHANNELS)
        } else {
            readMap(probs, mapChToPelem)
        }

        for (ch in 0 until channels) halfProb[ch] = readBit()

        readTable(fsets, FSETS_CODE_PRED, 7, 9, isSigned = true, offset = 0)
        readTable(probs, PROBS_CODE_PRED, 6, 7, isSigned = false, offset = 1)

        if (readBit() != 0) throw DstDecodeException("Invalid arithmetic coder start bit")
        acInit()
        buildFilters()

        for (ch in 0 until channels) {
            statusLo[ch] = STATUS_INIT
            statusHi[ch] = STATUS_INIT
        }

        acGet(probDstXBit(fsets.coeff[0][0]))

        for (i in 0 until bitsPerFrame) {
            val outIndex = (i ushr 3) * channels
            val outBit = 7 - (i and 7)
            for (ch in 0 until channels) {
                val felem = mapChToFelem[ch]
                val flt = filters[felem]
                val lo = statusLo[ch]
                val hi = statusHi[ch]

                var sum = 0
                sum += flt[(lo and 0xFF).toInt()].toInt()
                sum += flt[0x100 or ((lo ushr 8) and 0xFF).toInt()].toInt()
                sum += flt[0x200 or ((lo ushr 16) and 0xFF).toInt()].toInt()
                sum += flt[0x300 or ((lo ushr 24) and 0xFF).toInt()].toInt()
                sum += flt[0x400 or ((lo ushr 32) and 0xFF).toInt()].toInt()
                sum += flt[0x500 or ((lo ushr 40) and 0xFF).toInt()].toInt()
                sum += flt[0x600 or ((lo ushr 48) and 0xFF).toInt()].toInt()
                sum += flt[0x700 or ((lo ushr 56) and 0xFF).toInt()].toInt()
                sum += flt[0x800 or (hi and 0xFF).toInt()].toInt()
                sum += flt[0x900 or ((hi ushr 8) and 0xFF).toInt()].toInt()
                sum += flt[0xA00 or ((hi ushr 16) and 0xFF).toInt()].toInt()
                sum += flt[0xB00 or ((hi ushr 24) and 0xFF).toInt()].toInt()
                sum += flt[0xC00 or ((hi ushr 32) and 0xFF).toInt()].toInt()
                sum += flt[0xD00 or ((hi ushr 40) and 0xFF).toInt()].toInt()
                sum += flt[0xE00 or ((hi ushr 48) and 0xFF).toInt()].toInt()
                sum += flt[0xF00 or ((hi ushr 56) and 0xFF).toInt()].toInt()

                val predict = sum.toShort().toInt()

                val prob = if (halfProb[ch] == 0 || i >= fsets.length[felem]) {
                    val pelem = mapChToPelem[ch]
                    val index = min(abs(predict) shr 3, probs.length[pelem] - 1)
                    probs.coeff[pelem][index]
                } else {
                    128
                }

                val residual = acGet(prob)
                val v = ((predict shr 15) xor residual) and 1

                if (v != 0) {
                    out[outIndex + ch] = (out[outIndex + ch].toInt() or (1 shl outBit)).toByte()
                }

                statusHi[ch] = (hi shl 1) or (lo ushr 63)
                statusLo[ch] = (lo shl 1) or v.toLong()
            }
        }
    }

    private companion object {
        const val MAX_CHANNELS = 6
        const val MAX_ELEMENTS = 2 * MAX_CHANNELS
        const val MAX_GOLOMB_PREFIX = 1 shl 20
        const val STATUS_INIT = -0x5555555555555556L // her bayt 0xAA

        val FSETS_CODE_PRED = arrayOf(
            intArrayOf(-8),
            intArrayOf(-16, 8),
            intArrayOf(-9, -5, 6),
        )
        val PROBS_CODE_PRED = arrayOf(
            intArrayOf(-8),
            intArrayOf(-16, 8),
            intArrayOf(-24, 24, -8),
        )

        val BYTE_REVERSE = IntArray(256) { v ->
            var b = v
            b = (b and 0xF0 shr 4) or (b and 0x0F shl 4)
            b = (b and 0xCC shr 2) or (b and 0x33 shl 2)
            b = (b and 0xAA shr 1) or (b and 0x55 shl 1)
            b
        }

        fun probDstXBit(c: Int): Int = (BYTE_REVERSE[c and 127] shr 1) + 1

        fun log2i(v: Int): Int = 31 - Integer.numberOfLeadingZeros(v)
    }
}
