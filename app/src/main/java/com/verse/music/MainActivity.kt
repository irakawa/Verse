package com.verse.music

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import com.verse.music.core.util.LaunchActions
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.verse.music.core.perf.DeviceTierProvider
import com.verse.music.data.local.SettingsStore
import com.verse.music.domain.model.AccentTheme
import com.verse.music.domain.model.ThemeMode
import com.verse.music.presentation.navigation.VerseApp
import com.verse.music.presentation.theme.LocalPerfProfile
import com.verse.music.presentation.theme.VerseColors
import com.verse.music.presentation.theme.VerseTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tierProvider: DeviceTierProvider

    @Inject
    lateinit var settingsStore: SettingsStore

    @Inject
    lateinit var launchActions: LaunchActions


    private fun captureLaunchAction(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == LaunchActions.ACTION_SHUFFLE_ALL || action == LaunchActions.ACTION_FAVORITES) {
            launchActions.action.value = action
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureLaunchAction(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureLaunchAction(intent)

        setContent {
            val mode by settingsStore.themeMode.collectAsState(initial = ThemeMode.DARK)
            val accent by settingsStore.accentTheme.collectAsState(initial = AccentTheme.BRASS)

            CompositionLocalProvider(LocalPerfProfile provides tierProvider.profile) {
                VerseTheme(mode = mode, accent = accent) {

                    val isDark = VerseColors.isDark
                    LaunchedEffect(isDark) {
                        enableEdgeToEdge(
                            statusBarStyle = if (isDark) {
                                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                            },
                            navigationBarStyle = if (isDark) {
                                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                            } else {
                                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                            },
                        )
                    }
                    VerseApp()
                }
            }
        }
    }
}
