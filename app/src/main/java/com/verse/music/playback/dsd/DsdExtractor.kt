package com.verse.music.playback.dsd

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.ParserException
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SeekPoint
import androidx.media3.extractor.TrackOutput












@androidx.annotation.OptIn(UnstableApi::class)
class DsdExtractor : Extractor {

    private enum class Container { DSF, DFF }

    private lateinit var output: ExtractorOutput
    private lateinit var track: TrackOutput

    private var state = STATE_HEADER
    private var container = Container.DSF


    private var channels = 0
    private var inputRateBits = 0
    private var lsbFirst = false
    private var blockSize = 0
    private var dataStart = 0L
    private var dataEnd = 0L
    private var totalFrames = 0L
    private var dsfSampleCountBits = 0L

    // DFF/DST durumu
    private var dffCmprFourCc = DFF_DSD_TYPE
    private var dstMode = false
    private var dstNumFrames = 0
    private var dstDecoder: DstDecoder? = null
    private var dstFrameOffsets = LongArray(0)
    private var dstFrameSizes = IntArray(0)
    private var dstFrameCount = 0
    private var dstNextFrame = 0
    private var dstPayloadBuf = ByteArray(0)
    private var dstDsdBuf = ByteArray(0)

    private var converter: DsdPcmConverter? = null
    private var groupBuf = ByteArray(0)
    private var outBuf = ParsableByteArray(0)

    override fun sniff(input: ExtractorInput): Boolean {
        val scratch = ParsableByteArray(16)
        if (!input.peekFully(scratch.data, 0, 16,  true)) return false
        return when (scratch.readInt()) {
            DSF_MAGIC -> true
            DFF_FRM8 -> {
                scratch.skipBytes(8)
                scratch.readInt() == DFF_DSD_TYPE
            }
            else -> false
        }
    }

    override fun init(output: ExtractorOutput) {
        this.output = output
        track = output.track(0, C.TRACK_TYPE_AUDIO)
        output.endTracks()
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        return when (state) {
            STATE_HEADER -> {
                parseHeader(input)
                state = if (dstMode) STATE_DST_INDEX else STATE_DATA
                Extractor.RESULT_CONTINUE
            }
            STATE_DST_INDEX -> indexDstFrames(input, seekPosition)
            else -> if (dstMode) readDstFrame(input, seekPosition) else readData(input)
        }
    }

    override fun seek(position: Long, timeUs: Long) {
        if (position == 0L) {
            state = STATE_HEADER
            dstMode = false
            dstFrameCount = 0
        } else if (dstMode && dstFrameCount > 0) {
            var idx = java.util.Arrays.binarySearch(dstFrameOffsets, 0, dstFrameCount, position)
            if (idx < 0) idx = -idx - 1
            dstNextFrame = idx.coerceIn(0, dstFrameCount - 1)
        }
        converter?.reset()
    }

    override fun release() = Unit

    // ---- Header ----

