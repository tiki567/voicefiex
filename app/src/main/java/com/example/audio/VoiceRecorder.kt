package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

data class RecorderTelemetry(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMs: Long = 0L,
    val currentDb: Float = -60f,
    val levelNormalized: Float = 0f,
    val liveWaveform: List<Float> = emptyList()
)

class VoiceRecorder {
    private val _telemetry = MutableStateFlow(RecorderTelemetry())
    val telemetry: StateFlow<RecorderTelemetry> = _telemetry.asStateFlow()

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private val sampleLock = Any()
    private val capturedSamples = ArrayList<Float>(WavAudioIO.SAMPLE_RATE * 15)
    private val waveformBars = ArrayList<Float>(120)

    @Volatile
    private var paused = false

    @SuppressLint("MissingPermission")
    fun startRecording(scope: CoroutineScope): Result<Unit> {
        stopInternal(discard = true)
        val sampleRate = WavAudioIO.SAMPLE_RATE
        val minBufBytes = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBufBytes * 2
            )
        } catch (_: Exception) {
            null
        } ?: return Result.failure(IllegalStateException("Không thể khởi tạo micro thu âm"))

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return Result.failure(IllegalStateException("Micro không khả dụng trên thiết bị này"))
        }

        synchronized(sampleLock) {
            capturedSamples.clear()
            waveformBars.clear()
        }
        paused = false
        audioRecord = record
        record.startRecording()

        _telemetry.value = RecorderTelemetry(
            isRecording = true,
            isPaused = false,
            elapsedMs = 0L,
            currentDb = -60f,
            levelNormalized = 0f,
            liveWaveform = emptyList()
        )

        recordingJob = scope.launch(Dispatchers.IO) {
            val shortBuf = ShortArray(1024)
            var barAccumPeak = 0f
            var barSampleCounter = 0
            val samplesPerBar = sampleRate / 18 // ~18 bars/sec

            while (isActive && audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                val read = record.read(shortBuf, 0, shortBuf.size)
                if (read > 0) {
                    if (paused) {
                        _telemetry.value = _telemetry.value.copy(
                            isPaused = true,
                            levelNormalized = 0f,
                            currentDb = -60f
                        )
                        continue
                    }

                    var sumSq = 0.0
                    synchronized(sampleLock) {
                        for (i in 0 until read) {
                            val f = shortBuf[i] / 32768f
                            capturedSamples.add(f)
                            sumSq += f * f
                            val a = abs(f)
                            if (a > barAccumPeak) barAccumPeak = a
                            barSampleCounter++
                            if (barSampleCounter >= samplesPerBar) {
                                waveformBars.add(barAccumPeak.coerceIn(0.04f, 1f))
                                if (waveformBars.size > 90) {
                                    waveformBars.removeAt(0)
                                }
                                barAccumPeak = 0f
                                barSampleCounter = 0
                            }
                        }
                    }

                    val rms = sqrt(sumSq / read).toFloat().coerceAtLeast(1e-6f)
                    val db = (20f * log10(rms)).coerceIn(-60f, 0f)
                    val norm = ((db + 55f) / 50f).coerceIn(0f, 1f)
                    val totalCount = synchronized(sampleLock) { capturedSamples.size }
                    val elapsedMs = WavAudioIO.durationMs(totalCount)

                    _telemetry.value = RecorderTelemetry(
                        isRecording = true,
                        isPaused = false,
                        elapsedMs = elapsedMs,
                        currentDb = db,
                        levelNormalized = norm,
                        liveWaveform = synchronized(sampleLock) { waveformBars.toList() }
                    )
                }
            }
        }
        return Result.success(Unit)
    }

    fun togglePause() {
        paused = !paused
        _telemetry.value = _telemetry.value.copy(isPaused = paused)
    }

    fun finishRecording(): FloatArray {
        stopInternal(discard = false)
        return synchronized(sampleLock) {
            val out = capturedSamples.toFloatArray()
            capturedSamples.clear()
            waveformBars.clear()
            out
        }
    }

    fun cancelRecording() {
        stopInternal(discard = true)
    }

    private fun stopInternal(discard: Boolean) {
        recordingJob?.cancel()
        recordingJob = null
        audioRecord?.let { rec ->
            try {
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
            } catch (_: Exception) {
            }
            try {
                rec.release()
            } catch (_: Exception) {
            }
        }
        audioRecord = null
        paused = false
        if (discard) {
            synchronized(sampleLock) {
                capturedSamples.clear()
                waveformBars.clear()
            }
        }
        _telemetry.value = RecorderTelemetry()
    }
}
