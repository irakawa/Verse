package com.verse.music.core.util

import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton





@Singleton
class LaunchActions @Inject constructor() {
    val action = MutableStateFlow<String?>(null)

    companion object {
        const val ACTION_SHUFFLE_ALL = "com.verse.music.action.SHUFFLE_ALL"
        const val ACTION_FAVORITES = "com.verse.music.action.FAVORITES"
    }
}