    private fun parseHeader(input: ExtractorInput) {
        val magic = ParsableByteArray(4)
        input.readFully(magic.data, 0, 4)
        when (magic.readInt()) {
            DSF_MAGIC -> parseDsfHeader(input)
            DFF_FRM8 -> parseDffHeader(input)
            else -> throw ParserException.createForMalformedContainer("DSD magic yok", null)
        }

        val conv = DsdPcmConverter(channels, inputRateBits, lsbFirst)
        converter = conv
        track.format(
            Format.Builder()
                .setSampleMimeType(MimeTypes.AUDIO_RAW)
                .setPcmEncoding(C.ENCODING_PCM_FLOAT)
                .setChannelCount(channels)
                .setSampleRate(conv.outputRate)
                .build(),
        )

        if (dstMode) {
            val dec = DstDecoder(channels, inputRateBits)
            dstDecoder = dec
            totalFrames = dstNumFrames.toLong() * (dec.bitsPerFrame / conv.decimationBits)
            dstDsdBuf = ByteArray(dec.outputBytes)
            outBuf = ParsableByteArray(dec.bitsPerFrame / conv.decimationBits * channels * 4)

            return
        }

        totalFrames = if (container == Container.DSF) {
            dsfSampleCountBits / conv.decimationBits
        } else {
            (dataEnd - dataStart) * 8 / channels / conv.decimationBits
        }

        val bytesPerGroup: Int
        val framesPerGroup: Long
        if (container == Container.DSF) {
            bytesPerGroup = blockSize * channels
            framesPerGroup = (blockSize / conv.stepBytes).toLong()
        } else {
            framesPerGroup = DFF_FRAMES_PER_READ
            bytesPerGroup = (framesPerGroup * conv.stepBytes * channels).toInt()
        }
        groupBuf = ByteArray(bytesPerGroup)
        outBuf = ParsableByteArray(framesPerGroup.toInt() * channels * 4)

        val durationUs = totalFrames * C.MICROS_PER_SECOND / conv.outputRate
        output.seekMap(DsdSeekMap(durationUs, bytesPerGroup, framesPerGroup, conv.outputRate))
    }


    private fun parseDsfHeader(input: ExtractorInput) {
        container = Container.DSF
        val scratch = ParsableByteArray(76)

        input.readFully(scratch.data, 0, 76)
        scratch.setPosition(24)
        if (scratch.readInt() != FMT_MAGIC) {
            throw ParserException.createForMalformedContainer("DSF fmt yok", null)
        }
        scratch.skipBytes(8) // chunk boyutu (52)
        scratch.skipBytes(4)
        val formatId = scratch.readLittleEndianInt()
        if (formatId != 0) {
            throw ParserException.createForUnsupportedContainerFeature("DSF: only raw DSD is supported")
        }
        scratch.skipBytes(4)
        channels = scratch.readLittleEndianInt()
        inputRateBits = scratch.readLittleEndianInt()
        val bitsPerSample = scratch.readLittleEndianInt()
        lsbFirst = bitsPerSample == 1
        val sampleCountBits = scratch.readLittleEndianLong()
        blockSize = scratch.readLittleEndianInt()
        validateStream()
        if (blockSize !in 32..MAX_BLOCK_SIZE) {
            throw ParserException.createForMalformedContainer("DSF blok boyutu: $blockSize", null)
        }

        val dataHeader = ParsableByteArray(12)
        input.readFully(dataHeader.data, 0, 12)
        if (dataHeader.readInt() != DATA_MAGIC) {
            throw ParserException.createForMalformedContainer("DSF data yok", null)
        }
        val dataChunkSize = dataHeader.readLittleEndianLong()
        dataStart = input.position
        dataEnd = dataStart + (dataChunkSize - 12).coerceAtLeast(0)
        dsfSampleCountBits = sampleCountBits
    }


    private fun parseDffHeader(input: ExtractorInput) {
        container = Container.DFF
        val scratch = ParsableByteArray(12)
        input.readFully(scratch.data, 0, 12)
        scratch.setPosition(8)
        if (scratch.readInt() != DFF_DSD_TYPE) {
            throw ParserException.createForMalformedContainer("DFF type is not DSD", null)
        }

        while (true) {
            val chunkHeader = ParsableByteArray(12)
            input.readFully(chunkHeader.data, 0, 12)
            val id = chunkHeader.readInt()
            val size = chunkHeader.readLong()
            when (id) {
                DFF_PROP -> parseDffProp(input, size)
                DFF_DSD_TYPE -> {
                    requireStreamKnown()
                    lsbFirst = false
                    dataStart = input.position
                    dataEnd = dataStart + size
                    return
                }
                DFF_DST -> {
                    requireStreamKnown()
                    lsbFirst = false
                    parseDstChunk(input, size)
                    return
                }
                else -> skipPadded(input, size)
            }
        }
    }


