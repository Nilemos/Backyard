package com.example.backyard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.backyard.ui.util.formatDuration
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AudioWaveSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val safeDurationMs = durationMs.coerceAtLeast(1L)
    val fraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    }
    val playedBars = (fraction * BAR_COUNT).roundToInt()
    val displayedPosition = if (isDragging) {
        (dragFraction * safeDurationMs).toLong()
    } else {
        positionMs
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(WAVE_HEIGHT)
                .pointerInput(safeDurationMs) {
                    detectTapGestures { offset ->
                        val target = (offset.x / size.width.coerceAtLeast(1) * safeDurationMs)
                            .toLong()
                            .coerceIn(0L, safeDurationMs)
                        onSeekTo(target)
                    }
                }
                .pointerInput(safeDurationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            isDragging = true
                            dragFraction = (startOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            isDragging = false
                            onSeekTo((dragFraction * safeDurationMs).toLong().coerceIn(0L, safeDurationMs))
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val playedColor = MaterialTheme.colorScheme.primary
            val unplayedColor = MaterialTheme.colorScheme.surfaceVariant
            for (index in 0 until BAR_COUNT) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight(index))
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (index < playedBars) playedColor else unplayedColor),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDuration(displayedPosition),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatDuration(durationMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun barHeight(index: Int): Dp {
    val wave = abs(
        sin(index * 0.35f) * 0.55f +
            sin(index * 0.91f + 1.2f) * 0.30f +
            cos(index * 0.17f) * 0.15f,
    )
    return (MIN_BAR_HEIGHT + (MAX_BAR_HEIGHT - MIN_BAR_HEIGHT) * (0.18f + wave * 0.82f)).dp
}

private const val BAR_COUNT = 56
private val WAVE_HEIGHT = 48.dp
private const val MIN_BAR_HEIGHT = 6f
private const val MAX_BAR_HEIGHT = 44f
