package com.verse.music.presentation.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.playback.EqUiState
import com.verse.music.playback.EqualizerController
import com.verse.music.presentation.components.EmptyState
import com.verse.music.presentation.theme.VerseColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val controller: EqualizerController,
) : ViewModel() {
    val state: StateFlow<EqUiState> = controller.state

    fun setEnabled(enabled: Boolean) = controller.setEnabled(enabled)
    fun setBandLevel(band: Int, levelMb: Int) = controller.setBandLevel(band, levelMb)
    fun usePreset(preset: Int) = controller.usePreset(preset)
    fun setBassStrength(strength: Int) = controller.setBassStrength(strength)
}


@Composable
fun EqualizerScreen(
    onBack: () -> Unit,
    viewModel: EqualizerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            }
            Text(
                text = stringResource(R.string.eq_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            if (state.available) {
                Switch(
                    checked = state.enabled,
                    onCheckedChange = viewModel::setEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = VerseColors.Brass),
                    modifier = Modifier.padding(end = 16.dp),
                )
            }
        }

        if (!state.available) {
            EmptyState(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.eq_unavailable_title),
                body = stringResource(R.string.eq_unavailable_body),
            )
            return@Column
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            if (state.presets.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(state.presets.size) { preset ->
                        FilterChip(
                            selected = state.currentPreset == preset,
                            onClick = { viewModel.usePreset(preset) },
                            enabled = state.enabled,
                            label = { Text(state.presets[preset]) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VerseColors.SurfaceHigh,
                                selectedLabelColor = VerseColors.Brass,
                                labelColor = VerseColors.TextSecondary,
                            ),
                        )
                    }
                }
            }

            state.bands.forEach { band ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                ) {
                    Text(
                        text = formatFreq(band.centerFreqHz),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(64.dp),
                    )
                    Slider(
                        value = band.levelMb.toFloat(),
                        onValueChange = { viewModel.setBandLevel(band.index, it.toInt()) },
                        valueRange = state.levelRangeMb.first.toFloat()..state.levelRangeMb.last.toFloat(),
                        enabled = state.enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = VerseColors.Brass,
                            activeTrackColor = VerseColors.Brass,
                            inactiveTrackColor = VerseColors.SurfaceHigh,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${band.levelMb / 100} dB",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(48.dp),
                    )
                }
            }

            if (state.bassAvailable) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.eq_bass),
                    style = MaterialTheme.typography.titleMedium,
                )
                Slider(
                    value = state.bassStrength.toFloat(),
                    onValueChange = { viewModel.setBassStrength(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = state.enabled,
                    colors = SliderDefaults.colors(
                        thumbColor = VerseColors.Brass,
                        activeTrackColor = VerseColors.Brass,
                        inactiveTrackColor = VerseColors.SurfaceHigh,
                    ),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun formatFreq(hz: Int): String =
    if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz"
