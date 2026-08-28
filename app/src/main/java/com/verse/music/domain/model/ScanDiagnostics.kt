package com.verse.music.domain.model





data class ScanDiagnostics(
    val totalTracks: Int,
    val dsdFound: Int,

    val dsdUnreadable: Int,

    val dsdUnparsed: Int,

    val dsdSearchBlocked: Boolean,

    val failed: Boolean,
)
