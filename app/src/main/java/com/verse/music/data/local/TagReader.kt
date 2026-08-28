package com.verse.music.data.local

import com.verse.music.domain.model.LyricsLine
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.audio.mp3.MP3File
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.datatype.DataTypes
import org.jaudiotagger.tag.id3.AbstractID3v2Frame
import org.jaudiotagger.tag.id3.framebody.FrameBodySYLT
import org.jaudiotagger.tag.id3.framebody.FrameBodyTXXX
import java.io.File
import java.nio.charset.Charset
import java.util.logging.Level
import java.util.logging.Logger
import javax.inject.Inject
import javax.inject.Singleton


data class AudioTechInfo(
    val format: String,
    val bitrateKbps: Long,
    val sampleRateHz: Int,
    val lossless: Boolean,
)


data class ScanTagInfo(
    val embeddedLyrics: String?,
    val hasSylt: Boolean,

    val replayGainDb: Double?,
)






@Singleton
class TagReader @Inject constructor() {

    init {

        Logger.getLogger("org.jaudiotagger").level = Level.OFF
    }


    fun readAudioInfo(filePath: String): AudioTechInfo? = runCatching {
        val header = AudioFileIO.read(File(filePath)).audioHeader
        AudioTechInfo(
            format = header.format.orEmpty(),
            bitrateKbps = header.bitRateAsNumber,
            sampleRateHz = header.sampleRateAsNumber,
            lossless = header.isLossless,
        )
    }.getOrNull()






    fun readScanInfo(filePath: String): ScanTagInfo = runCatching {
        val file = File(filePath)
        if (!file.canRead()) return ScanTagInfo(null, false, null)
        val audio = AudioFileIO.read(file)
        val tag = audio.tag

        val lyrics = tag?.getFirst(FieldKey.LYRICS)?.takeIf { it.isNotBlank() }



        val hasSylt = (audio as? MP3File)?.iD3v2Tag?.let { id3 ->
            val frame = when (val f = id3.getFrame("SYLT")) {
                is AbstractID3v2Frame -> f
                is List<*> -> f.firstOrNull() as? AbstractID3v2Frame
                else -> null
            }
            (frame?.body as? FrameBodySYLT)?.timeStampFormat == 2
        } == true


        var gain: Double? = tag?.let { t ->
            runCatching { t.getFirst("REPLAYGAIN_TRACK_GAIN") }.getOrNull()
                ?.let(::parseGainDb)
        }
        if (gain == null && audio is MP3File) {
            gain = readMp3ReplayGain(audio)
        }

        ScanTagInfo(embeddedLyrics = lyrics, hasSylt = hasSylt, replayGainDb = gain)
    }.getOrElse { ScanTagInfo(null, false, null) }

    private fun readMp3ReplayGain(mp3: MP3File): Double? = runCatching {
        val id3 = mp3.iD3v2Tag ?: return null
        val frames = when (val f = id3.getFrame("TXXX")) {
            is AbstractID3v2Frame -> listOf(f)
            is List<*> -> f.filterIsInstance<AbstractID3v2Frame>()
            else -> emptyList()
        }
        for (frame in frames) {
            val body = frame.body as? FrameBodyTXXX ?: continue
            if (body.description.equals("replaygain_track_gain", ignoreCase = true)) {
                return parseGainDb(body.text)
            }
        }
        null
    }.getOrNull()


    private fun parseGainDb(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val value = raw.trim()
            .removeSuffix("dB").removeSuffix("db").removeSuffix("DB")
            .trim()
            .toDoubleOrNull() ?: return null
        return value.takeIf { it > -30.0 && it < 30.0 }
    }






    fun readEmbeddedLyrics(filePath: String): String? = runCatching {
        val file = File(filePath)
        if (!file.canRead()) return null
        val tag = AudioFileIO.read(file).tag ?: return null
        tag.getFirst(FieldKey.LYRICS).takeIf { it.isNotBlank() }
    }.getOrNull()






    fun readSyltLyrics(filePath: String): List<LyricsLine>? = runCatching {
        val file = File(filePath)
        if (!file.canRead() || !filePath.endsWith(".mp3", ignoreCase = true)) return null

        val mp3 = AudioFileIO.read(file) as? MP3File ?: return null
        val id3 = mp3.iD3v2Tag ?: return null
        val frames = when (val f = id3.getFrame("SYLT")) {
            is AbstractID3v2Frame -> listOf(f)
            is List<*> -> f.filterIsInstance<AbstractID3v2Frame>()
            else -> emptyList()
        }
        for (frame in frames) {
            val body = frame.body as? FrameBodySYLT ?: continue
            if (body.timeStampFormat != 2) continue // 1 = MPEG frames, unsupported
            val data = body.getObjectValue(DataTypes.OBJ_DATA) as? ByteArray ?: continue
            val parsed = parseSyltData(data, charsetFor(body.textEncoding.toInt()))
            if (parsed.isNotEmpty()) return parsed
        }
        null
    }.getOrNull()

    private fun charsetFor(encodingByte: Int): Charset = when (encodingByte) {
        1 -> Charsets.UTF_16
        2 -> Charsets.UTF_16BE
        3 -> Charsets.UTF_8
        else -> Charsets.ISO_8859_1
    }

    private fun parseSyltData(data: ByteArray, charset: Charset): List<LyricsLine> {
        val wide = charset == Charsets.UTF_16 || charset == Charsets.UTF_16BE
        val lines = ArrayList<LyricsLine>(64)
        var i = 0
        while (i < data.size) {
            val textStart = i

            var terminator = -1
            var j = i
            while (j < data.size) {
                val isNull = if (wide) {
                    j + 1 < data.size && data[j] == 0.toByte() && data[j + 1] == 0.toByte()
                } else {
                    data[j] == 0.toByte()
                }
                if (isNull) {
                    terminator = j
                    break
                }
                j += if (wide) 2 else 1
            }
            if (terminator < 0) break

            val text = String(data, textStart, terminator - textStart, charset)
                .trim('\n', '\r', ' ')
            i = terminator + (if (wide) 2 else 1)
            if (i + 4 > data.size) break

            val timeMs = ((data[i].toLong() and 0xFF) shl 24) or
                ((data[i + 1].toLong() and 0xFF) shl 16) or
                ((data[i + 2].toLong() and 0xFF) shl 8) or
                (data[i + 3].toLong() and 0xFF)
            i += 4

            if (text.isNotBlank()) lines += LyricsLine(timeMs = timeMs, text = text)
        }
        lines.sortBy { it.timeMs }
        return lines
    }
}
