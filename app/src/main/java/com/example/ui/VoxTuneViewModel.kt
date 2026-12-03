package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioDspProcessor
import com.example.audio.AudioPlayerController
import com.example.audio.BuiltInPresets
import com.example.audio.PlaybackState
import com.example.audio.RecorderTelemetry
import com.example.audio.VoicePreset
import com.example.audio.VoiceRecorder
import com.example.audio.VoiceTuningParams
import com.example.audio.WavAudioIO
import com.example.data.CustomPresetEntity
import com.example.data.RecordingEntity
import com.example.data.StudioRepository
import com.example.data.VoxTuneDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class StudioUiState(
    val activeRecording: RecordingEntity? = null,
    val activePresetId: String = BuiltInPresets.Original.id,
    val activePresetLabel: String = BuiltInPresets.Original.name,
    val params: VoiceTuningParams = BuiltInPresets.Original.params,
    val isProcessingDsp: Boolean = false,
    val originalWaveform: List<Float> = emptyList(),
    val processedWaveform: List<Float> = emptyList(),
    val processedDurationMs: Long = 0L,
    val libraryPlayingId: Long? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(FlowPreview::class)
class VoxTuneViewModel(application: Application) : AndroidViewModel(application) {

    private val database = VoxTuneDatabase.getInstance(application)
    private val repository = StudioRepository(application, database.voxTuneDao())
    private val recorder = VoiceRecorder()
    private val player = AudioPlayerController()

    val recorderTelemetry: StateFlow<RecorderTelemetry> = recorder.telemetry
    val playbackState: StateFlow<PlaybackState> = player.state

    val recordings: StateFlow<List<RecordingEntity>> = repository.recordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customPresets: StateFlow<List<CustomPresetEntity>> = repository.customPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _studioState = MutableStateFlow(StudioUiState())
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private val dspTrigger = MutableStateFlow(0L)
    private var rawSamples: FloatArray = FloatArray(0)
    private var processedSamples: FloatArray = FloatArray(0)

    init {
        viewModelScope.launch {
            dspTrigger
                .debounce(85L)
                .collectLatest {
                    reprocessActiveAudio()
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        recorder.cancelRecording()
        player.stop()
    }

    fun startRecording() {
        player.stop()
        _studioState.update { it.copy(libraryPlayingId = null, errorMessage = null) }
        val result = recorder.startRecording(viewModelScope)
        if (result.isFailure) {
            _studioState.update {
                it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Không thể bắt đầu thu âm")
            }
        }
    }

    fun togglePauseRecording() {
        recorder.togglePause()
    }

    fun cancelRecording() {
        recorder.cancelRecording()
    }

    fun finishRecording(onReadyForStudio: () -> Unit) {
        viewModelScope.launch {
            val captured = withContext(Dispatchers.Default) {
                recorder.finishRecording()
            }
            if (captured.size < WavAudioIO.SAMPLE_RATE / 4) {
                _studioState.update {
                    it.copy(errorMessage = "Đoạn thu quá ngắn. Hãy thu ít nhất 0.5 giây.")
                }
                return@launch
            }
            val saved = repository.saveAudioClip(
                samples = captured,
                presetName = BuiltInPresets.Original.name,
                isTunedCopy = false
            )
            loadSamplesIntoStudio(saved, captured, BuiltInPresets.Original)
            onReadyForStudio()
        }
    }

    fun importAudioUri(uri: Uri, onReadyForStudio: () -> Unit) {
        viewModelScope.launch {
            _studioState.update { it.copy(isProcessingDsp = true, errorMessage = null) }
            try {
                val displayName = resolveDisplayName(uri)
                val (entity, samples) = repository.importFromUri(uri, displayName)
                loadSamplesIntoStudio(entity, samples, BuiltInPresets.Original)
                _studioState.update {
                    it.copy(statusMessage = "Đã nhập \"${entity.title}\" vào phòng chỉnh âm")
                }
                onReadyForStudio()
            } catch (e: Exception) {
                _studioState.update {
                    it.copy(
                        isProcessingDsp = false,
                        errorMessage = e.message ?: "Không thể đọc tệp âm thanh này"
                    )
                }
            }
        }
    }

    fun openRecordingInStudio(recording: RecordingEntity, onReadyForStudio: () -> Unit) {
        viewModelScope.launch {
            player.stop()
            _studioState.update { it.copy(libraryPlayingId = null, isProcessingDsp = true) }
            val samples = repository.loadSamples(recording.filePath)
            if (samples.isEmpty()) {
                _studioState.update {
                    it.copy(
                        isProcessingDsp = false,
                        errorMessage = "Không tìm thấy dữ liệu tệp âm thanh"
                    )
                }
                return@launch
            }
            loadSamplesIntoStudio(recording, samples, BuiltInPresets.Original)
            onReadyForStudio()
        }
    }

    fun applyPresetAndOpenStudio(preset: VoicePreset, onReadyForStudio: () -> Unit) {
        applyPreset(preset)
        onReadyForStudio()
    }

    private fun loadSamplesIntoStudio(
        recording: RecordingEntity,
        samples: FloatArray,
        initialPreset: VoicePreset
    ) {
        rawSamples = samples
        processedSamples = samples.copyOf()
        val origWave = WavAudioIO.extractWaveformPeaks(samples, 90)
        player.setCompareOriginal(false)
        player.setAudioBuffers(rawSamples, processedSamples, resetPosition = true)
        _studioState.update {
            it.copy(
                activeRecording = recording,
                activePresetId = initialPreset.id,
                activePresetLabel = initialPreset.name,
                params = initialPreset.params,
                isProcessingDsp = false,
                originalWaveform = origWave,
                processedWaveform = origWave,
                processedDurationMs = WavAudioIO.durationMs(samples.size),
                libraryPlayingId = null
            )
        }
        if (!initialPreset.params.isNeutral) {
            dspTrigger.value = System.nanoTime()
        }
    }

    fun applyPreset(preset: VoicePreset) {
        _studioState.update {
            it.copy(
                activePresetId = preset.id,
                activePresetLabel = preset.name,
                params = preset.params,
                isProcessingDsp = rawSamples.isNotEmpty()
            )
        }
        if (rawSamples.isNotEmpty()) {
            dspTrigger.value = System.nanoTime()
        }
    }

    fun updateParams(transform: (VoiceTuningParams) -> VoiceTuningParams) {
        _studioState.update { current ->
            val updated = transform(current.params)
            current.copy(
                activePresetId = "custom",
                activePresetLabel = "Tùy chỉnh tay",
                params = updated,
                isProcessingDsp = rawSamples.isNotEmpty()
            )
        }
        if (rawSamples.isNotEmpty()) {
            dspTrigger.value = System.nanoTime()
        }
    }

    fun resetToOriginal() {
        applyPreset(BuiltInPresets.Original)
    }

    private suspend fun reprocessActiveAudio() {
        val source = rawSamples
        if (source.isEmpty()) return
        val params = _studioState.value.params
        _studioState.update { it.copy(isProcessingDsp = true) }

        val result = withContext(Dispatchers.Default) {
            val processed = AudioDspProcessor.process(source, params)
            val wave = WavAudioIO.extractWaveformPeaks(processed, 90)
            processed to wave
        }

        processedSamples = result.first
        player.setAudioBuffers(rawSamples, processedSamples, resetPosition = false)
        _studioState.update {
            it.copy(
                isProcessingDsp = false,
                processedWaveform = result.second,
                processedDurationMs = WavAudioIO.durationMs(processedSamples.size)
            )
        }
    }

    fun toggleStudioPlayback() {
        _studioState.update { it.copy(libraryPlayingId = null) }
        player.togglePlayPause(viewModelScope)
    }

    fun seekStudio(fraction: Float) {
        player.seekTo(fraction)
    }

    fun toggleLoop() {
        player.toggleLoop()
    }

    fun setCompareOriginal(compareOriginal: Boolean) {
        player.setCompareOriginal(compareOriginal)
    }

    fun toggleLibraryPlayback(recording: RecordingEntity) {
        val currentPlayingId = _studioState.value.libraryPlayingId
        if (currentPlayingId == recording.id && playbackState.value.isPlaying) {
            player.stop()
            _studioState.update { it.copy(libraryPlayingId = null) }
            return
        }
        viewModelScope.launch {
            player.stop()
            val samples = repository.loadSamples(recording.filePath)
            if (samples.isEmpty()) {
                _studioState.update { it.copy(errorMessage = "Không thể mở tệp âm thanh") }
                return@launch
            }
            player.setCompareOriginal(false)
            player.setAudioBuffers(samples, samples, resetPosition = true)
            _studioState.update { it.copy(libraryPlayingId = recording.id) }
            player.play(viewModelScope)
        }
    }

    fun saveTunedCopy() {
        val currentRec = _studioState.value.activeRecording ?: return
        val toSave = if (processedSamples.isNotEmpty()) processedSamples else rawSamples
        if (toSave.isEmpty()) return

        viewModelScope.launch {
            val presetLabel = _studioState.value.activePresetLabel
            val cleanBase = currentRec.title.substringBefore(" (")
            val newTitle = "$cleanBase ($presetLabel)"
            repository.saveAudioClip(
                samples = toSave,
                title = newTitle,
                presetName = presetLabel,
                isTunedCopy = true
            )
            _studioState.update {
                it.copy(statusMessage = "Đã lưu \"$newTitle\" vào Thư viện")
            }
        }
    }

    fun saveCustomPreset(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = repository.saveCustomPreset(clean, _studioState.value.params)
            _studioState.update {
                it.copy(
                    activePresetId = "custom_$id",
                    activePresetLabel = clean,
                    statusMessage = "Đã lưu preset \"$clean\""
                )
            }
        }
    }

    fun deleteCustomPreset(preset: CustomPresetEntity) {
        viewModelScope.launch {
            repository.deleteCustomPreset(preset.id)
            _studioState.update { it.copy(statusMessage = "Đã xóa preset \"${preset.name}\"") }
        }
    }

    fun renameRecording(recording: RecordingEntity, newTitle: String) {
        viewModelScope.launch {
            repository.renameRecording(recording.id, newTitle)
            if (_studioState.value.activeRecording?.id == recording.id) {
                _studioState.update {
                    it.copy(activeRecording = recording.copy(title = newTitle.trim()))
                }
            }
        }
    }

    fun deleteRecording(recording: RecordingEntity) {
        viewModelScope.launch {
            if (_studioState.value.libraryPlayingId == recording.id) {
                player.stop()
            }
            repository.deleteRecording(recording)
            if (_studioState.value.activeRecording?.id == recording.id) {
                player.stop()
                rawSamples = FloatArray(0)
                processedSamples = FloatArray(0)
                _studioState.update { StudioUiState() }
            }
            _studioState.update { it.copy(statusMessage = "Đã xóa bản thu") }
        }
    }

    fun exportStudioAudioToUri(uri: Uri) {
        val samples = if (playbackState.value.playingOriginal) rawSamples else processedSamples
        if (samples.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.exportSamplesToUri(uri, samples)
                _studioState.update { it.copy(statusMessage = "Xuất tệp WAV thành công") }
            } catch (e: Exception) {
                _studioState.update { it.copy(errorMessage = e.message ?: "Lỗi xuất tệp WAV") }
            }
        }
    }

    fun exportRecordingToUri(recording: RecordingEntity, uri: Uri) {
        viewModelScope.launch {
            try {
                val samples = repository.loadSamples(recording.filePath)
                if (samples.isEmpty()) throw IllegalStateException("Tệp trống")
                repository.exportSamplesToUri(uri, samples)
                _studioState.update { it.copy(statusMessage = "Đã xuất \"${recording.title}.wav\"") }
            } catch (e: Exception) {
                _studioState.update { it.copy(errorMessage = e.message ?: "Lỗi xuất tệp WAV") }
            }
        }
    }

    fun shareStudioAudio(onShareUriReady: (Uri, String) -> Unit) {
        val title = _studioState.value.activeRecording?.title ?: "VoxTune"
        val samples = if (playbackState.value.playingOriginal) rawSamples else processedSamples
        if (samples.isEmpty()) return
        viewModelScope.launch {
            try {
                val uri = repository.createShareUri(title, samples)
                onShareUriReady(uri, title)
            } catch (e: Exception) {
                _studioState.update { it.copy(errorMessage = "Không thể chia sẻ tệp âm thanh") }
            }
        }
    }

    fun shareRecording(recording: RecordingEntity, onShareUriReady: (Uri, String) -> Unit) {
        viewModelScope.launch {
            try {
                val samples = repository.loadSamples(recording.filePath)
                if (samples.isEmpty()) return@launch
                val uri = repository.createShareUri(recording.title, samples)
                onShareUriReady(uri, recording.title)
            } catch (_: Exception) {
                _studioState.update { it.copy(errorMessage = "Không thể chia sẻ tệp âm thanh") }
            }
        }
    }

    fun consumeMessages() {
        _studioState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            getApplication<Application>().contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
