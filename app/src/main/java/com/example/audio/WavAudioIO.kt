package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object WavAudioIO {
    const val SAMPLE_RATE = 44100

    fun writeWavMonoFloat(file: File, samples: FloatArray, sampleRate: Int = SAMPLE_RATE) {
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { fos ->
            writeWavStream(fos, samples, sampleRate)
        }
    }

    fun writeWavStream(outputStream: OutputStream, samples: FloatArray, sampleRate: Int = SAMPLE_RATE) {
        val dataSize = samples.size * 2
        val totalSize = 36 + dataSize
        val bos = BufferedOutputStream(outputStream)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        bos.write(header.array())

        val chunkBuffer = ByteBuffer.allocate(8192).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in samples) {
            val clamped = sample.coerceIn(-1.0f, 1.0f)
            val pcm = (clamped * 32767f).roundToInt().toShort()
            chunkBuffer.putShort(pcm)
            if (!chunkBuffer.hasRemaining()) {
                bos.write(chunkBuffer.array(), 0, chunkBuffer.position())
                chunkBuffer.clear()
            }
        }
        if (chunkBuffer.position() > 0) {
            bos.write(chunkBuffer.array(), 0, chunkBuffer.position())
        }
        bos.flush()
    }

    fun readWavMonoFloat(file: File): FloatArray {
        FileInputStream(file).use { fis ->
            return readWavStream(fis)
        }
    }

    fun readWavStream(inputStream: InputStream): FloatArray {
        val dis = DataInputStream(BufferedInputStream(inputStream))
        val riffHeader = ByteArray(12)
        dis.readFully(riffHeader)
        val riffTag = String(riffHeader, 0, 4, Charsets.US_ASCII)
        val waveTag = String(riffHeader, 8, 4, Charsets.US_ASCII)
        if (riffTag != "RIFF" || waveTag != "WAVE") {
            throw IllegalArgumentException("Tệp WAV không hợp lệ")
        }

        var channels = 1
        var sampleRate = SAMPLE_RATE
        var bitsPerSample = 16
        var rawData: ByteArray? = null

        while (true) {
            val chunkHeader = ByteArray(8)
            val bytesRead = dis.read(chunkHeader)
            if (bytesRead < 8) break
            val chunkId = String(chunkHeader, 0, 4, Charsets.US_ASCII)
            val chunkSize = ByteBuffer.wrap(chunkHeader, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (chunkSize < 0) break

            when (chunkId) {
                "fmt " -> {
                    val fmtBytes = ByteArray(chunkSize)
                    dis.readFully(fmtBytes)
                    val bb = ByteBuffer.wrap(fmtBytes).order(ByteOrder.LITTLE_ENDIAN)
                    bb.short // audioFormat
                    channels = bb.short.toInt().coerceAtLeast(1)
                    sampleRate = bb.int
                    bb.int // byteRate
                    bb.short // blockAlign
                    bitsPerSample = bb.short.toInt()
                }
                "data" -> {
                    rawData = ByteArray(chunkSize)
                    dis.readFully(rawData)
                    break
                }
                else -> {
                    var toSkip = chunkSize.toLong()
                    while (toSkip > 0) {
                        val skipped = dis.skip(toSkip)
                        if (skipped <= 0) break
                        toSkip -= skipped
                    }
                }
            }
            if (chunkSize % 2 != 0 && chunkId != "data") {
                dis.read()
            }
        }

        val data = rawData ?: return FloatArray(0)
        val mono = decodePcmToMonoFloat(data, channels, bitsPerSample)
        return if (sampleRate != SAMPLE_RATE && mono.isNotEmpty()) {
            resampleLinear(mono, sampleRate, SAMPLE_RATE)
        } else {
            mono
        }
    }

    private fun decodePcmToMonoFloat(data: ByteArray, channels: Int, bitsPerSample: Int): FloatArray {
        val bytesPerSample = (bitsPerSample / 8).coerceAtLeast(1)
        val frameSize = bytesPerSample * channels
        val frameCount = data.size / frameSize
        val out = FloatArray(frameCount)
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)

        for (i in 0 until frameCount) {
            var sum = 0f
            for (ch in 0 until channels) {
                val sample = when (bitsPerSample) {
                    8 -> ((bb.get().toInt() and 0xFF) - 128) / 128f
                    16 -> bb.short / 32768f
                    else -> {
                        val b0 = bb.get().toInt() and 0xFF
                        val b1 = bb.get().toInt() and 0xFF
                        val b2 = bb.get().toInt()
                        val v = (b0 or (b1 shl 8) or (b2 shl 16))
                        v / 8388608f
                    }
                }
                sum += sample
            }
            out[i] = sum / channels
        }
        return out
    }

    fun resampleLinear(input: FloatArray, fromRate: Int, toRate: Int): FloatArray {
        if (fromRate == toRate || input.isEmpty()) return input
        val ratio = fromRate.toDouble() / toRate.toDouble()
        val outLen = max(1, (input.size / ratio).roundToInt())
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx = pos.toInt()
            val frac = (pos - idx).toFloat()
            val s0 = input[min(idx, input.lastIndex)]
            val s1 = input[min(idx + 1, input.lastIndex)]
            out[i] = s0 + (s1 - s0) * frac
        }
        return out
    }

    fun extractWaveformPeaks(samples: FloatArray, bins: Int = 96): List<Float> {
        if (samples.isEmpty()) return List(bins) { 0.05f }
        val step = max(1, samples.size / bins)
        val peaks = ArrayList<Float>(bins)
        var maxPeak = 0.01f
        for (b in 0 until bins) {
            val start = b * step
            if (start >= samples.size) {
                peaks.add(0f)
                continue
            }
            val end = min(samples.size, start + step)
            var peak = 0f
            var i = start
            val stride = max(1, (end - start) / 64)
            while (i < end) {
                val v = abs(samples[i])
                if (v > peak) peak = v
                i += stride
            }
            if (peak > maxPeak) maxPeak = peak
            peaks.add(peak)
        }
        val norm = if (maxPeak > 0.05f) maxPeak else 1f
        return peaks.map { (it / norm).coerceIn(0.04f, 1f) }
    }

    fun durationMs(sampleCount: Int, sampleRate: Int = SAMPLE_RATE): Long {
        if (sampleCount <= 0 || sampleRate <= 0) return 0L
        return (sampleCount * 1000L) / sampleRate
    }
}

