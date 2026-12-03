package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.max

@Composable
fun LiveRecordingWaveform(
    bars: List<Float>,
    isRecording: Boolean,
    isPaused: Boolean,
    levelNormalized: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rec_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_anim"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioOutlineSubtle, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height / 2f
            // Center guide line
            drawLine(
                color = StudioOutlineSubtle,
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )

            val slotCount = 64
            val slotWidth = size.width / slotCount
            val barWidth = max(2.dp.toPx(), slotWidth * 0.56f)
            val recent = if (bars.size > slotCount) bars.takeLast(slotCount) else bars

            val startOffset = slotCount - recent.size
            for (i in 0 until slotCount) {
                val x = i * slotWidth + (slotWidth - barWidth) / 2f
                val amp = if (i >= startOffset) {
                    val v = recent[i - startOffset]
                    if (isRecording && !isPaused && i == slotCount - 1) {
                        (v * pulse).coerceIn(0.06f, 1f)
                    } else {
                        v
                    }
                } else {
                    0.04f
                }

                val barHeight = max(4.dp.toPx(), amp * size.height * 0.86f)
                val top = midY - barHeight / 2f
                val color = when {
                    i < startOffset -> Color(0xFF283042)
                    isPaused -> AmberWarm.copy(alpha = 0.7f)
                    amp > 0.78f -> CoralPrimary
                    else -> CyanAccent
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }

            // Subtle glow meter bar at bottom
            if (isRecording && !isPaused) {
                val meterWidth = size.width * levelNormalized
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(EmeraldActive, CyanAccent, CoralPrimary)
                    ),
                    topLeft = Offset(0f, size.height - 3.dp.toPx()),
                    size = Size(meterWidth, 3.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun InteractiveWaveformPlayer(
    waveform: List<Float>,
    progress: Float,
    currentMs: Long,
    totalMs: Long,
    isPlayingOriginal: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccent = if (isPlayingOriginal) CoralPrimary else CyanAccent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioOutlineSubtle, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        if (size.width > 0) {
                            onSeek((offset.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (size.width > 0) {
                            onSeek((change.position.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bars = if (waveform.isNotEmpty()) waveform else List(80) { 0.08f }
                val slotWidth = size.width / bars.size
                val barWidth = max(2.dp.toPx(), slotWidth * 0.58f)
                val midY = size.height / 2f
                val playheadX = progress.coerceIn(0f, 1f) * size.width

                bars.forEachIndexed { idx, amp ->
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    val barFraction = idx.toFloat() / bars.size
                    val barHeight = max(5.dp.toPx(), amp * size.height * 0.88f)
                    val top = midY - barHeight / 2f
                    val isPlayed = barFraction <= progress

                    drawRoundRect(
                        color = if (isPlayed) activeAccent else Color(0xFF333D54),
                        topLeft = Offset(x, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }

                // Playhead needle
                drawLine(
                    color = Color.White,
                    start = Offset(playheadX, 2.dp.toPx()),
                    end = Offset(playheadX, size.height - 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    color = activeAccent,
                    radius = 4.dp.toPx(),
                    center = Offset(playheadX, 5.dp.toPx())
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTimePrecise(currentMs),
                style = MaterialTheme.typography.labelMedium,
                color = activeAccent
            )
            Text(
                text = if (isPlayingOriginal) "ĐANG PHÁT: BẢN GỐC" else "ĐANG PHÁT: ĐÃ CHỈNH",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = formatTimePrecise(totalMs),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

fun formatTimePrecise(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalTenths = safeMs / 100L
    val tenths = totalTenths % 10
    val totalSecs = totalTenths / 10
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return "%02d:%02d.%d".format(mins, secs, tenths)
}

fun formatTimeShort(ms: Long): String {
    val totalSecs = (ms.coerceAtLeast(0L) + 500L) / 1000L
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return "%02d:%02d".format(mins, secs)
}
