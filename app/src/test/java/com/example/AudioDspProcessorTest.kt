package com.example

import com.example.audio.AudioDspProcessor
import com.example.audio.BuiltInPresets
import com.example.audio.VoiceTuningParams
import com.example.audio.WavAudioIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class AudioDspProcessorTest {

    private fun generateTestVoiceSignal(durationSec: Float = 0.6f, freqHz: Float = 140f): FloatArray {
        val sr = WavAudioIO.SAMPLE_RATE
        val n = (sr * durationSec).toInt()
        return FloatArray(n) { i ->
            val t = i.toDouble() / sr
            val fundamental = 0.5 * sin(2.0 * PI * freqHz * t)
            val harmonic2 = 0.25 * sin(2.0 * PI * freqHz * 2.0 * t)
            val harmonic3 = 0.12 * sin(2.0 * PI * freqHz * 3.0 * t)
            (fundamental + harmonic2 + harmonic3).toFloat()
        }
    }

    @Test
    fun `girl voice preset produces finite bounded samples and preserves approximate duration`() {
        val input = generateTestVoiceSignal(durationSec = 0.5f)
        val girlPreset = BuiltInPresets.all.first { it.id == "girl_soft" }
        val output = AudioDspProcessor.process(input, girlPreset.params)

        assertTrue("Output should not be empty", output.isNotEmpty())
        // girl_soft has speed 1.0 + light reverb tail (~0.9s)
        assertTrue("Output length should be >= input length", output.size >= input.size)
        for (sample in output) {
            assertFalse("Sample must not be NaN", sample.isNaN())
            assertFalse("Sample must not be Infinite", sample.isInfinite())
            assertTrue("Sample must be bounded within [-1, 1]", abs(sample) <= 1.0f)
        }
    }

    @Test
    fun `independent pitch shift preserves duration without speed change`() {
        val input = generateTestVoiceSignal(durationSec = 0.8f)
        val params = VoiceTuningParams(
            pitchSemitones = 6.0f,
            formantSemitones = 0f,
            speedMultiplier = 1.0f,
            highPassEnabled = false,
            normalizeEnabled = false
        )
        val output = AudioDspProcessor.process(input, params)
        val ratio = output.size.toFloat() / input.size.toFloat()
        assertEquals("Duration ratio should remain ~1.0 when only pitch changes", 1.0f, ratio, 0.08f)
    }

    @Test
    fun `speed multiplier scales duration accurately`() {
        val input = generateTestVoiceSignal(durationSec = 0.8f)
        val params = VoiceTuningParams(
            pitchSemitones = 0f,
            formantSemitones = 0f,
            speedMultiplier = 1.5f,
            highPassEnabled = false,
            normalizeEnabled = false
        )
        val output = AudioDspProcessor.process(input, params)
        val expectedRatio = 1.0f / 1.5f
        val actualRatio = output.size.toFloat() / input.size.toFloat()
        assertEquals("Speed 1.5x should shorten duration to ~0.67x", expectedRatio, actualRatio, 0.08f)
    }

    @Test
    fun `full enhancement and fx chain produces clean non-clipped audio`() {
        val input = generateTestVoiceSignal(durationSec = 0.5f)
        val params = VoiceTuningParams(
            pitchSemitones = -4.0f,
            formantSemitones = -2.5f,
            speedMultiplier = 0.9f,
            vibratoIntensity = 0.3f,
            noiseGateStrength = 0.4f,
            compressorAmount = 0.6f,
            highPassEnabled = true,
            normalizeEnabled = true,
            bassGainDb = 4.0f,
            midGainDb = -2.0f,
            trebleGainDb = 3.0f,
            reverbMix = 0.3f,
            echoMix = 0.25f,
            echoDelayMs = 200f,
            robotIntensity = 0.4f
        )
        val output = AudioDspProcessor.process(input, params)
        assertTrue(output.isNotEmpty())
        assertTrue(output.all { !it.isNaN() && !it.isInfinite() && abs(it) <= 1.0f })
    }

    @Test
    fun `wav stream round trip preserves samples`() {
        val input = generateTestVoiceSignal(durationSec = 0.2f)
        val outStream = ByteArrayOutputStream()
        WavAudioIO.writeWavStream(outStream, input)
        val wavBytes = outStream.toByteArray()

        val decoded = WavAudioIO.readWavStream(ByteArrayInputStream(wavBytes))
        assertEquals(input.size, decoded.size)
        var maxErr = 0f
        for (i in input.indices) {
            val err = abs(input[i] - decoded[i])
            if (err > maxErr) maxErr = err
        }
        assertTrue("16-bit PCM quantization error should be tiny", maxErr < 0.001f)
    }
}
