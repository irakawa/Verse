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
import com.verse.music.domain.model.ThemeScene
import com.verse.music.domain.model.WinterTint
import com.verse.music.domain.model.resolved
import com.verse.music.presentation.components.LocalAtmosphereEffects
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.glance.appwidget.updateAll
import com.verse.music.widget.VerseWidget
import java.util.Calendar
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
            val scene by settingsStore.themeScene.collectAsState(initial = ThemeScene.WINTER)
            val winterTint by settingsStore.winterTint.collectAsState(initial = WinterTint.ICE)
            val effects by settingsStore.atmosphereEffects.collectAsState(initial = true)
            var month by remember { mutableIntStateOf(currentMonth()) }
            LifecycleResumeEffect(Unit) {
                month = currentMonth()
                onPauseOrDispose { }
            }

            LaunchedEffect(mode, accent, scene, winterTint, month) {
                VerseWidget().updateAll(applicationContext)
            }

            CompositionLocalProvider(
                LocalPerfProfile provides tierProvider.profile,
                LocalAtmosphereEffects provides effects,
            ) {
                VerseTheme(
                    mode = mode,
                    accent = accent,
                    scene = scene.resolved(month),
                    winterTint = winterTint,
                ) {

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

    private fun currentMonth(): Int = Calendar.getInstance().get(Calendar.MONTH) + 1
}