    private fun parseDstChunk(input: ExtractorInput, chunkSize: Long) {
        val payloadStart = input.position
        val frte = ParsableByteArray(18)
        input.readFully(frte.data, 0, 18)
        if (frte.readInt() != DFF_FRTE) {
            throw ParserException.createForMalformedContainer("DST: FRTE yok", null)
        }
        val frteSize = frte.readLong()
        dstNumFrames = frte.readInt()
        val frameRate = frte.readShort().toInt()
        if (frameRate != DST_FRAME_RATE) {
            throw ParserException.createForUnsupportedContainerFeature("Unsupported DST frame rate: $frameRate")
        }
        if (dstNumFrames <= 0) {
            throw ParserException.createForMalformedContainer("Invalid DST frame count", null)
        }
        val extra = frteSize + (frteSize and 1) - 6
        if (extra > 0) input.skipFully(extra.toInt())
        dstMode = true
        dataStart = input.position
        dataEnd = payloadStart + chunkSize
    }

    private fun parseDffProp(input: ExtractorInput, propSize: Long) {
        if (propSize < 4 || propSize > MAX_PROP_BYTES) {
            throw ParserException.createForMalformedContainer("DFF PROP boyutu: $propSize", null)
        }
        val prop = ParsableByteArray(propSize.toInt())
        input.readFully(prop.data, 0, propSize.toInt())
        if (prop.readInt() != DFF_SND) return
        while (prop.bytesLeft() >= 12) {
            val id = prop.readInt()
            val size = prop.readLong()
            val next = prop.position + size.toInt() + (size.toInt() and 1)
            when (id) {
                DFF_FS -> inputRateBits = prop.readInt()
                DFF_CHNL -> channels = prop.readShort().toInt()
                DFF_CMPR -> dffCmprFourCc = prop.readInt()
            }
            if (next > prop.limit()) break
            prop.setPosition(next)
        }
        if (dffCmprFourCc != DFF_DSD_TYPE && dffCmprFourCc != DFF_DST) {
            throw ParserException.createForUnsupportedContainerFeature("Unknown DFF compression")
        }
        validateStream()
    }

    private fun requireStreamKnown() {
        if (channels == 0 || inputRateBits == 0) {
            throw ParserException.createForMalformedContainer("DFF PROP eksik", null)
        }
    }

    private fun validateStream() {
        if (channels !in 1..MAX_CHANNELS || inputRateBits < 2_000_000) {
            throw ParserException.createForMalformedContainer(
                "Invalid DSD stream: ch=$channels rate=$inputRateBits",
                null,
            )
        }
    }

    private fun skipPadded(input: ExtractorInput, size: Long) {
        var toSkip = size + (size and 1)
        while (toSkip > 0) {
            val step = minOf(toSkip, Int.MAX_VALUE.toLong() / 2).toInt()
            input.skipFully(step)
            toSkip -= step
        }
    }

    // ---- DST kare tablosu ----






    private fun indexDstFrames(input: ExtractorInput, seekPosition: PositionHolder): Int {
        val offsets = ArrayList<Long>(dstNumFrames)
        val sizes = ArrayList<Int>(dstNumFrames)
        val hdr = ParsableByteArray(12)
        while (input.position + 12 <= dataEnd &&
            input.readFully(hdr.data, 0, 12,  true)
        ) {
            hdr.setPosition(0)
            val id = hdr.readInt()
            val size = hdr.readLong()
            if (size < 0 || size > MAX_DST_FRAME_BYTES) {
                throw ParserException.createForMalformedContainer("DSTF boyutu: $size", null)
            }
            if (id == DFF_DSTF) {
                offsets.add(input.position)
                sizes.add(size.toInt())
            }
            input.skipFully((size + (size and 1)).toInt())
        }
        if (offsets.isEmpty()) {
            throw ParserException.createForMalformedContainer("No DST frame found", null)
        }
        dstFrameCount = offsets.size
        dstFrameOffsets = LongArray(dstFrameCount) { offsets[it] }
        dstFrameSizes = IntArray(dstFrameCount) { sizes[it] }
        dstNextFrame = 0

        val conv = requireNotNull(converter)
        val dec = requireNotNull(dstDecoder)
        totalFrames = dstFrameCount.toLong() * (dec.bitsPerFrame / conv.decimationBits)
        output.seekMap(DstSeekMap(conv.outputRate, dec.bitsPerFrame / conv.decimationBits))

        state = STATE_DATA
        seekPosition.position = dstFrameOffsets[0]
        return Extractor.RESULT_SEEK
    }

