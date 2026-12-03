package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.audio.PlaybackState
import com.example.audio.VoicePreset
import com.example.data.CustomPresetEntity
import com.example.data.RecordingEntity
import com.example.ui.components.formatSignedSemitones
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    recordings: List<RecordingEntity>,
    customPresets: List<CustomPresetEntity>,
    libraryPlayingId: Long?,
    playbackState: PlaybackState,
    onTogglePlayRecording: (RecordingEntity) -> Unit,
    onOpenInStudio: (RecordingEntity) -> Unit,
    onRenameRecording: (RecordingEntity, String) -> Unit,
    onDeleteRecording: (RecordingEntity) -> Unit,
    onExportRecordingToUri: (RecordingEntity, Uri) -> Unit,
    onShareRecording: (RecordingEntity) -> Unit,
    onApplyCustomPreset: (VoicePreset) -> Unit,
    onDeleteCustomPreset: (CustomPresetEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var renamingTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var pendingExportRecording by remember { mutableStateOf<RecordingEntity?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        val rec = pendingExportRecording
        pendingExportRecording = null
        if (uri != null && rec != null) {
            onExportRecordingToUri(rec, uri)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.library_title),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = StudioSurfaceElevated,
                contentColor = CyanAccent,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = CyanAccent
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = stringResource(R.string.library_recordings_tab, recordings.size),
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    selectedContentColor = CyanAccent,
                    unselectedContentColor = TextSecondary,
                    modifier = Modifier.testTag("library_tab_recordings")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = stringResource(R.string.library_presets_tab, customPresets.size),
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    selectedContentColor = AmberWarm,
                    unselectedContentColor = TextSecondary,
                    modifier = Modifier.testTag("library_tab_presets")
                )
            }

            if (selectedTab == 0) {
                if (recordings.isEmpty()) {
                    LibraryEmptyState(
                        title = stringResource(R.string.library_empty_title),
                        desc = stringResource(R.string.library_empty_desc)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(recordings, key = { it.id }) { item ->
                            val isPlayingThis = libraryPlayingId == item.id && playbackState.isPlaying
                            RecordingRowCard(
                                recording = item,
                                isPlaying = isPlayingThis,
                                onTogglePlay = { onTogglePlayRecording(item) },
                                onOpenStudio = { onOpenInStudio(item) },
                                onRename = { renamingTarget = item },
                                onExport = {
                                    pendingExportRecording = item
                                    val safeName = item.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                                    exportLauncher.launch("${safeName}.wav")
                                },
                                onShare = { onShareRecording(item) },
                                onDelete = { onDeleteRecording(item) }
                            )
                        }
                    }
                }
            } else {
                if (customPresets.isEmpty()) {
                    LibraryEmptyState(
                        title = "Chưa có preset tự lưu",
                        desc = "Khi tùy chỉnh tay các thông số trong Chỉnh âm, hãy nhấn biểu tượng Lưu Preset để tái sử dụng nhanh cho các bản thu sau."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(customPresets, key = { it.id }) { presetEntity ->
                            val preset = presetEntity.toVoicePreset()
                            CustomPresetRowCard(
                                presetEntity = presetEntity,
                                onApply = { onApplyCustomPreset(preset) },
                                onDelete = { onDeleteCustomPreset(presetEntity) }
                            )
                        }
                    }
                }
            }
        }
    }

    renamingTarget?.let { target ->
        var titleInput by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renamingTarget = null },
            containerColor = StudioSurfaceElevated,
            title = {
                Text(text = stringResource(R.string.dialog_rename_title), color = TextPrimary)
            },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_recording_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleInput.isNotBlank()) {
                            onRenameRecording(target, titleInput)
                            renamingTarget = null
                        }
                    },
                    enabled = titleInput.isNotBlank()
                ) {
                    Text(stringResource(R.string.dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTarget = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun RecordingRowCard(
    recording: RecordingEntity,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onOpenStudio: () -> Unit,
    onRename: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val dateText = remember(recording.createdAt) {
        SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.getDefault()).format(Date(recording.createdAt))
    }

    Surface(
        onClick = onOpenStudio,
        shape = RoundedCornerShape(18.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (isPlaying) CyanAccent.copy(alpha = 0.6f) else StudioOutlineSubtle
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recording_card_${recording.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) CoralPrimary else CyanAccent.copy(alpha = 0.16f))
                    .testTag("play_recording_${recording.id}")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Dừng phát" else "Phát bản thu",
                    tint = if (isPlaying) Color.White else CyanAccent
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recording.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatTimeShort(recording.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (recording.isTunedCopy) CoralPrimary.copy(alpha = 0.14f)
                            else StudioSurface
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = recording.appliedPresetName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (recording.isTunedCopy) CoralPrimary else TextSecondary
                    )
                }
            }

            IconButton(
                onClick = onOpenStudio,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("tune_recording_${recording.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Chỉnh âm bản thu này",
                    tint = CyanAccent
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("menu_recording_${recording.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Tùy chọn khác",
                        tint = TextSecondary
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = StudioSurface
                ) {
                    DropdownMenuItem(
                        text = { Text("Đổi tên", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = TextSecondary) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Xuất WAV", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.Download, null, tint = CyanAccent) },
                        onClick = {
                            menuExpanded = false
                            onExport()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Chia sẻ", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.Share, null, tint = AmberWarm) },
                        onClick = {
                            menuExpanded = false
                            onShare()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.dialog_delete), color = CoralPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = CoralPrimary) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomPresetRowCard(
    presetEntity: CustomPresetEntity,
    onApply: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AmberWarm.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = AmberWarm
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = presetEntity.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Pitch ${formatSignedSemitones(presetEntity.pitchSemitones)} • Formant ${formatSignedSemitones(presetEntity.formantSemitones)} • Speed %.2fx".format(presetEntity.speedMultiplier),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(containerColor = AmberWarm, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Text("Áp dụng", style = MaterialTheme.typography.labelLarge)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Xóa preset",
                    tint = CoralPrimary
                )
            }
        }
    }
}

@Composable
private fun LibraryEmptyState(
    title: String,
    desc: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(StudioSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
