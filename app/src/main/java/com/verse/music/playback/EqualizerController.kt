package com.verse.music.playback

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

private val Context.eqDataStore by preferencesDataStore(name = "equalizer")

@Immutable
data class EqBand(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int,
)

@Immutable
data class EqUiState(

    val available: Boolean = false,
    val enabled: Boolean = false,
    val bands: List<EqBand> = emptyList(),
    val levelRangeMb: IntRange = 0..0,
    val presets: List<String> = emptyList(),
    /** -1 = manual/custom. */
    val currentPreset: Int = -1,
    val bassAvailable: Boolean = false,
    /** 0..1000 */
    val bassStrength: Int = 0,
)





@Singleton
class EqualizerController @Inject constructor(
    @ApplicationContext private val context: Context,
    audioSessionHolder: AudioSessionHolder,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    private val _state = MutableStateFlow(EqUiState())
    val state: StateFlow<EqUiState> = _state.asStateFlow()

    init {
        scope.launch {
            audioSessionHolder.sessionId.collect { sessionId ->
                releaseEffects()
                if (sessionId != null) bindTo(sessionId)
            }
        }
    }

    private suspend fun bindTo(sessionId: Int) {
        val eq = runCatching { Equalizer(PRIORITY, sessionId) }.getOrNull()
        if (eq == null) {
            _state.value = EqUiState(available = false)
            return
        }
        equalizer = eq
        bassBoost = runCatching { BassBoost(PRIORITY, sessionId) }.getOrNull()

        restorePersisted()
        publish()
    }

    private suspend fun restorePersisted() {
        val eq = equalizer ?: return
        val prefs = context.eqDataStore.data.first()
        val enabled = prefs[KEY_ENABLED] ?: false
        runCatching { eq.enabled = enabled }
        val preset = prefs[KEY_PRESET] ?: -1
        if (preset in 0 until eq.numberOfPresets) {
            runCatching { eq.usePreset(preset.toShort()) }
        } else {
            for (band in 0 until eq.numberOfBands) {
                prefs[bandKey(band)]?.let { level ->
                    runCatching { eq.setBandLevel(band.toShort(), level.toShort()) }
                }
            }
        }
        bassBoost?.let { bass ->
            val strength = prefs[KEY_BASS] ?: 0
            runCatching {
                bass.setStrength(strength.toShort())
                bass.enabled = enabled && strength > 0
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        val eq = equalizer ?: return
        runCatching { eq.enabled = enabled }
        bassBoost?.let { runCatching { it.enabled = enabled && (_state.value.bassStrength > 0) } }
        persist { it[KEY_ENABLED] = enabled }
        publish()
    }

    fun setBandLevel(band: Int, levelMb: Int) {
        val eq = equalizer ?: return
        runCatching { eq.setBandLevel(band.toShort(), levelMb.toShort()) }
        persist {
            it[KEY_PRESET] = -1
            it[bandKey(band)] = levelMb
        }
        publish()
    }

    fun usePreset(preset: Int) {
        val eq = equalizer ?: return
        if (preset !in 0 until eq.numberOfPresets) return
        runCatching { eq.usePreset(preset.toShort()) }
        // Read here: persist runs on the IO dispatcher, by which time a session change may
        // have released the effect, and a released effect throws.
        val levels = runCatching {
            (0 until eq.numberOfBands).map { band -> eq.getBandLevel(band.toShort()).toInt() }
        }.getOrDefault(emptyList())
        persist { prefs ->
            prefs[KEY_PRESET] = preset
            levels.forEachIndexed { band, level -> prefs[bandKey(band)] = level }
        }
        publish()
    }

    fun setBassStrength(strength: Int) {
        val bass = bassBoost ?: return
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bass.setStrength(clamped.toShort())
            bass.enabled = _state.value.enabled && clamped > 0
        }
        persist { it[KEY_BASS] = clamped }
        publish()
    }

    private fun publish() {
        val eq = equalizer
        if (eq == null) {
            _state.value = EqUiState(available = false)
            return
        }
        val range = runCatching { eq.bandLevelRange }.getOrNull() ?: shortArrayOf(0, 0)
        _state.value = EqUiState(
            available = true,
            enabled = runCatching { eq.enabled }.getOrDefault(false),
            bands = (0 until eq.numberOfBands).map { band ->
                EqBand(
                    index = band,
                    centerFreqHz = runCatching { eq.getCenterFreq(band.toShort()) / 1000 }.getOrDefault(0),
                    levelMb = runCatching { eq.getBandLevel(band.toShort()).toInt() }.getOrDefault(0),
                )
            },
            levelRangeMb = range[0].toInt()..range[1].toInt(),
            presets = (0 until eq.numberOfPresets).map { preset ->
                runCatching { eq.getPresetName(preset.toShort()) }.getOrDefault("Preset $preset")
            },
            currentPreset = runCatching { eq.currentPreset.toInt() }.getOrDefault(-1),
            bassAvailable = bassBoost != null,
            bassStrength = runCatching { bassBoost?.roundedStrength?.toInt() ?: 0 }.getOrDefault(0),
        )
    }

    private fun persist(mutate: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        scope.launch(Dispatchers.IO) {
            context.eqDataStore.edit(mutate)
        }
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        _state.value = EqUiState()
    }

    private companion object {
        const val PRIORITY = 0
        val KEY_ENABLED = booleanPreferencesKey("eq_enabled")
        val KEY_PRESET = intPreferencesKey("eq_preset")
        val KEY_BASS = intPreferencesKey("bass_strength")
        fun bandKey(band: Int) = intPreferencesKey("eq_band_$band")
    }
}
