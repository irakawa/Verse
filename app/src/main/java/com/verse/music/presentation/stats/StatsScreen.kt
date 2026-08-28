package com.verse.music.presentation.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.verse.music.R
import com.verse.music.domain.model.AlbumPlays
import com.verse.music.domain.model.ArtistPlays
import com.verse.music.domain.model.SongPlays
import com.verse.music.domain.model.StatsSummary
import com.verse.music.domain.repository.StatsRepository
import com.verse.music.presentation.components.BottomChromeSpacer
import com.verse.music.presentation.components.EmptyState
import com.verse.music.presentation.theme.VerseColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class StatsPeriod(val labelRes: Int, val windowMs: Long?) {
    WEEK(R.string.stats_period_week, 7L * 24 * 60 * 60 * 1000),
    MONTH(R.string.stats_period_month, 30L * 24 * 60 * 60 * 1000),
    ALL(R.string.stats_period_all, null),
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel @Inject constructor(
    stats: StatsRepository,
) : ViewModel() {

    private val _period = MutableStateFlow(StatsPeriod.MONTH)
    val period: StateFlow<StatsPeriod> = _period.asStateFlow()

    private fun sinceOf(period: StatsPeriod): Long =
        period.windowMs?.let { System.currentTimeMillis() - it } ?: 0L

    val summary: StateFlow<StatsSummary> = _period
        .flatMapLatest { stats.summary(sinceOf(it)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsSummary(0, 0, 0))

    val topSongs: StateFlow<List<SongPlays>> = _period
        .flatMapLatest { stats.topSongs(sinceOf(it), TOP_LIMIT) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val topArtists: StateFlow<List<ArtistPlays>> = _period
        .flatMapLatest { stats.topArtists(sinceOf(it), TOP_LIMIT) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val topAlbums: StateFlow<List<AlbumPlays>> = _period
        .flatMapLatest { stats.topAlbums(sinceOf(it), TOP_LIMIT) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setPeriod(period: StatsPeriod) {
        _period.value = period
    }

    private companion object {
        const val TOP_LIMIT = 5
    }
}





@Composable
fun StatsScreen(
    onBack: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val period by viewModel.period.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val topSongs by viewModel.topSongs.collectAsStateWithLifecycle()
    val topArtists by viewModel.topArtists.collectAsStateWithLifecycle()
    val topAlbums by viewModel.topAlbums.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            }
            Text(
                text = stringResource(R.string.stats_title),
                style = MaterialTheme.typography.titleLarge,
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                StatsPeriod.entries.forEachIndexed { index, entry ->
                    SegmentedButton(
                        selected = period == entry,
                        onClick = { viewModel.setPeriod(entry) },
                        shape = SegmentedButtonDefaults.itemShape(index, StatsPeriod.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = VerseColors.SurfaceHigh,
                            activeContentColor = VerseColors.Brass,
                            inactiveContentColor = VerseColors.TextSecondary,
                        ),
                    ) {
                        Text(stringResource(entry.labelRes))
                    }
                }
            }

            if (summary.totalPlays == 0) {
                EmptyState(
                    icon = Icons.Rounded.BarChart,
                    title = stringResource(R.string.stats_empty_title),
                    body = stringResource(R.string.stats_empty_body),
                )
                return@Column
            }


            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            ) {
                StatTile(
                    value = formatListenTime(summary.listenedMs),
                    label = stringResource(R.string.stats_listen_time),
                    modifier = Modifier.weight(1.2f),
                )
                StatTile(
                    value = summary.totalPlays.toString(),
                    label = stringResource(R.string.stats_play_count),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = summary.distinctSongs.toString(),
                    label = stringResource(R.string.stats_distinct_songs),
                    modifier = Modifier.weight(1f),
                )
            }

            if (topSongs.isNotEmpty()) {
                StatsSection(stringResource(R.string.stats_top_songs))
                val max = topSongs.first().plays
                topSongs.forEach { row ->
                    BarRow(
                        title = row.song.title,
                        subtitle = row.song.artist,
                        plays = row.plays,
                        fraction = row.plays.toFloat() / max,
                    )
                }
            }

            if (topArtists.isNotEmpty()) {
                StatsSection(stringResource(R.string.stats_top_artists))
                val max = topArtists.first().plays
                topArtists.forEach { row ->
                    BarRow(
                        title = row.name,
                        subtitle = null,
                        plays = row.plays,
                        fraction = row.plays.toFloat() / max,
                    )
                }
            }

            if (topAlbums.isNotEmpty()) {
                StatsSection(stringResource(R.string.stats_top_albums))
                val max = topAlbums.first().plays
                topAlbums.forEach { row ->
                    BarRow(
                        title = row.title,
                        subtitle = row.artist,
                        plays = row.plays,
                        fraction = row.plays.toFloat() / max,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            BottomChromeSpacer()
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(VerseColors.Surface)
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = VerseColors.Brass,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun StatsSection(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = VerseColors.TextSecondary,
        modifier = Modifier.padding(top = 28.dp, bottom = 10.dp),
    )
}

@Composable
private fun BarRow(title: String, subtitle: String?, plays: Int, fraction: Float) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (subtitle == null) title else "$title · $subtitle",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.stats_plays, plays),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(6.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(VerseColors.SurfaceHigh),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0.04f, 1f))
                    .fillMaxHeight()
                    .background(VerseColors.Brass),
            )
        }
    }
}

private fun formatListenTime(ms: Long): String {
    val minutes = ms / 60_000
    val hours = minutes / 60
    return if (hours > 0) "$hours sa ${minutes % 60} dk" else "$minutes dk"
}
