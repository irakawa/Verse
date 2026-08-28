package com.verse.music.playback.dsd

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import androidx.media3.common.DataReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt







class DsdExtractorTest {

    private val dsdRate = 2_822_400
    private val toneHz = 1_000.0
    private val amplitude = 0.5
    private val seconds = 0.5

    @Test
    fun `dsf lsb-first stereo sine decodes at correct frequency and amplitude`() {
        val bits = modulate()
        val file = buildDsf(bits, lsbFirst = true)
        val samples = runExtractor(file)
        verifyTone(samples)
    }

    @Test
    fun `dff msb-first stereo sine decodes at correct frequency and amplitude`() {
        val bits = modulate()
        val file = buildDff(bits)
        val samples = runExtractor(file)
        verifyTone(samples)
    }




    private fun modulate(): ByteArray {
        val totalBits = (dsdRate * seconds).toInt()
        val bytes = ByteArray(totalBits / 8)
        var integrator = 0.0
        var y = 1.0
        for (i in 0 until totalBits) {
            val x = amplitude * sin(2 * PI * toneHz * i / dsdRate)
            integrator += x - y
            y = if (integrator >= 0) 1.0 else -1.0
            if (y > 0) {
                val byteIndex = i / 8
                val bitInByte = i % 8
                bytes[byteIndex] = (bytes[byteIndex].toInt() or (1 shl (7 - bitInByte))).toByte()
            }
        }
        return bytes
    }

    private fun reverseBits(b: Int): Int {
        var v = b and 0xFF
        v = (v and 0xF0 shr 4) or (v and 0x0F shl 4)
        v = (v and 0xCC shr 2) or (v and 0x33 shl 2)
        v = (v and 0xAA shr 1) or (v and 0x55 shl 1)
        return v
    }



    private fun buildDsf(channelBits: ByteArray, lsbFirst: Boolean): ByteArray {
        val blockSize = 4096
        val channels = 2
        val perChannel = channelBits.copyOf(
            (channelBits.size + blockSize - 1) / blockSize * blockSize,
        )
        val stored = if (lsbFirst) {
            ByteArray(perChannel.size) { reverseBits(perChannel[it].toInt()).toByte() }
        } else {
            perChannel
        }
        val blocks = stored.size / blockSize
        val dataBytes = blocks * blockSize * channels
        val out = ByteArrayOutputStream()
        val dos = DataOutputStream(out)
        // "DSD " chunk
        dos.writeBytes("DSD ")
        dos.writeLongLe(28)
        dos.writeLongLe((28 + 52 + 12 + dataBytes).toLong())
        dos.writeLongLe(0)
        // "fmt "
        dos.writeBytes("fmt ")
        dos.writeLongLe(52)
        dos.writeIntLe(1)
        dos.writeIntLe(0)
        dos.writeIntLe(2)
        dos.writeIntLe(channels)
        dos.writeIntLe(dsdRate)
        dos.writeIntLe(if (lsbFirst) 1 else 8)
        dos.writeLongLe(channelBits.size * 8L)
        dos.writeIntLe(blockSize)
        dos.writeIntLe(0) // reserved
        // "data"
        dos.writeBytes("data")
        dos.writeLongLe(12L + dataBytes)
        for (b in 0 until blocks) {
            repeat(channels) {
                dos.write(stored, b * blockSize, blockSize)
            }
        }
        return out.toByteArray()
    }

    private fun buildDff(channelBits: ByteArray): ByteArray {
        val channels = 2
        val out = ByteArrayOutputStream()
        val dos = DataOutputStream(out)
        val prop = ByteArrayOutputStream()
        val pd = DataOutputStream(prop)
        pd.writeBytes("SND ")
        pd.writeBytes("FS  "); pd.writeLong(4); pd.writeInt(dsdRate)
        pd.writeBytes("CHNL"); pd.writeLong(2 + 8); pd.writeShort(channels)
        pd.writeBytes("SLFT"); pd.writeBytes("SRGT")
        pd.writeBytes("CMPR"); pd.writeLong(4); pd.writeBytes("DSD ")
        val propBytes = prop.toByteArray()
        val dataBytes = channelBits.size * channels

        dos.writeBytes("FRM8")
        dos.writeLong((4 + 12 + propBytes.size + 12 + dataBytes).toLong())
        dos.writeBytes("DSD ")
        dos.writeBytes("PROP")
        dos.writeLong(propBytes.size.toLong())
        dos.write(propBytes)
        dos.writeBytes("DSD ")
        dos.writeLong(dataBytes.toLong())
        for (i in channelBits.indices) {
            repeat(channels) { dos.write(channelBits[i].toInt()) }
        }
        return out.toByteArray()
    }

    private fun DataOutputStream.writeIntLe(v: Int) {
        write(v); write(v shr 8); write(v shr 16); write(v shr 24)
    }

    private fun DataOutputStream.writeLongLe(v: Long) {
        for (i in 0 until 8) write((v shr (8 * i)).toInt())
    }



    private class ByteArrayReader(private val data: ByteArray) : DataReader {
        var position = 0
        override fun read(target: ByteArray, offset: Int, length: Int): Int {
            if (position >= data.size) return C.RESULT_END_OF_INPUT
            val n = minOf(length, data.size - position)
            System.arraycopy(data, position, target, offset, n)
            position += n
            return n
        }
    }