object AudioFileImporter {
    fun decodeUriToMonoFloat(context: Context, uri: Uri): FloatArray {
        // First try fast WAV reader if it's a RIFF/WAVE stream
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val header = ByteArray(12)
            val read = stream.read(header)
            if (read == 12 &&
                String(header, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(header, 8, 4, Charsets.US_ASCII) == "WAVE"
            ) {
                context.contentResolver.openInputStream(uri)?.use { fullStream ->
                    return WavAudioIO.readWavStream(fullStream)
                }
            }
        }

        // Fallback to MediaExtractor + MediaCodec for MP3 / M4A / AAC / OGG / FLAC
        val extractor = MediaExtractor()
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("Không thể mở tệp âm thanh")
        pfd.use {
            extractor.setDataSource(it.fileDescriptor)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (trackIndex < 0 || format == null) {
                throw IllegalArgumentException("Tệp không chứa luồng âm thanh")
            }

            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else WavAudioIO.SAMPLE_RATE
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 1

            val codec = MediaCodec.createDecoderByType(mime)
            val decodedSamples = ArrayList<Float>(sampleRate * 10)
            try {
                codec.configure(format, null, null, 0)
                codec.start()

                val bufferInfo = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false
                val maxSamples = WavAudioIO.SAMPLE_RATE * 180 // cap 3 minutes for responsive memory

                while (!outputDone && decodedSamples.size < maxSamples) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)!!
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFmt = codec.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                val shorts = ShortArray(shortBuf.remaining())
                                shortBuf.get(shorts)
                                val ch = channelCount.coerceAtLeast(1)
                                var idx = 0
                                while (idx + ch - 1 < shorts.size) {
                                    var sum = 0f
                                    for (c in 0 until ch) {
                                        sum += shorts[idx + c] / 32768f
                                    }
                                    decodedSamples.add(sum / ch)
                                    idx += ch
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                        }
                    }
                }
            } finally {
                codec.stop()
                codec.release()
                extractor.release()
            }

            val mono = decodedSamples.toFloatArray()
            return if (sampleRate != WavAudioIO.SAMPLE_RATE && mono.isNotEmpty()) {
                WavAudioIO.resampleLinear(mono, sampleRate, WavAudioIO.SAMPLE_RATE)
            } else {
                mono
            }
        }
    }
}
