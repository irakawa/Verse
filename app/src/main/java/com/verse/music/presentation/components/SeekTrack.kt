package com.verse.music.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.verse.music.presentation.theme.VerseColors
import com.verse.music.presentation.theme.VerseMotion

@Composable
fun SeekTrack(
    fraction: Float,
    dragging: Boolean,
    accent: Color,
    enabled: Boolean,
    label: String,
    onDrag: (Float?) -> Unit,
    onRelease: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeAlpha: () -> Float = { 1f },
) {
    val grip by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = VerseMotion.springSnappy(),
        label = "seekGrip",
    )
    val inactive = VerseColors.TextPrimary.copy(alpha = 0.16f)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnRelease by rememberUpdatedState(onRelease)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .focusable(enabled)
            .onKeyEvent { event ->
                val step = when {
                    !enabled || event.type != KeyEventType.KeyDown -> 0f
                    event.key == Key.DirectionRight -> 0.02f
                    event.key == Key.DirectionLeft -> -0.02f
                    else -> 0f
                }
                if (step != 0f) currentOnRelease((fraction + step).coerceIn(0f, 1f))
                step != 0f
            }
            .semantics {
                contentDescription = label
                if (!enabled) disabled()
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                setProgress { value ->
                    if (enabled) currentOnRelease(value.coerceIn(0f, 1f))
                    enabled
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val inset = 8.dp.toPx()
                fun fractionAt(x: Float): Float =
                    ((x - inset) / (size.width - inset * 2f)).coerceIn(0f, 1f)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var value = fractionAt(down.position.x)
                    currentOnDrag(value)
                    val released = drag(down.id) { change ->
                        value = fractionAt(change.position.x)
                        currentOnDrag(value)
                        change.consume()
                    }
                    if (released) currentOnRelease(value) else currentOnDrag(null)
                }
            },
    ) {
        val inset = 8.dp.toPx()
        val centerY = size.height / 2f
        val end = size.width - inset
        val head = inset + (end - inset) * fraction
        val thickness = (3f + 2f * grip).dp.toPx()
        drawLine(inactive, Offset(inset, centerY), Offset(end, centerY), thickness, StrokeCap.Round)
        drawLine(
            color = accent.copy(alpha = activeAlpha()),
            start = Offset(inset, centerY),
            end = Offset(head, centerY),
            strokeWidth = thickness,
            cap = StrokeCap.Round,
        )
        drawCircle(accent, (5f + 3f * grip).dp.toPx(), Offset(head, centerY))
    }
}
