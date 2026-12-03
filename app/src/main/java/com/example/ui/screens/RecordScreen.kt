package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.RecorderTelemetry
import com.example.ui.components.LiveRecordingWaveform
import com.example.ui.components.formatTimePrecise
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun RecordScreen(
    telemetry: RecorderTelemetry,
    onStartRecording: () -> Unit,
    onTogglePause: () -> Unit,
    onCancelRecording: () -> Unit,
    onFinishRecording: () -> Unit,
    onImportAudioUri: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            onStartRecording()
        }
    }

    val audioImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onImportAudioUri)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "mic_halo")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    val buttonScale by animateFloatAsState(
        targetValue = if (telemetry.isRecording && !telemetry.isPaused) 1.06f else 1f,
        animationSpec = spring(),
        label = "rec_btn_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.record_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.record_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (!telemetry.isRecording) {
                    OutlinedButton(
                        onClick = { audioImportLauncher.launch(arrayOf("audio/*")) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StudioOutline),
                        modifier = Modifier.testTag("import_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileOpen,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.record_import_audio),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }

            if (!hasMicPermission) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = CoralPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.record_permission_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.record_permission_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                            modifier = Modifier.testTag("grant_mic_permission_button")
                        ) {
                            Text(text = stringResource(R.string.record_permission_button))
                        }
                    }
                }
            }

            // Live Waveform Card + Timer + dB telemetry
            LiveRecordingWaveform(
                bars = telemetry.liveWaveform,
                isRecording = telemetry.isRecording,
                isPaused = telemetry.isPaused,
                levelNormalized = telemetry.levelNormalized
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (telemetry.isRecording) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (telemetry.isPaused) AmberWarm else CoralPrimary)
                        )
                    }
                    Text(
                        text = when {
                            !telemetry.isRecording -> stringResource(R.string.record_tap_to_start)
                            telemetry.isPaused -> stringResource(R.string.record_paused)
                            else -> stringResource(R.string.record_recording)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = when {
                            !telemetry.isRecording -> TextSecondary
                            telemetry.isPaused -> AmberWarm
                            else -> CoralPrimary
                        }
                    )
                }

                Text(
                    text = formatTimePrecise(telemetry.elapsedMs),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                    ),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${stringResource(R.string.record_input_level)}: ${telemetry.currentDb.roundToInt()} dB",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (telemetry.levelNormalized > 0.7f) CoralPrimary else TextMuted
                )
            }

            // Main Tactile Record Stage
            Box(
                modifier = Modifier
                    .size(164.dp),
                contentAlignment = Alignment.Center
            ) {
                // Acoustic reactive rings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseRadius = size.minDimension * 0.36f
                    val reactiveExpand = telemetry.levelNormalized * 18.dp.toPx()
                    if (telemetry.isRecording && !telemetry.isPaused) {
                        drawCircle(
                            color = CoralPrimary.copy(alpha = 0.18f),
                            radius = baseRadius * haloScale + reactiveExpand
                        )
                        drawCircle(
                            color = CyanAccent.copy(alpha = 0.25f),
                            radius = baseRadius * 1.15f + reactiveExpand * 0.5f,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    } else {
                        drawCircle(
                            color = StudioOutlineSubtle,
                            radius = baseRadius * 1.18f,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (!telemetry.isRecording) {
                            if (hasMicPermission) {
                                onStartRecording()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        } else {
                            onFinishRecording()
                        }
                    },
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .size(104.dp)
                        .scale(buttonScale)
                        .testTag("record_main_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = if (telemetry.isRecording) {
                                        listOf(CoralPrimary, Color(0xFFD9264B))
                                    } else {
                                        listOf(CoralPrimary, CoralContainer)
                                    }
                                )
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (telemetry.isRecording) Icons.Rounded.Check else Icons.Rounded.Mic,
                            contentDescription = if (telemetry.isRecording) {
                                stringResource(R.string.record_finish_and_tune)
                            } else {
                                stringResource(R.string.record_tap_to_start)
                            },
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }
            }

            // Recording Action Controls when active
            AnimatedVisibility(visible = telemetry.isRecording) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCancelRecording,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, StudioOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("cancel_recording_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.record_cancel),
                                color = TextSecondary
                            )
                        }

                        OutlinedButton(
                            onClick = onTogglePause,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (telemetry.isPaused) EmeraldActive else AmberWarm),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("pause_resume_recording_button")
                        ) {
                            Icon(
                                imageVector = if (telemetry.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null,
                                tint = if (telemetry.isPaused) EmeraldActive else AmberWarm,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (telemetry.isPaused) R.string.record_resume else R.string.record_pause
                                ),
                                color = if (telemetry.isPaused) EmeraldActive else AmberWarm
                            )
                        }
                    }

                    Button(
                        onClick = onFinishRecording,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = Color.Black),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("finish_and_tune_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.record_finish_and_tune),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Studio Tips Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioOutlineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AmberWarm.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TipsAndUpdates,
                            contentDescription = null,
                            tint = AmberWarm,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Mẹo thu & chỉnh giọng tự nhiên",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Giữ micro cách miệng 15–20 cm và nói rõ ràng. Sau khi thu xong, bạn có thể dùng preset \"Giọng Nữ Dịu\" hoặc tự kéo thanh Cao độ (+5 đến +7 st) kết hợp Âm sắc Formant (+3 st) để tạo giọng nữ tự nhiên.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
