package com.verse.music.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton





@Singleton
class AudioSessionHolder @Inject constructor() {
    private val _sessionId = MutableStateFlow<Int?>(null)
    val sessionId: StateFlow<Int?> = _sessionId.asStateFlow()

    fun update(sessionId: Int) {
        _sessionId.value = sessionId.takeIf { it != 0 }
    }

    fun clear() {
        _sessionId.value = null
    }
}
