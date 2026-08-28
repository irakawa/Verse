package com.verse.music.presentation.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.verse.music.R
import com.verse.music.core.util.formatDuration
import com.verse.music.presentation.theme.VerseColors


@Composable
fun SleepTimerDialog(
    remainingMs: Long?,
    atEndOfTrack: Boolean,
    onPick: (Int) -> Unit,
    onEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sleep_timer)) },
        text = {
            Column {
                if (remainingMs != null) {
                    Text(
                        text = stringResource(R.string.sleep_remaining, formatDuration(remainingMs)),
                        style = MaterialTheme.typography.titleMedium,
                        color = VerseColors.Brass,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                listOf(15, 30, 45, 60).forEach { minutes ->
                    Text(
                        text = stringResource(R.string.sleep_minutes, minutes),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(minutes) }
                            .padding(vertical = 12.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.sleep_end_of_track),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (atEndOfTrack) VerseColors.Brass else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEndOfTrack)
                        .padding(vertical = 12.dp),
                )
            }
        },
        confirmButton = {
            if (remainingMs != null || atEndOfTrack) {
                TextButton(onClick = onCancelTimer) {
                    Text(stringResource(R.string.sleep_off), color = VerseColors.Danger)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