    // ---- Data ----

    private fun readDstFrame(input: ExtractorInput, seekPosition: PositionHolder): Int {
        val conv = converter ?: return Extractor.RESULT_END_OF_INPUT
        val dec = dstDecoder ?: return Extractor.RESULT_END_OF_INPUT
        if (dstNextFrame >= dstFrameCount) return Extractor.RESULT_END_OF_INPUT

        val target = dstFrameOffsets[dstNextFrame]
        val pos = input.position
        if (pos > target) {
            seekPosition.position = target
            return Extractor.RESULT_SEEK
        }
        if (pos < target) input.skipFully((target - pos).toInt())

        val size = dstFrameSizes[dstNextFrame]
        if (dstPayloadBuf.size < size) dstPayloadBuf = ByteArray(size)
        input.readFully(dstPayloadBuf, 0, size)
        try {
            dec.decode(dstPayloadBuf, size, dstDsdBuf)
        } catch (e: DstDecoder.DstDecodeException) {
            throw ParserException.createForMalformedContainer("Could not decode DST frame", e)
        }

        val frames = convertDffChunk(conv, dstDsdBuf, dstDsdBuf.size)
        val sizeBytes = frames * channels * 4
        val framesPerDst = dec.bitsPerFrame / conv.decimationBits
        outBuf.setPosition(0)
        track.sampleData(outBuf, sizeBytes)
        val timeUs = dstNextFrame.toLong() * framesPerDst * C.MICROS_PER_SECOND / conv.outputRate
        track.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, sizeBytes, 0, null)
        dstNextFrame++
        return Extractor.RESULT_CONTINUE
    }

    private fun readData(input: ExtractorInput): Int {
        val conv = converter ?: return Extractor.RESULT_END_OF_INPUT
        val pos = input.position
        if (pos >= dataEnd) return Extractor.RESULT_END_OF_INPUT

        val bytesPerFrameAll = conv.stepBytes * channels
        val currentFrame = if (container == Container.DSF) {
            val group = (pos - dataStart) / (blockSize.toLong() * channels)
            group * (blockSize / conv.stepBytes)
        } else {
            (pos - dataStart) / bytesPerFrameAll
        }
        if (currentFrame >= totalFrames) return Extractor.RESULT_END_OF_INPUT

        val want = minOf(groupBuf.size.toLong(), dataEnd - pos).toInt()
        var got = 0
        while (got < want) {
            val r = input.read(groupBuf, got, want - got)
            if (r == C.RESULT_END_OF_INPUT) break
            got += r
        }
        if (got == 0) return Extractor.RESULT_END_OF_INPUT

        val frames = if (container == Container.DSF) {
            convertDsfGroup(conv, got)
        } else {
            convertDffChunk(conv, groupBuf, got)
        }
        val emit = minOf(frames.toLong(), totalFrames - currentFrame).toInt()
        if (emit <= 0) return Extractor.RESULT_END_OF_INPUT

        val sizeBytes = emit * channels * 4
        outBuf.setPosition(0)
        track.sampleData(outBuf, sizeBytes)
        val timeUs = currentFrame * C.MICROS_PER_SECOND / conv.outputRate
        track.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, sizeBytes, 0, null)
        return Extractor.RESULT_CONTINUE
    }


    private fun convertDsfGroup(conv: DsdPcmConverter, got: Int): Int {
        val perChannel = got / channels
        val frames = perChannel / conv.stepBytes
        val data = outBuf.data
        for (ch in 0 until channels) {
            val base = ch * perChannel
            var frame = 0
            for (i in 0 until frames * conv.stepBytes) {
                if (conv.pushByte(ch, groupBuf[base + i].toInt())) {
                    writeFloatLe(data, (frame * channels + ch) * 4, conv.sample(ch))
                    frame++
                }
            }
        }
        return frames
    }


    private fun convertDffChunk(conv: DsdPcmConverter, src: ByteArray, got: Int): Int {
        val bytesPerFrameAll = conv.stepBytes * channels
        val frames = got / bytesPerFrameAll
        val data = outBuf.data
        var index = 0
        for (frame in 0 until frames) {
            for (k in 0 until conv.stepBytes) {
                for (ch in 0 until channels) {
                    if (conv.pushByte(ch, src[index++].toInt())) {
                        writeFloatLe(data, (frame * channels + ch) * 4, conv.sample(ch))
                    }
                }
            }
        }
        return frames
    }

    private fun writeFloatLe(data: ByteArray, offset: Int, value: Float) {
        val bits = value.toRawBits()
        data[offset] = bits.toByte()
        data[offset + 1] = (bits shr 8).toByte()
        data[offset + 2] = (bits shr 16).toByte()
        data[offset + 3] = (bits shr 24).toByte()
    }


    private inner class DsdSeekMap(
        private val durationUs: Long,
        private val bytesPerGroup: Int,
        private val framesPerGroup: Long,
        private val outputRate: Int,
    ) : SeekMap {
        override fun isSeekable() = true
        override fun getDurationUs() = durationUs
        override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
            val frame = timeUs * outputRate / C.MICROS_PER_SECOND
            val group = (frame / framesPerGroup)
                .coerceIn(0, ((totalFrames - 1).coerceAtLeast(0)) / framesPerGroup)
            val position = dataStart + group * bytesPerGroup
            val pointUs = group * framesPerGroup * C.MICROS_PER_SECOND / outputRate
            return SeekMap.SeekPoints(SeekPoint(pointUs, position))
        }
    }


    private inner class DstSeekMap(
        private val outputRate: Int,
        private val framesPerDst: Int,
    ) : SeekMap {
        override fun isSeekable() = true
        override fun getDurationUs() = totalFrames * C.MICROS_PER_SECOND / outputRate
        override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
            val idx = (timeUs * DST_FRAME_RATE / C.MICROS_PER_SECOND)
                .coerceIn(0, (dstFrameCount - 1).toLong())
                .toInt()
            val pointUs = idx.toLong() * framesPerDst * C.MICROS_PER_SECOND / outputRate
            return SeekMap.SeekPoints(SeekPoint(pointUs, dstFrameOffsets[idx]))
        }
    }

    private companion object {
        const val STATE_HEADER = 0
        const val STATE_DST_INDEX = 1
        const val STATE_DATA = 2

        const val DSF_MAGIC = 0x44534420 // "DSD "
        const val FMT_MAGIC = 0x666D7420 // "fmt "
        const val DATA_MAGIC = 0x64617461 // "data"
        const val DFF_FRM8 = 0x46524D38 // "FRM8"
        const val DFF_DSD_TYPE = 0x44534420
        const val DFF_PROP = 0x50524F50 // "PROP"
        const val DFF_SND = 0x534E4420 // "SND "
        const val DFF_FS = 0x46532020 // "FS  "
        const val DFF_CHNL = 0x43484E4C // "CHNL"
        const val DFF_CMPR = 0x434D5052 // "CMPR"
        const val DFF_DST = 0x44535420 // "DST "
        const val DFF_FRTE = 0x46525445 // "FRTE"
        const val DFF_DSTF = 0x44535446 // "DSTF"

        const val DST_FRAME_RATE = 75
        const val MAX_DST_FRAME_BYTES = 1 shl 22
        const val MAX_PROP_BYTES = 1 shl 20

        const val MAX_CHANNELS = 6
        const val MAX_BLOCK_SIZE = 65_536
        const val DFF_FRAMES_PER_READ = 1_024L
    }
}
