package com.verse.music.data.local

import android.content.ContentResolver
import android.net.Uri
import java.io.File
import java.io.InputStream


data class DsdInfo(
    val sampleRateBits: Int,
    val channels: Int,
    val durationMs: Long,
)







object DsdHeaderReader {

    private const val HEADER_BYTES = 256 * 1024

    fun read(file: File): DsdInfo? = runCatching {
        file.inputStream().use { parse(readUpTo(it)) }
    }.getOrNull()


    fun read(resolver: ContentResolver, uri: Uri): DsdInfo? = runCatching {
        resolver.openInputStream(uri)?.use { parse(readUpTo(it)) }
    }.getOrNull()

    private fun readUpTo(input: InputStream): ByteArray {
        val buf = ByteArray(HEADER_BYTES)
        var total = 0
        while (total < buf.size) {
            val r = input.read(buf, total, buf.size - total)
            if (r <= 0) break
            total += r
        }
        return if (total == buf.size) buf else buf.copyOf(total)
    }

    private fun parse(b: ByteArray): DsdInfo? {
        if (b.size < 16) return null
        return when {
            b[0] == D && b[1] == S && b[2] == D && b[3] == SPACE -> parseDsf(b)
            b[0] == 'F'.code.toByte() && b[1] == 'R'.code.toByte() &&
                b[2] == 'M'.code.toByte() && b[3] == '8'.code.toByte() -> parseDff(b)
            else -> null
        }
    }

    private fun parseDsf(b: ByteArray): DsdInfo? {


        if (b.size < 80) return null
        if (b[28] != 'f'.code.toByte() || b[31] != SPACE) return null
        val channels = leInt(b, 52)
        val rate = leInt(b, 56)
        val sampleCount = leLong(b, 64)
        if (channels !in 1..6 || rate < 2_000_000 || sampleCount <= 0) return null
        return DsdInfo(rate, channels, sampleCount * 1000 / rate)
    }

    private fun parseDff(b: ByteArray): DsdInfo? {
        if (b[12] != D || b[13] != S || b[14] != D || b[15] != SPACE) return null
        var rate = 0
        var channels = 0
        var dataBytes = 0L
        var dstDurationMs = 0L
        var uncompressed = true
        var pos = 16
        var chunksLeft = 64
        while (chunksLeft-- > 0 && pos + 12 <= b.size) {
            val id = String(b, pos, 4, Charsets.US_ASCII)
            val size = beLong(b, pos + 4)
            val payload = pos + 12
            when (id) {
                "PROP" -> {
                    var p = payload + 4 // 'SND '
                    val propEnd = (payload + size).coerceAtMost(b.size.toLong()).toInt()
                    while (p + 12 <= propEnd) {
                        val subId = String(b, p, 4, Charsets.US_ASCII)
                        val subSize = beLong(b, p + 4).toInt()
                        val sub = p + 12
                        when (subId) {
                            "FS  " -> rate = beInt(b, sub)
                            "CHNL" -> channels =
                                ((b[sub].toInt() and 0xFF) shl 8) or (b[sub + 1].toInt() and 0xFF)
                            "CMPR" -> uncompressed = String(b, sub, 4, Charsets.US_ASCII) == "DSD "
                        }
                        p = sub + subSize + (subSize and 1)
                    }
                }
                "DSD " -> dataBytes = size
                "DST " -> {

                    if (payload + 18 <= b.size &&
                        String(b, payload, 4, Charsets.US_ASCII) == "FRTE"
                    ) {
                        val frames = beInt(b, payload + 12)
                        val fr = ((b[payload + 16].toInt() and 0xFF) shl 8) or
                            (b[payload + 17].toInt() and 0xFF)
                        if (fr > 0 && frames > 0) dstDurationMs = frames * 1000L / fr
                    }
                    dataBytes = size
                }
            }
            if (dataBytes > 0) break
            pos = (payload + size + (size and 1)).toInt().coerceAtLeast(payload)
        }
        if (rate < 2_000_000 || channels !in 1..6 || dataBytes <= 0) return null
        val durationMs = when {
            dstDurationMs > 0 -> dstDurationMs
            uncompressed -> dataBytes * 8 / channels * 1000 / rate
            else -> return null
        }
        return DsdInfo(rate, channels, durationMs)
    }

    private val D = 'D'.code.toByte()
    private val S = 'S'.code.toByte()
    private val SPACE = ' '.code.toByte()

    private fun leInt(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 0xFF) or
            ((b[o + 1].toInt() and 0xFF) shl 8) or
            ((b[o + 2].toInt() and 0xFF) shl 16) or
            ((b[o + 3].toInt() and 0xFF) shl 24)

    private fun leLong(b: ByteArray, o: Int): Long {
        var v = 0L
        for (i in 7 downTo 0) v = (v shl 8) or (b[o + i].toLong() and 0xFF)
        return v
    }

    private fun beInt(b: ByteArray, o: Int): Int =
        ((b[o].toInt() and 0xFF) shl 24) or
            ((b[o + 1].toInt() and 0xFF) shl 16) or
            ((b[o + 2].toInt() and 0xFF) shl 8) or
            (b[o + 3].toInt() and 0xFF)

    private fun beLong(b: ByteArray, o: Int): Long {
        var v = 0L
        for (i in 0 until 8) v = (v shl 8) or (b[o + i].toLong() and 0xFF)
        return v
    }
}
