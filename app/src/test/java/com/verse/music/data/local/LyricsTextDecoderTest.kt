package com.verse.music.data.local

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.charset.Charset

class LyricsTextDecoderTest {

    private val line = "[00:12.60]Şehir hâlâ uykuda, ığöüç"

    @Test fun `plain utf-8 is read as is`() {
        assertEquals(line, LyricsTextDecoder.decode(line.toByteArray(Charsets.UTF_8)))
    }

    @Test fun `utf-8 byte order mark is dropped`() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + line.toByteArray(Charsets.UTF_8)

        assertEquals(line, LyricsTextDecoder.decode(bytes))
    }

    @Test fun `utf-16 with either byte order is read`() {
        val little = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + line.toByteArray(Charsets.UTF_16LE)
        val big = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) + line.toByteArray(Charsets.UTF_16BE)

        assertEquals(line, LyricsTextDecoder.decode(little))
        assertEquals(line, LyricsTextDecoder.decode(big))
    }

    @Test fun `text that is not valid utf-8 falls back to the turkish code page`() {
        val bytes = line.toByteArray(Charset.forName("windows-1254"))

        assertEquals(line, LyricsTextDecoder.decode(bytes))
    }

    @Test fun `empty input is empty text`() {
        assertEquals("", LyricsTextDecoder.decode(ByteArray(0)))
    }
}
