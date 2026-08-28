package com.verse.music.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.verse.music.presentation.theme.VerseColors






const val ALPHABET_INDEX = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ"


fun indexLetterOf(sortKey: String): Char {
    val first = sortKey.trim().firstOrNull() ?: return '#'
    val mapped = when (first.uppercaseChar()) {
        '\u00C7' -> 'C'; '\u011E' -> 'G'; '\u0130', 'I' -> 'I'; '\u00D6' -> 'O'; '\u015E' -> 'S'; '\u00DC' -> 'U'
        else -> first.uppercaseChar()
    }
    return if (mapped in 'A'..'Z') mapped else '#'
}

@Composable
fun AlphabetScrollBar(
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier,

    letters: String = ALPHABET_INDEX,
) {
    var barHeightPx by remember { mutableIntStateOf(0) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    fun letterAt(y: Float): Char {
        if (barHeightPx <= 0) return '#'
        val index = (y / barHeightPx * letters.length)
            .toInt()
            .coerceIn(0, letters.length - 1)
        return letters[index]
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {

        activeLetter?.let { letter ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(48.dp)
                    .background(VerseColors.Brass, CircleShape),
            ) {
                Text(
                    text = letter.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = VerseColors.OnBrass,
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxHeight()
                .width(24.dp)
                .onSizeChanged { barHeightPx = it.height }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            activeLetter = letterAt(offset.y).also(onLetterSelected)
                        },
                        onDragEnd = { activeLetter = null },
                        onDragCancel = { activeLetter = null },
                    ) { change, _ ->
                        val letter = letterAt(change.position.y)
                        if (letter != activeLetter) {
                            activeLetter = letter
                            onLetterSelected(letter)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { offset ->
                            activeLetter = letterAt(offset.y).also(onLetterSelected)
                            tryAwaitRelease()
                            activeLetter = null
                        },
                    )
                },
        ) {
            letters.forEach { letter ->
                Text(
                    text = letter.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (letter == activeLetter) VerseColors.Brass else VerseColors.TextSecondary,
                )
            }
        }
    }
}
