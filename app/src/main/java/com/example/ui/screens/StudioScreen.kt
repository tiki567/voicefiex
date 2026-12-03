package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.BuiltInPresets
import com.example.audio.PlaybackState
import com.example.audio.VoicePreset
import com.example.audio.VoiceTuningParams
import com.example.data.CustomPresetEntity
import com.example.ui.StudioUiState
import com.example.ui.components.InteractiveWaveformPlayer
import com.example.ui.components.PresetChipCard
import com.example.ui.components.StudioParameterSlider
import com.example.ui.components.StudioSwitchRow
import com.example.ui.components.formatPercent
import com.example.ui.components.formatSignedDb
import com.example.ui.components.formatSignedSemitones
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    studioState: StudioUiState,
    playbackState: PlaybackState,
    customPresets: List<CustomPresetEntity>,
    onGoToRecord: () -> Unit,
    onApplyPreset: (VoicePreset) -> Unit,
    onUpdateParams: ((VoiceTuningParams) -> VoiceTuningParams) -> Unit,
    onResetParams: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onSetCompareOriginal: (Boolean) -> Unit,
    onSaveTunedCopy: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onExportWavUri: (Uri) -> Unit,
    onShareAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRecording = studioState.activeRecording
    if (activeRecording == null) {
        StudioEmptyState(onGoToRecord = onGoToRecord, modifier = modifier)
        return
    }

    var selectedRackTab by remember { mutableIntStateOf(0) }
    var showSavePresetDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        uri?.let(onExportWavUri)
    }

    val allPresets = remember(customPresets) {
        customPresets.map { it.toVoicePreset() } + BuiltInPresets.all
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Studio Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeRecording.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyanAccent.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = studioState.activePresetLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                        }
                        if (studioState.isProcessingDsp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 2.dp,
                                    color = AmberWarm
                                )
                                Text(
                                    text = stringResource(R.string.studio_processing),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberWarm
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onResetParams,
                        modifier = Modifier.size(48.dp).testTag("reset_params_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.studio_reset_params),
                            tint = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = { showSavePresetDialog = true },
                        modifier = Modifier.size(48.dp).testTag("save_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = stringResource(R.string.studio_save_preset),
                            tint = AmberWarm
                        )
                    }
                }
            }

            // Waveform & Transport Console
            val activeWave = if (playbackState.playingOriginal) {
                studioState.originalWaveform
            } else {
                studioState.processedWaveform
            }

            InteractiveWaveformPlayer(
                waveform = activeWave,
                progress = playbackState.progress,
                currentMs = playbackState.currentMs,
                totalMs = playbackState.totalMs,
                isPlayingOriginal = playbackState.playingOriginal,
                onSeek = onSeek
            )

            // Play / Loop / A-B Compare Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = if (playbackState.playingOriginal) CoralPrimary else CyanAccent,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("studio_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Tạm dừng" else "Phát",
                            tint = Color.Black,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleLoop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (playbackState.isLooping) CyanAccent.copy(alpha = 0.16f) else StudioSurfaceElevated)
                        .border(
                            1.dp,
                            if (playbackState.isLooping) CyanAccent else StudioOutlineSubtle,
                            CircleShape
                        )
                        .testTag("studio_loop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = "Lặp lại",
                        tint = if (playbackState.isLooping) CyanAccent else TextSecondary
                    )
                }

                // Instant A/B Compare Switch (Tuned vs Original)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioSurfaceElevated)
                        .border(1.dp, StudioOutlineSubtle, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = { onSetCompareOriginal(false) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (!playbackState.playingOriginal) CyanAccent.copy(alpha = 0.2f) else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .testTag("ab_tuned_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Đã chỉnh",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!playbackState.playingOriginal) CyanAccent else TextSecondary
                            )
                        }
                    }

                    Surface(
                        onClick = { onSetCompareOriginal(true) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (playbackState.playingOriginal) CoralPrimary.copy(alpha = 0.22f) else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .testTag("ab_original_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CompareArrows,
                                contentDescription = null,
                                tint = if (playbackState.playingOriginal) CoralPrimary else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Gốc",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (playbackState.playingOriginal) CoralPrimary else TextSecondary
                            )
                        }
                    }
                }
            }

            // Quick Presets Carousel
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.studio_presets_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 6.dp)
                ) {
                    items(allPresets, key = { it.id }) { preset ->
                        PresetChipCard(
                            preset = preset,
                            selected = studioState.activePresetId == preset.id,
                            onClick = { onApplyPreset(preset) }
                        )
                    }
                }
            }

            // Manual Tuning Console Header & 4 Tabs
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = stringResource(R.string.studio_manual_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.studio_unlimited_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                val rackTabs = listOf(
                    stringResource(R.string.tab_voice_pitch),
                    stringResource(R.string.tab_clean_enhance),
                    stringResource(R.string.tab_eq_filter),
                    stringResource(R.string.tab_fx_space)
                )

                ScrollableTabRow(
                    selectedTabIndex = selectedRackTab,
                    containerColor = StudioSurfaceElevated,
                    contentColor = CyanAccent,
                    edgePadding = 4.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedRackTab]),
                            color = CyanAccent
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    rackTabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedRackTab == index,
                            onClick = { selectedRackTab = index },
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            },
                            selectedContentColor = CyanAccent,
                            unselectedContentColor = TextSecondary,
                            modifier = Modifier.testTag("studio_rack_tab_$index")
                        )
                    }
                }

                when (selectedRackTab) {
                    0 -> VoicePitchTabContent(
                        params = studioState.params,
                        onUpdateParams = onUpdateParams
                    )
                    1 -> CleanEnhanceTabContent(
                        params = studioState.params,
                        onUpdateParams = onUpdateParams
                    )
                    2 -> EqFilterTabContent(
                        params = studioState.params,
                        onUpdateParams = onUpdateParams
                    )
                    else -> SpaceFxTabContent(
                        params = studioState.params,
                        onUpdateParams = onUpdateParams
                    )
                }
            }

            // Save / Export / Share Action Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSaveTunedCopy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .testTag("save_tuned_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.studio_save_copy),
                        maxLines = 1
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val safeFile = activeRecording.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                        exportLauncher.launch("${safeFile}_voxtune.wav")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("export_wav_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.studio_export_wav),
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onShareAudio,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("share_audio_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.studio_share),
                        tint = CyanAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = StudioSurfaceElevated,
            title = {
                Text(
                    text = stringResource(R.string.dialog_save_preset_title),
                    color = TextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.dialog_preset_name_hint)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (presetName.isNotBlank()) {
                            onSaveCustomPreset(presetName)
                            showSavePresetDialog = false
                        }
                    },
                    enabled = presetName.isNotBlank(),
                    modifier = Modifier.testTag("confirm_save_preset_button")
                ) {
                    Text(stringResource(R.string.dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun VoicePitchTabContent(
    params: VoiceTuningParams,
    onUpdateParams: ((VoiceTuningParams) -> VoiceTuningParams) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CoralPrimary.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.TipsAndUpdates,
                    contentDescription = null,
                    tint = CoralPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Gợi ý tự chỉnh giọng nữ: kéo Cao độ +5.0 → +7.0 st kết hợp Âm sắc (Formant) +2.5 → +4.0 st và Giảm chói (De-Esser) ~35%. Mọi thông số đều cho phép tăng/giảm không giới hạn.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }

        StudioParameterSlider(
            title = stringResource(R.string.param_pitch),
            hint = stringResource(R.string.param_pitch_hint),
            valueText = formatSignedSemitones(params.pitchSemitones),
            value = params.pitchSemitones,
            defaultRange = -12f..12f,
            stepAmount = 0.5f,
            unitLabel = "st",
            accentColor = CoralPrimary,
            sliderTestTag = "slider_pitch",
            onValueChange = { v ->
                val snapped = (v * 10f).roundToInt() / 10f
                onUpdateParams { it.copy(pitchSemitones = snapped) }
            }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_formant),
            hint = stringResource(R.string.param_formant_hint),
            valueText = formatSignedSemitones(params.formantSemitones),
            value = params.formantSemitones,
            defaultRange = -6f..6f,
            stepAmount = 0.5f,
            unitLabel = "st",
            accentColor = CyanAccent,
            sliderTestTag = "slider_formant",
            onValueChange = { v ->
                val snapped = (v * 10f).roundToInt() / 10f
                onUpdateParams { it.copy(formantSemitones = snapped) }
            }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_speed),
            valueText = "%.2fx".format(params.speedMultiplier),
            value = params.speedMultiplier,
            defaultRange = 0.6f..1.6f,
            stepAmount = 0.05f,
            unitLabel = "x",
            hardMin = 0.1f,
            accentColor = AmberWarm,
            sliderTestTag = "slider_speed",
            onValueChange = { v ->
                val snapped = (v * 20f).roundToInt() / 20f
                onUpdateParams { it.copy(speedMultiplier = snapped) }
            }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_vibrato),
            valueText = formatPercent(params.vibratoIntensity),
            value = params.vibratoIntensity,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            accentColor = CyanAccent,
            sliderTestTag = "slider_vibrato",
            onValueChange = { v ->
                onUpdateParams { it.copy(vibratoIntensity = v) }
            }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_vibrato_rate),
            valueText = "%.1f Hz".format(params.vibratoRateHz),
            value = params.vibratoRateHz,
            defaultRange = 1f..12f,
            stepAmount = 0.5f,
            unitLabel = "Hz",
            hardMin = 0.2f,
            accentColor = CyanAccent,
            sliderTestTag = "slider_vibrato_rate",
            onValueChange = { v ->
                onUpdateParams { it.copy(vibratoRateHz = (v * 10f).roundToInt() / 10f) }
            }
        )
    }
}

