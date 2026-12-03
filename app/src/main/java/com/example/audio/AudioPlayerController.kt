package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

data class PlaybackState(
    val isPlaying: Boolean = false,
    val isLooping: Boolean = false,
    val progress: Float = 0f,
    val currentMs: Long = 0L,
    val totalMs: Long = 0L,
    val playingOriginal: Boolean = false
)

class AudioPlayerController {
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    @Volatile
    private var originalSamples: FloatArray = FloatArray(0)

    @Volatile
    private var processedSamples: FloatArray = FloatArray(0)

    @Volatile
    private var playIndex: Int = 0

    @Volatile
    private var playOriginal: Boolean = false

    @Volatile
    private var looping: Boolean = false

    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun setAudioBuffers(original: FloatArray, processed: FloatArray, resetPosition: Boolean = false) {
        originalSamples = original
        processedSamples = processed
        val active = activeBuffer()
        if (resetPosition) {
            playIndex = 0
        } else if (playIndex >= active.size) {
            playIndex = 0
        }
        val totalMs = WavAudioIO.durationMs(active.size)
        val currentMs = WavAudioIO.durationMs(playIndex)
        val progress = if (active.isEmpty()) 0f else (playIndex.toFloat() / active.size).coerceIn(0f, 1f)
        _state.value = _state.value.copy(
            progress = progress,
            currentMs = currentMs,
            totalMs = totalMs
        )
    }

    fun setCompareOriginal(compareOriginal: Boolean) {
        val oldActive = activeBuffer()
        val frac = if (oldActive.isNotEmpty()) playIndex.toFloat() / oldActive.size else 0f
        playOriginal = compareOriginal
        val newActive = activeBuffer()
        playIndex = (frac * newActive.size).roundToInt().coerceIn(0, newActive.size)
        _state.value = _state.value.copy(
            playingOriginal = compareOriginal,
            totalMs = WavAudioIO.durationMs(newActive.size),
            currentMs = WavAudioIO.durationMs(playIndex),
            progress = if (newActive.isEmpty()) 0f else (playIndex.toFloat() / newActive.size).coerceIn(0f, 1f)
        )
    }

    fun toggleLoop() {
        looping = !looping
        _state.value = _state.value.copy(isLooping = looping)
    }

    fun seekTo(fraction: Float) {
        val active = activeBuffer()
        if (active.isEmpty()) return
        val clamped = fraction.coerceIn(0f, 1f)
        playIndex = (clamped * active.size).roundToInt().coerceIn(0, active.size)
        _state.value = _state.value.copy(
            progress = clamped,
            currentMs = WavAudioIO.durationMs(playIndex),
            totalMs = WavAudioIO.durationMs(active.size)
        )
    }

    fun togglePlayPause(scope: CoroutineScope) {
        if (_state.value.isPlaying) {
            pause()
        } else {
            play(scope)
        }
    }

    fun play(scope: CoroutineScope) {
        val active = activeBuffer()
        if (active.isEmpty()) return
        if (playIndex >= active.size - 128) {
            playIndex = 0
        }
        stopTrackOnly()
        playJob = scope.launch(Dispatchers.IO) {
            val minBuf = AudioTrack.getMinBufferSize(
                WavAudioIO.SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(WavAudioIO.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()
            _state.value = _state.value.copy(isPlaying = true)

            val chunkSize = 1024
            val pcmShorts = ShortArray(chunkSize)

            try {
                while (isActive && _state.value.isPlaying) {
                    val buf = activeBuffer()
                    if (buf.isEmpty()) break
                    if (playIndex >= buf.size) {
                        if (looping) {
                            playIndex = 0
                        } else {
                            playIndex = 0
                            _state.value = _state.value.copy(
                                isPlaying = false,
                                progress = 0f,
                                currentMs = 0L,
                                totalMs = WavAudioIO.durationMs(buf.size)
                            )
                            break
                        }
                    }

                    val count = min(chunkSize, buf.size - playIndex)
                    for (i in 0 until count) {
                        val s = buf[playIndex + i].coerceIn(-1f, 1f)
                        pcmShorts[i] = (s * 32767f).roundToInt().toShort()
                    }
                    val written = track.write(pcmShorts, 0, count)
                    if (written <= 0) break
                    playIndex += count

                    val prog = (playIndex.toFloat() / buf.size).coerceIn(0f, 1f)
                    _state.value = _state.value.copy(
                        progress = prog,
                        currentMs = WavAudioIO.durationMs(playIndex),
                        totalMs = WavAudioIO.durationMs(buf.size)
                    )
                }
            } finally {
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                try {
                    track.release()
                } catch (_: Exception) {
                }
                if (audioTrack === track) audioTrack = null
                if (_state.value.isPlaying) {
                    _state.value = _state.value.copy(isPlaying = false)
                }
            }
        }
    }

    fun pause() {
        _state.value = _state.value.copy(isPlaying = false)
        stopTrackOnly()
    }

    fun stop() {
        playIndex = 0
        _state.value = _state.value.copy(
            isPlaying = false,
            progress = 0f,
            currentMs = 0L
        )
        stopTrackOnly()
    }

    private fun stopTrackOnly() {
        playJob?.cancel()
        playJob = null
        audioTrack?.let { tr ->
            try {
                tr.pause()
                tr.flush()
                tr.stop()
            } catch (_: Exception) {
            }
            try {
                tr.release()
            } catch (_: Exception) {
            }
        }
        audioTrack = null
    }

    private fun activeBuffer(): FloatArray =
        if (playOriginal) originalSamples else processedSamples
}