    private class CollectingTrackOutput : TrackOutput {
        var format: Format? = null
        val pcm = ByteArrayOutputStream()
        override fun format(format: Format) { this.format = format }
        override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) {
            pcm.write(data.data, data.position, length)
            data.skipBytes(length)
        }
        override fun sampleData(
            input: DataReader,
            length: Int,
            allowEndOfInput: Boolean,
            sampleDataPart: Int,
        ): Int {
            val buf = ByteArray(length)
            var got = 0
            while (got < length) {
                val r = input.read(buf, got, length - got)
                if (r == C.RESULT_END_OF_INPUT) break
                got += r
            }
            pcm.write(buf, 0, got)
            return got
        }
        override fun sampleMetadata(
            timeUs: Long,
            flags: Int,
            size: Int,
            offset: Int,
            cryptoData: TrackOutput.CryptoData?,
        ) = Unit
    }

    private class FakeOutput : ExtractorOutput {
        val track = CollectingTrackOutput()
        var seekMap: SeekMap? = null
        override fun track(id: Int, type: Int): TrackOutput = track
        override fun endTracks() = Unit
        override fun seekMap(seekMap: SeekMap) { this.seekMap = seekMap }
    }

    private fun runExtractor(file: ByteArray): Pair<Format, FloatArray> {
        val extractor = DsdExtractor()
        val output = FakeOutput()
        extractor.init(output)
        var reader = ByteArrayReader(file)
        var input = DefaultExtractorInput(reader, 0, file.size.toLong())
        assertTrue("sniff failed", extractor.sniff(input))
        val holder = PositionHolder()
        while (true) {
            when (val result = extractor.read(input, holder)) {
                Extractor.RESULT_END_OF_INPUT -> break
                Extractor.RESULT_SEEK -> {

                    reader = ByteArrayReader(file)
                    reader.position = holder.position.toInt()
                    input = DefaultExtractorInput(reader, holder.position, file.size.toLong())
                }
                else -> assertEquals(Extractor.RESULT_CONTINUE, result)
            }
        }
        val bytes = output.track.pcm.toByteArray()
        val floats = FloatArray(bytes.size / 4) { i ->
            val o = i * 4
            Float.fromBits(
                (bytes[o].toInt() and 0xFF) or
                    ((bytes[o + 1].toInt() and 0xFF) shl 8) or
                    ((bytes[o + 2].toInt() and 0xFF) shl 16) or
                    ((bytes[o + 3].toInt() and 0xFF) shl 24),
            )
        }
        val format = requireNotNull(output.track.format) { "format was not published" }
        return format to floats
    }

    @Test
    fun `real DST sample decodes 40 frames with reasonable PCM statistics`() {
        val res = requireNotNull(javaClass.classLoader?.getResourceAsStream("dst_sample.dff")) {
            "dst_sample.dff test resource is missing"
        }.readBytes()
        val (format, samples) = runExtractor(res)
        assertEquals(2, format.channelCount)
        assertEquals(88_200, format.sampleRate)

        assertEquals(40 * 1176 * 2, samples.size)

        var peak = 0f
        var sumSq = 0.0
        for (v in samples) {
            val a = abs(v)
            if (a > peak) peak = a
            sumSq += v.toDouble() * v
        }
        val rms = sqrt(sumSq / samples.size)
        assertTrue("output appears silent: rms=$rms", rms > 1e-4)
        assertTrue("output appears clipped: peak=$peak", peak < 1.4f)


        val outFile = java.io.File("build/dst_decoded_f32le.raw")
        outFile.parentFile.mkdirs()
        java.io.DataOutputStream(outFile.outputStream().buffered()).use { d ->
            for (v in samples) {
                val b = java.lang.Float.floatToIntBits(v)
                d.write(b); d.write(b shr 8); d.write(b shr 16); d.write(b shr 24)
            }
        }
    }



    private fun verifyTone(result: Pair<Format, FloatArray>) {
        val (format, interleaved) = result
        assertEquals(2, format.channelCount)
        assertEquals(88_200, format.sampleRate)
        assertEquals(C.ENCODING_PCM_FLOAT, format.pcmEncoding)
        assertTrue("too few samples: ${interleaved.size}", interleaved.size > 40_000)


        val left = FloatArray(interleaved.size / 2) { interleaved[it * 2] }
        val trimmed = left.copyOfRange(2_000, left.size - 2_000)


        var crossings = 0
        for (i in 1 until trimmed.size) {
            if (trimmed[i - 1] <= 0f && trimmed[i] > 0f) crossings++
        }
        val durationSec = trimmed.size / 88_200.0
        val measuredHz = crossings / durationSec
        assertTrue("frequency drifted: $measuredHz Hz", abs(measuredHz - toneHz) < 25)


        var sumSq = 0.0
        for (v in trimmed) sumSq += v * v
        val rms = sqrt(sumSq / trimmed.size)
        val expected = amplitude / sqrt(2.0)
        assertTrue("RMS drifted: $rms (expected ~$expected)", abs(rms - expected) < expected * 0.2)
    }
}