@Composable
private fun CleanEnhanceTabContent(
    params: VoiceTuningParams,
    onUpdateParams: ((VoiceTuningParams) -> VoiceTuningParams) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioParameterSlider(
            title = stringResource(R.string.param_noise_gate),
            hint = stringResource(R.string.param_noise_gate_hint),
            valueText = formatPercent(params.noiseGateStrength),
            value = params.noiseGateStrength,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            accentColor = CyanAccent,
            sliderTestTag = "slider_noise_gate",
            onValueChange = { v -> onUpdateParams { it.copy(noiseGateStrength = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_compressor),
            hint = stringResource(R.string.param_compressor_hint),
            valueText = formatPercent(params.compressorAmount),
            value = params.compressorAmount,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            accentColor = AmberWarm,
            sliderTestTag = "slider_compressor",
            onValueChange = { v -> onUpdateParams { it.copy(compressorAmount = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_deesser),
            hint = stringResource(R.string.param_deesser_hint),
            valueText = formatPercent(params.deEsserStrength),
            value = params.deEsserStrength,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            accentColor = CyanAccent,
            sliderTestTag = "slider_deesser",
            onValueChange = { v -> onUpdateParams { it.copy(deEsserStrength = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_warmth),
            hint = stringResource(R.string.param_warmth_hint),
            valueText = formatPercent(params.warmthDrive),
            value = params.warmthDrive,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            accentColor = CoralPrimary,
            sliderTestTag = "slider_warmth",
            onValueChange = { v -> onUpdateParams { it.copy(warmthDrive = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_output_gain),
            valueText = formatSignedDb(params.outputGainDb),
            value = params.outputGainDb,
            defaultRange = -18f..18f,
            stepAmount = 1f,
            unitLabel = "dB",
            accentColor = AmberWarm,
            sliderTestTag = "slider_output_gain",
            onValueChange = { v ->
                onUpdateParams { it.copy(outputGainDb = (v * 10f).roundToInt() / 10f) }
            }
        )

        StudioSwitchRow(
            title = stringResource(R.string.param_auto_trim),
            subtitle = "Tự động cắt bỏ khoảng lặng dư thừa ở đầu và cuối bản thu",
            checked = params.autoTrimSilence,
            onCheckedChange = { checked -> onUpdateParams { it.copy(autoTrimSilence = checked) } },
            accentColor = CyanAccent,
            testTag = "switch_auto_trim"
        )

        StudioSwitchRow(
            title = stringResource(R.string.param_normalize),
            subtitle = "Tự động tối ưu âm lượng đầu ra rõ nét, chống vỡ tiếng",
            checked = params.normalizeEnabled,
            onCheckedChange = { checked -> onUpdateParams { it.copy(normalizeEnabled = checked) } },
            accentColor = AmberWarm,
            testTag = "switch_normalize"
        )
    }
}

@Composable
private fun EqFilterTabContent(
    params: VoiceTuningParams,
    onUpdateParams: ((VoiceTuningParams) -> VoiceTuningParams) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.param_eq_title),
            style = MaterialTheme.typography.titleSmall,
            color = TextSecondary
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_eq_bass),
            valueText = formatSignedDb(params.bassGainDb),
            value = params.bassGainDb,
            defaultRange = -12f..12f,
            stepAmount = 1f,
            unitLabel = "dB",
            accentColor = CoralPrimary,
            sliderTestTag = "slider_eq_bass",
            onValueChange = { v -> onUpdateParams { it.copy(bassGainDb = (v * 10f).roundToInt() / 10f) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_eq_mid),
            valueText = formatSignedDb(params.midGainDb),
            value = params.midGainDb,
            defaultRange = -12f..12f,
            stepAmount = 1f,
            unitLabel = "dB",
            accentColor = AmberWarm,
            sliderTestTag = "slider_eq_mid",
            onValueChange = { v -> onUpdateParams { it.copy(midGainDb = (v * 10f).roundToInt() / 10f) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_eq_treble),
            valueText = formatSignedDb(params.trebleGainDb),
            value = params.trebleGainDb,
            defaultRange = -12f..12f,
            stepAmount = 1f,
            unitLabel = "dB",
            accentColor = CyanAccent,
            sliderTestTag = "slider_eq_treble",
            onValueChange = { v -> onUpdateParams { it.copy(trebleGainDb = (v * 10f).roundToInt() / 10f) } }
        )

        StudioSwitchRow(
            title = stringResource(R.string.param_highpass),
            subtitle = "Bật bộ lọc cắt ù nền & tiếng bật hơi micro ở tần số thấp",
            checked = params.highPassEnabled,
            onCheckedChange = { checked -> onUpdateParams { it.copy(highPassEnabled = checked) } },
            accentColor = CyanAccent,
            testTag = "switch_highpass"
        )

        if (params.highPassEnabled) {
            StudioParameterSlider(
                title = stringResource(R.string.param_highpass_hz),
                valueText = "${params.highPassHz.roundToInt()} Hz",
                value = params.highPassHz,
                defaultRange = 30f..500f,
                stepAmount = 10f,
                unitLabel = "Hz",
                hardMin = 15f,
                hardMax = 18000f,
                accentColor = CyanAccent,
                sliderTestTag = "slider_highpass_hz",
                onValueChange = { v -> onUpdateParams { it.copy(highPassHz = v) } }
            )
        }

        StudioParameterSlider(
            title = stringResource(R.string.param_lowpass_hz),
            hint = "Giảm xuống ~3000 Hz để tạo chất giọng bộ đàm / điện thoại",
            valueText = if (params.lowPassHz >= 19500f) "Mở hết (20 kHz)" else "${params.lowPassHz.roundToInt()} Hz",
            value = params.lowPassHz,
            defaultRange = 800f..20000f,
            stepAmount = 250f,
            unitLabel = "Hz",
            hardMin = 250f,
            hardMax = 20000f,
            accentColor = AmberWarm,
            sliderTestTag = "slider_lowpass_hz",
            onValueChange = { v -> onUpdateParams { it.copy(lowPassHz = v) } }
        )
    }
}

@Composable
private fun SpaceFxTabContent(
    params: VoiceTuningParams,
    onUpdateParams: ((VoiceTuningParams) -> VoiceTuningParams) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioParameterSlider(
            title = stringResource(R.string.param_chorus),
            valueText = formatPercent(params.chorusMix),
            value = params.chorusMix,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            accentColor = CyanAccent,
            sliderTestTag = "slider_chorus",
            onValueChange = { v -> onUpdateParams { it.copy(chorusMix = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_reverb),
            valueText = formatPercent(params.reverbMix),
            value = params.reverbMix,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            accentColor = CyanAccent,
            sliderTestTag = "slider_reverb",
            onValueChange = { v -> onUpdateParams { it.copy(reverbMix = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_reverb_room),
            valueText = formatPercent(params.reverbRoomSize),
            value = params.reverbRoomSize,
            defaultRange = 0.1f..1.2f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0.1f,
            accentColor = CyanAccent,
            sliderTestTag = "slider_reverb_room",
            onValueChange = { v -> onUpdateParams { it.copy(reverbRoomSize = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_echo),
            valueText = formatPercent(params.echoMix),
            value = params.echoMix,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            accentColor = AmberWarm,
            sliderTestTag = "slider_echo",
            onValueChange = { v -> onUpdateParams { it.copy(echoMix = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_echo_delay),
            valueText = "${params.echoDelayMs.roundToInt()} ms",
            value = params.echoDelayMs,
            defaultRange = 80f..800f,
            stepAmount = 20f,
            unitLabel = "ms",
            hardMin = 10f,
            accentColor = AmberWarm,
            sliderTestTag = "slider_echo_delay",
            onValueChange = { v -> onUpdateParams { it.copy(echoDelayMs = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_echo_feedback),
            valueText = formatPercent(params.echoFeedback),
            value = params.echoFeedback,
            defaultRange = 0f..0.9f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            hardMax = 0.94f,
            accentColor = AmberWarm,
            sliderTestTag = "slider_echo_feedback",
            onValueChange = { v -> onUpdateParams { it.copy(echoFeedback = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_robot),
            valueText = formatPercent(params.robotIntensity),
            value = params.robotIntensity,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            hardMax = 1f,
            accentColor = CoralPrimary,
            sliderTestTag = "slider_robot",
            onValueChange = { v -> onUpdateParams { it.copy(robotIntensity = v) } }
        )

        StudioParameterSlider(
            title = stringResource(R.string.param_bitcrush),
            valueText = formatPercent(params.bitcrushAmount),
            value = params.bitcrushAmount,
            defaultRange = 0f..1f,
            stepAmount = 0.05f,
            displayMultiplier = 100f,
            unitLabel = "%",
            hardMin = 0f,
            hardMax = 1f,
            accentColor = CoralPrimary,
            sliderTestTag = "slider_bitcrush",
            onValueChange = { v -> onUpdateParams { it.copy(bitcrushAmount = v) } }
        )
    }
}

@Composable
private fun StudioEmptyState(
    onGoToRecord: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioOutlineSubtle),
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(CyanAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.studio_empty_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.studio_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onGoToRecord,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .height(48.dp)
                        .testTag("empty_studio_record_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.studio_go_record))
                }
            }
        }
    }
}
