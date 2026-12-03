package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.audio.AudioFileImporter
import com.example.audio.VoiceTuningParams
import com.example.audio.WavAudioIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StudioRepository(
    private val context: Context,
    private val dao: VoxTuneDao
) {
    private val recordingsDir: File
        get() = File(context.filesDir, "recordings").apply { mkdirs() }

    private val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { mkdirs() }

    val recordings: Flow<List<RecordingEntity>> = dao.observeRecordings()
    val customPresets: Flow<List<CustomPresetEntity>> = dao.observeCustomPresets()

    suspend fun saveAudioClip(
        samples: FloatArray,
        title: String? = null,
        presetName: String = "Bản gốc",
        isTunedCopy: Boolean = false
    ): RecordingEntity = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        val timeLabel = SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()).format(Date(timestamp))
        val finalTitle = title ?: if (isTunedCopy) {
            "Bản chỉnh ($presetName) $timeLabel"
        } else {
            "Bản thu $timeLabel"
        }
        val fileName = "vox_${timestamp}_${if (isTunedCopy) "tuned" else "raw"}.wav"
        val file = File(recordingsDir, fileName)
        WavAudioIO.writeWavMonoFloat(file, samples)

        val entity = RecordingEntity(
            title = finalTitle,
            filePath = file.absolutePath,
            durationMs = WavAudioIO.durationMs(samples.size),
            createdAt = timestamp,
            appliedPresetName = presetName,
            isTunedCopy = isTunedCopy
        )
        val newId = dao.insertRecording(entity)
        entity.copy(id = newId)
    }

    suspend fun importFromUri(uri: Uri, displayName: String?): Pair<RecordingEntity, FloatArray> =
        withContext(Dispatchers.IO) {
            val samples = AudioFileImporter.decodeUriToMonoFloat(context, uri)
            if (samples.isEmpty()) {
                throw IllegalStateException("Tệp âm thanh trống hoặc không giải mã được")
            }
            val cleanName = displayName
                ?.substringBeforeLast('.')
                ?.takeIf { it.isNotBlank() }
                ?: "Âm thanh nhập"
            val entity = saveAudioClip(
                samples = samples,
                title = cleanName,
                presetName = "Bản gốc",
                isTunedCopy = false
            )
            entity to samples
        }

    suspend fun loadSamples(filePath: String): FloatArray = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext FloatArray(0)
        WavAudioIO.readWavMonoFloat(file)
    }

    suspend fun renameRecording(id: Long, newTitle: String) = withContext(Dispatchers.IO) {
        if (newTitle.isNotBlank()) {
            dao.renameRecording(id, newTitle.trim())
        }
    }

    suspend fun deleteRecording(recording: RecordingEntity) = withContext(Dispatchers.IO) {
        dao.deleteRecording(recording.id)
        try {
            File(recording.filePath).delete()
        } catch (_: Exception) {
        }
    }

    suspend fun saveCustomPreset(name: String, params: VoiceTuningParams) = withContext(Dispatchers.IO) {
        dao.insertCustomPreset(CustomPresetEntity.fromParams(name.trim(), params))
    }

    suspend fun deleteCustomPreset(presetId: Long) = withContext(Dispatchers.IO) {
        dao.deleteCustomPreset(presetId)
    }

    suspend fun exportSamplesToUri(uri: Uri, samples: FloatArray) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            WavAudioIO.writeWavStream(out, samples)
        } ?: throw IllegalStateException("Không thể ghi tệp xuất")
    }

    suspend fun createShareUri(title: String, samples: FloatArray): Uri = withContext(Dispatchers.IO) {
        val safeName = title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "voxtune_audio" }
        val shareFile = File(exportsDir, "${safeName}.wav")
        WavAudioIO.writeWavMonoFloat(shareFile, samples)
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )
    }
}
