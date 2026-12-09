package com.verse.music.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VolumeRootTest {

    @Test fun `primary storage root keeps the user segment`() {
        assertEquals(
            "/storage/emulated/0",
            MediaScanner.volumeRootOf("/storage/emulated/0/Music/a.mp3"),
        )
    }

    @Test fun `removable volume root is its uuid directory`() {
        assertEquals(
            "/storage/1A2B-3C4D",
            MediaScanner.volumeRootOf("/storage/1A2B-3C4D/Music/Album/a.flac"),
        )
    }

    @Test fun `paths outside a storage volume have no root`() {
        assertNull(MediaScanner.volumeRootOf("content://com.android.externalstorage.documents/tree/x"))
        assertNull(MediaScanner.volumeRootOf("/data/user/0/com.verse.music/files/a.mp3"))
        assertNull(MediaScanner.volumeRootOf("/storage/"))
        assertNull(MediaScanner.volumeRootOf("/storage/emulated"))
    }
}
