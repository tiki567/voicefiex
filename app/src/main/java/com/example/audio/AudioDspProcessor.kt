package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Pure Kotlin studio audio DSP pipeline operating on 44.1 kHz mono float PCM (-1..1).
 * Designed without artificial parameter caps so users can push effects freely.
 */
object AudioDspProcessor {

    private const val SR = WavAudioIO.SAMPLE_RATE.toFloat()
    private const val MAX_OUTPUT_SAMPLES = WavAudioIO.SAMPLE_RATE * 600 // 10 min memory safety cap

    fun process(input: FloatArray, params: VoiceTuningParams): FloatArray {
        if (input.isEmpty()) return FloatArray(0)
        if (params.isNeutral) return input.copyOf()

        var signal = if (params.autoTrimSilence) {
            trimSilence(input)
        } else {
            input.copyOf()
        }
        if (signal.isEmpty()) return input.copyOf()

        // 1. Pre-cleaning: Variable High-Pass de-rumble & Low-Pass filter
        if (params.highPassEnabled && params.highPassHz > 15f) {
            val hp = params.highPassHz.coerceIn(15f, 18000f)
            signal = applyBiquad(signal, BiquadCoeffs.highPass(SR, hp, 0.707f))
        }
        if (params.lowPassHz < 19500f) {
            val lp = params.lowPassHz.coerceIn(250f, 19500f)
            signal = applyBiquad(signal, BiquadCoeffs.lowPass(SR, lp, 0.707f))
        }

        // 2. Noise gate (background hiss reduction)
        if (params.noiseGateStrength > 0.01f) {
            signal = applyNoiseGate(signal, params.noiseGateStrength)
        }

        // 3. De-Esser (tames harsh S/Sh sibilance)
        if (params.deEsserStrength > 0.01f) {
            signal = applyDeEsser(signal, params.deEsserStrength)
        }

        // 4. Vocal compressor
        if (params.compressorAmount > 0.01f) {
            signal = applyCompressor(signal, params.compressorAmount)
        }

        // 5. Independent Pitch & Speed via WSOLA + Cubic Resampling (unconstrained pitch/speed)
        val pitchRatio = 2.0.pow(params.pitchSemitones / 12.0).toFloat().coerceAtLeast(0.05f)
        val speedRatio = params.speedMultiplier.coerceAtLeast(0.05f)

        if (abs(pitchRatio - 1.0f) > 0.004f || abs(speedRatio - 1.0f) > 0.004f) {
            val stretchFactor = (pitchRatio / speedRatio).coerceIn(0.08f, 12.0f)
            if (abs(stretchFactor - 1.0f) > 0.005f) {
                signal = wsolaTimeStretch(signal, stretchFactor)
            }
            if (abs(pitchRatio - 1.0f) > 0.004f) {
                if (pitchRatio > 1.05f) {
                    val cutoff = (SR * 0.45f / pitchRatio).coerceIn(1200f, 19500f)
                    signal = applyBiquad(signal, BiquadCoeffs.lowPass(SR, cutoff, 0.707f))
                }
                signal = resampleCubic(signal, pitchRatio)
            }
        }

        // 6. Independent Formant Shifting via Cepstral Spectral-Envelope Warping
        val targetFormantRatio = 2.0.pow(params.formantSemitones / 12.0).toFloat().coerceAtLeast(0.10f)
        val relativeWarp = (targetFormantRatio / pitchRatio).coerceIn(0.15f, 6.0f)
        if (abs(relativeWarp - 1.0f) > 0.02f) {
            signal = applyCepstralFormantWarp(signal, relativeWarp)
        }

        // 7. 3-Band Parametric Studio EQ
        if (abs(params.bassGainDb) > 0.05f) {
            signal = applyBiquad(signal, BiquadCoeffs.lowShelf(SR, 125f, params.bassGainDb))
        }
        if (abs(params.midGainDb) > 0.05f) {
            signal = applyBiquad(signal, BiquadCoeffs.peaking(SR, 1400f, 1.1f, params.midGainDb))
        }
        if (abs(params.trebleGainDb) > 0.05f) {
            signal = applyBiquad(signal, BiquadCoeffs.highShelf(SR, 5800f, params.trebleGainDb))
        }

        // 8. Analog Warmth / Tape Saturation
        if (params.warmthDrive > 0.01f) {
            signal = applyWarmthSaturation(signal, params.warmthDrive)
        }

        // 9. Vibrato modulation (custom rate & depth)
        if (params.vibratoIntensity > 0.01f) {
            signal = applyVibrato(signal, params.vibratoIntensity, params.vibratoRateHz)
        }

        // 10. Chorus / Vocal Doubler
        if (params.chorusMix > 0.01f) {
            signal = applyChorus(signal, params.chorusMix)
        }

        // 11. Robot Ring-Mod + Metallic Comb
        if (params.robotIntensity > 0.01f) {
            signal = applyRobotEffect(signal, params.robotIntensity)
        }

        // 12. Bitcrush / Retro Lo-Fi
        if (params.bitcrushAmount > 0.01f) {
            signal = applyBitcrush(signal, params.bitcrushAmount)
        }

        // 13. Warm Damped Echo (configurable delay & feedback)
        if (params.echoMix > 0.01f && params.echoDelayMs > 5f) {
            signal = applyEcho(signal, params.echoMix, params.echoDelayMs, params.echoFeedback)
        }

        // 14. Schroeder Room/Hall Reverb (configurable mix & room size)
        if (params.reverbMix > 0.01f) {
            signal = applySchroederReverb(signal, params.reverbMix, params.reverbRoomSize)
        }

        // 15. Output Stage: Gain Boost, Normalization & Soft Brickwall Limiter
        applyOutputStage(signal, params.normalizeEnabled, params.outputGainDb)
        return signal
    }

    private fun trimSilence(input: FloatArray): FloatArray {
        val threshold = 0.012f
        val padSamples = (SR * 0.08f).toInt()
        var start = 0
        while (start < input.size && abs(input[start]) < threshold) {
            start++
        }
        if (start >= input.size) return input.copyOf()
        var end = input.lastIndex
        while (end > start && abs(input[end]) < threshold) {
            end--
        }
        val safeStart = max(0, start - padSamples)
        val safeEnd = min(input.lastIndex, end + padSamples)
        return input.copyOfRange(safeStart, safeEnd + 1)
    }

    private fun applyNoiseGate(input: FloatArray, strength: Float): FloatArray {
        val out = FloatArray(input.size)
        val thresholdDb = -56f + strength * 32f
        val thresholdLin = 10.0.pow(thresholdDb / 20.0).toFloat()
        val floorGain = (1f - strength * 0.88f).coerceIn(0.02f, 1f)

        val attackCoeff = exp(-1.0 / (0.004 * SR)).toFloat()
        val releaseCoeff = exp(-1.0 / (0.085 * SR)).toFloat()
        val gateAttack = exp(-1.0 / (0.006 * SR)).toFloat()
        val gateRelease = exp(-1.0 / (0.110 * SR)).toFloat()

        var env = 0f
        var gain = 1f
        for (i in input.indices) {
            val absX = abs(input[i])
            env = if (absX > env) {
                attackCoeff * env + (1f - attackCoeff) * absX
            } else {
                releaseCoeff * env + (1f - releaseCoeff) * absX
            }
            val targetGain = when {
                env >= thresholdLin -> 1f
                env <= thresholdLin * 0.35f -> floorGain
                else -> {
                    val t = (env - thresholdLin * 0.35f) / (thresholdLin * 0.65f)
                    floorGain + t * (1f - floorGain)
                }
            }
            gain = if (targetGain > gain) {
                gateAttack * gain + (1f - gateAttack) * targetGain
            } else {
                gateRelease * gain + (1f - gateRelease) * targetGain
            }
            out[i] = input[i] * gain
        }
        return out
    }

    private fun applyDeEsser(input: FloatArray, strength: Float): FloatArray {
        // Sidechain bandpass detects sibilance around 6.5 kHz and dynamically ducks sharp highs
        val sibilanceBand = applyBiquad(input, BiquadCoeffs.peaking(SR, 6500f, 1.8f, 12f))
        val highShelfDetector = applyBiquad(sibilanceBand, BiquadCoeffs.highPass(SR, 4200f, 0.707f))
        val out = FloatArray(input.size)
        val threshold = (0.18f - strength * 0.13f).coerceAtLeast(0.02f)
        val attack = exp(-1.0 / (0.002 * SR)).toFloat()
        val release = exp(-1.0 / (0.045 * SR)).toFloat()
        var env = 0f

        for (i in input.indices) {
            val s = abs(highShelfDetector[i])
            env = if (s > env) attack * env + (1f - attack) * s else release * env + (1f - release) * s
            val excess = (env - threshold).coerceAtLeast(0f)
            val reduction = (1f - excess * (1.8f + strength * 3.5f)).coerceIn(0.20f, 1f)
            // Blend between full signal and attenuated sibilance
            val dryLow = input[i] - highShelfDetector[i] * 0.55f
            out[i] = dryLow + (highShelfDetector[i] * 0.55f) * reduction
        }
        return out
    }

    private fun applyCompressor(input: FloatArray, amount: Float): FloatArray {
        val out = FloatArray(input.size)
        val thresholdDb = -14f - amount * 14f
        val ratio = 1f + amount * 4.5f
        val makeupDb = (amount * 5.0f).coerceAtMost(14f)
        val makeupLin = 10.0.pow(makeupDb / 20.0).toFloat()

        val attackCoeff = exp(-1.0 / (0.005 * SR)).toFloat()
        val releaseCoeff = exp(-1.0 / (0.080 * SR)).toFloat()

        var env = 0f
        for (i in input.indices) {
            val absX = abs(input[i]).coerceAtLeast(1e-6f)
            env = if (absX > env) {
                attackCoeff * env + (1f - attackCoeff) * absX
            } else {
                releaseCoeff * env + (1f - releaseCoeff) * absX
            }
            val envDb = 20f * ln(env) / ln(10f)
            val gainDb = if (envDb > thresholdDb) {
                val over = envDb - thresholdDb
                (over / ratio) - over
            } else 0f
            val gainLin = 10.0.pow(gainDb / 20.0).toFloat() * makeupLin
            out[i] = input[i] * gainLin
        }
        return out
    }

    private fun applyWarmthSaturation(input: FloatArray, drive: Float): FloatArray {
        val out = FloatArray(input.size)
        val driveGain = 1f + drive * 3.5f
        val mix = drive.coerceIn(0f, 1f)
        val norm = tanh(driveGain.toDouble()).toFloat().coerceAtLeast(0.1f)
        for (i in input.indices) {
            val x = input[i]
            val sat = tanh((x * driveGain).toDouble()).toFloat() / norm
            out[i] = x * (1f - mix * 0.85f) + sat * (mix * 0.85f)
        }
        return out
    }

    private fun wsolaTimeStretch(input: FloatArray, stretchFactor: Float): FloatArray {
        val winSize = 1408
        val halfWin = winSize / 2
        val hs = 352
        val ha = max(1f, hs / stretchFactor)
        val searchDelta = 220

        if (input.size <= winSize) return input.copyOf()

        val hann = FloatArray(winSize) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / winSize))).toFloat()
        }

        val targetSamples = (input.size * stretchFactor).roundToInt().coerceIn(winSize, MAX_OUTPUT_SAMPLES)
        val outLen = min(MAX_OUTPUT_SAMPLES, targetSamples + winSize)
        val out = FloatArray(outLen)
        val norm = FloatArray(outLen)

        var outPos = 0
        var inPosIdeal = 0f
        var prevInPos = 0

        while (outPos + winSize < outLen && inPosIdeal.toInt() + winSize < input.size) {
            val nominalIn = inPosIdeal.roundToInt().coerceIn(0, input.size - winSize)
            var bestOffset = nominalIn

            if (outPos > 0) {
                val refStart = (prevInPos + hs).coerceIn(0, input.size - halfWin)
                val minCand = max(0, nominalIn - searchDelta)
                val maxCand = min(input.size - winSize, nominalIn + searchDelta)

                var bestScore = Float.NEGATIVE_INFINITY
                var cand = minCand
                while (cand <= maxCand) {
                    var dot = 0f
                    var energy = 1e-6f
                    var j = 0
                    while (j < halfWin) {
                        val a = input[refStart + j]
                        val b = input[cand + j]
                        dot += a * b
                        energy += b * b
                        j += 2
                    }
                    val score = dot / sqrt(energy)
                    if (score > bestScore) {
                        bestScore = score
                        bestOffset = cand
                    }
                    cand += 4
                }

                val fineStart = max(minCand, bestOffset - 3)
                val fineEnd = min(maxCand, bestOffset + 3)
                for (fCand in fineStart..fineEnd) {
                    var dot = 0f
                    var energy = 1e-6f
                    var j = 0
                    while (j < halfWin) {
                        val a = input[refStart + j]
                        val b = input[fCand + j]
                        dot += a * b
                        energy += b * b
                        j += 2
                    }
                    val score = dot / sqrt(energy)
                    if (score > bestScore) {
                        bestScore = score
                        bestOffset = fCand
                    }
                }
            }

            for (i in 0 until winSize) {
                val w = hann[i]
                out[outPos + i] += input[bestOffset + i] * w
                norm[outPos + i] += w
            }

            prevInPos = bestOffset
            outPos += hs
            inPosIdeal += ha
        }

        val actualLen = min(outLen, targetSamples)
        val trimmed = FloatArray(actualLen)
        for (i in 0 until actualLen) {
            val n = norm[i]
            trimmed[i] = if (n > 1e-4f) out[i] / n else out[i]
        }
        return trimmed
    }

    private fun resampleCubic(input: FloatArray, ratio: Float): FloatArray {
        if (input.size < 4) return input.copyOf()
        val outLen = (input.size / ratio).roundToInt().coerceIn(1, MAX_OUTPUT_SAMPLES)
        val out = FloatArray(outLen)
        val last = input.lastIndex

        for (i in 0 until outLen) {
            val pos = i * ratio.toDouble()
            val idx = pos.toInt()
            val t = (pos - idx).toFloat()

            val xm1 = input[(idx - 1).coerceIn(0, last)]
            val x0 = input[idx.coerceIn(0, last)]
            val x1 = input[(idx + 1).coerceIn(0, last)]
            val x2 = input[(idx + 2).coerceIn(0, last)]

            val a = -0.5f * xm1 + 1.5f * x0 - 1.5f * x1 + 0.5f * x2
            val b = xm1 - 2.5f * x0 + 2.0f * x1 - 0.5f * x2
            val c = -0.5f * xm1 + 0.5f * x1
            val d = x0
            out[i] = ((a * t + b) * t + c) * t + d
        }
        return out
    }

    private fun applyCepstralFormantWarp(input: FloatArray, warpRatio: Float): FloatArray {
        val n = 1024
        val hop = 256
        val half = n / 2
        if (input.size < n) return input.copyOf()

        val hann = FloatArray(n) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / n))).toFloat()
        }

        val paddedLen = input.size + n
        val out = FloatArray(paddedLen)
        val norm = FloatArray(paddedLen)

        val re = FloatArray(n)
        val im = FloatArray(n)
        val logMag = FloatArray(n)
        val cepIm = FloatArray(n)
        val env = FloatArray(half + 1)

        val lifteringCutoff = 22

        var pos = 0
        while (pos < input.size) {
            for (i in 0 until n) {
                val srcIdx = pos + i
                re[i] = if (srcIdx < input.size) input[srcIdx] * hann[i] else 0f
                im[i] = 0f
            }

            fft(re, im, invert = false)

            for (k in 0..half) {
                val mag = sqrt(re[k] * re[k] + im[k] * im[k]).coerceAtLeast(1e-5f)
                val lm = ln(mag)
                logMag[k] = lm
                if (k in 1 until half) {
                    logMag[n - k] = lm
                }
                cepIm[k] = 0f
                if (k in 1 until half) {
                    cepIm[n - k] = 0f
                }
            }

            fft(logMag, cepIm, invert = true)

            for (q in 0 until n) {
                val dist = min(q, n - q)
                val weight = when {
                    dist <= lifteringCutoff - 4 -> 1f
                    dist <= lifteringCutoff -> {
                        val t = (dist - (lifteringCutoff - 4)) / 4f
                        0.5f * (1f + cos(PI.toFloat() * t))
                    }
                    else -> 0f
                }
                logMag[q] *= weight
                cepIm[q] = 0f
            }

            fft(logMag, cepIm, invert = false)
            for (k in 0..half) {
                env[k] = logMag[k]
            }

            for (k in 1 until half) {
                val srcPos = k / warpRatio
                val sIdx = srcPos.toInt().coerceIn(0, half - 1)
                val sFrac = (srcPos - sIdx).coerceIn(0f, 1f)
                val warpedLogEnv = if (srcPos >= half) {
                    env[half] - 0.6f * ((srcPos - half) / half)
                } else {
                    env[sIdx] + (env[sIdx + 1] - env[sIdx]) * sFrac
                }
                val gain = exp((warpedLogEnv - env[k]).coerceIn(-1.8f, 1.8f))
                re[k] *= gain
                im[k] *= gain
                re[n - k] *= gain
                im[n - k] *= gain
            }

            fft(re, im, invert = true)

            for (i in 0 until n) {
                val outIdx = pos + i
                if (outIdx < paddedLen) {
                    val w = hann[i]
                    out[outIdx] += re[i] * w
                    norm[outIdx] += w * w
                }
            }
            pos += hop
        }

        val result = FloatArray(input.size)
        for (i in result.indices) {
            val d = norm[i]
            result[i] = if (d > 1e-4f) out[i] / d else out[i]
        }
        return result
    }

    private fun fft(re: FloatArray, im: FloatArray, invert: Boolean) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }

        var len = 2
        val sign = if (invert) 1.0 else -1.0
        while (len <= n) {
            val ang = sign * 2.0 * PI / len
            val wLenRe = cos(ang).toFloat()
            val wLenIm = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                val half = len / 2
                for (k in 0 until half) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + half] * wRe - im[i + k + half] * wIm
                    val vIm = re[i + k + half] * wIm + im[i + k + half] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + half] = uRe - vRe
                    im[i + k + half] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }

        if (invert) {
            val invN = 1f / n
            for (i in 0 until n) {
                re[i] *= invN
                im[i] *= invN
            }
        }
    }

    private fun applyVibrato(input: FloatArray, intensity: Float, rateHz: Float): FloatArray {
        val out = FloatArray(input.size)
        val bufSize = 4096
        val delayBuf = FloatArray(bufSize)
        var writeIdx = 0
        val lfoFreq = rateHz.coerceAtLeast(0.2f)
        val maxDelaySamples = (40f + intensity * 160f).coerceAtMost(bufSize - 64f)
        val blend = (intensity * 0.7f).coerceIn(0f, 1f)

        for (i in input.indices) {
            delayBuf[writeIdx] = input[i]
            val lfo = 0.5f * (1f + sin(2.0 * PI * lfoFreq * i / SR).toFloat())
            val delay = 20f + lfo * maxDelaySamples
            var readPos = writeIdx - delay
            if (readPos < 0) readPos += bufSize
            val r0 = readPos.toInt() % bufSize
            val r1 = (r0 + 1) % bufSize
            val frac = readPos - readPos.toInt()
            val delayed = delayBuf[r0] + (delayBuf[r1] - delayBuf[r0]) * frac
            out[i] = input[i] * (1f - blend) + delayed * blend
            writeIdx = (writeIdx + 1) % bufSize
        }
        return out
    }

    private fun applyChorus(input: FloatArray, mix: Float): FloatArray {
        val out = FloatArray(input.size)
        val bufSize = 4096
        val delayBuf = FloatArray(bufSize)
        var writeIdx = 0
        val wetMix = mix.coerceIn(0f, 1.5f) * 0.55f

        for (i in input.indices) {
            val x = input[i]
            delayBuf[writeIdx] = x

            // Two detuned LFO voices (14ms & 21ms center delays)
            val lfo1 = 0.5f * (1f + sin(2.0 * PI * 1.15 * i / SR).toFloat())
            val lfo2 = 0.5f * (1f + sin(2.0 * PI * 1.75 * i / SR + 1.8).toFloat())
            val d1 = 440f + lfo1 * 240f
            val d2 = 720f + lfo2 * 280f

            val v1 = readFractional(delayBuf, writeIdx, d1, bufSize)
            val v2 = readFractional(delayBuf, writeIdx, d2, bufSize)
            out[i] = x + (v1 + v2) * 0.5f * wetMix
            writeIdx = (writeIdx + 1) % bufSize
        }
        return out
    }

    private fun readFractional(buf: FloatArray, writeIdx: Int, delay: Float, size: Int): Float {
        var rp = writeIdx - delay
        if (rp < 0) rp += size
        val r0 = rp.toInt() % size
        val r1 = (r0 + 1) % size
        val frac = rp - rp.toInt()
        return buf[r0] + (buf[r1] - buf[r0]) * frac
    }

    private fun applyRobotEffect(input: FloatArray, intensity: Float): FloatArray {
        val out = FloatArray(input.size)
        val combDelay = 340
        val combBuf = FloatArray(combDelay)
        var combIdx = 0
        val carrierHz = 95f
        val blend = intensity.coerceIn(0f, 1f)

        for (i in input.indices) {
            val x = input[i]
            val mod = sin(2.0 * PI * carrierHz * i / SR).toFloat()
            val ring = x * mod
            val combOut = combBuf[combIdx]
            combBuf[combIdx] = ring * 0.65f + combOut * 0.45f
            combIdx = (combIdx + 1) % combDelay
            val wet = ring * 0.55f + combOut * 0.55f
            out[i] = x * (1f - blend) + wet * blend
        }
        return out
    }

    private fun applyBitcrush(input: FloatArray, amount: Float): FloatArray {
        val out = FloatArray(input.size)
        val holdCount = (1 + (amount * 14f).roundToInt()).coerceAtLeast(1)
        val levels = (32f - amount * 26f).coerceAtLeast(3f)
        var held = 0f
        for (i in input.indices) {
            if (i % holdCount == 0) {
                held = (input[i] * levels).roundToInt() / levels
            }
            out[i] = input[i] * (1f - amount.coerceIn(0f, 1f) * 0.85f) +
                held * (amount.coerceIn(0f, 1f) * 0.85f)
        }
        return out
    }

    private fun applyEcho(input: FloatArray, mix: Float, delayMs: Float, feedback: Float): FloatArray {
        val delaySamples = ((delayMs / 1000f) * SR).roundToInt().coerceIn(220, SR.toInt() * 10)
        val safeFeedback = feedback.coerceIn(0f, 0.94f)
        val tailSamples = (delaySamples * (1.5f + safeFeedback * 3f)).roundToInt()
            .coerceAtMost(WavAudioIO.SAMPLE_RATE * 6)
        val outLen = min(MAX_OUTPUT_SAMPLES, input.size + tailSamples)
        val out = FloatArray(outLen)
        val delayBuf = FloatArray(delaySamples)
        var idx = 0
        var lpState = 0f

        for (i in out.indices) {
            val dry = if (i < input.size) input[i] else 0f
            val delayed = delayBuf[idx]
            lpState = lpState * 0.45f + delayed * 0.55f
            delayBuf[idx] = dry + lpState * safeFeedback
            idx = (idx + 1) % delaySamples
            out[i] = dry + delayed * (mix * 0.70f)
        }
        return out
    }

    private fun applySchroederReverb(input: FloatArray, mix: Float, roomSize: Float): FloatArray {
        val roomScale = roomSize.coerceIn(0.1f, 2.5f)
        val tailLen = (WavAudioIO.SAMPLE_RATE * (0.4f + roomScale * 0.9f))
            .roundToInt()
            .coerceAtMost(WavAudioIO.SAMPLE_RATE * 4)
        val outLen = min(MAX_OUTPUT_SAMPLES, input.size + tailLen)
        val out = FloatArray(outLen)

        val baseDelays = intArrayOf(1557, 1617, 1491, 1422)
        val combDelays = IntArray(baseDelays.size) { i ->
            (baseDelays[i] * (0.5f + roomScale * 0.7f)).roundToInt().coerceAtLeast(200)
        }
        val combBuffers = Array(combDelays.size) { FloatArray(combDelays[it]) }
        val combIndices = IntArray(combDelays.size)
        val combFilterStates = FloatArray(combDelays.size)
        val combFeedback = (0.62f + roomScale * 0.24f).coerceIn(0.4f, 0.92f)
        val damp = 0.28f

        val allpassDelays = intArrayOf(225, 556)
        val allpassBuffers = Array(allpassDelays.size) { FloatArray(allpassDelays[it]) }
        val allpassIndices = IntArray(allpassDelays.size)

        val wetGain = mix * 0.55f
        val dryGain = (1f - mix * 0.20f).coerceAtLeast(0.25f)

        for (i in out.indices) {
            val dry = if (i < input.size) input[i] else 0f
            var combSum = 0f

            for (c in combDelays.indices) {
                val buf = combBuffers[c]
                val idx = combIndices[c]
                val y = buf[idx]
                combFilterStates[c] = y * (1f - damp) + combFilterStates[c] * damp
                buf[idx] = dry * 0.25f + combFilterStates[c] * combFeedback
                combIndices[c] = (idx + 1) % buf.size
                combSum += y
            }

            var ap = combSum
            for (a in allpassDelays.indices) {
                val buf = allpassBuffers[a]
                val idx = allpassIndices[a]
                val bufOut = buf[idx]
                val y = -ap + bufOut
                buf[idx] = ap + bufOut * 0.5f
                allpassIndices[a] = (idx + 1) % buf.size
                ap = y
            }

            out[i] = dry * dryGain + ap * wetGain
        }
        return out
    }

    private fun applyOutputStage(samples: FloatArray, normalize: Boolean, outputGainDb: Float) {
        if (samples.isEmpty()) return
        if (normalize) {
            var peak = 0f
            for (s in samples) {
                val a = abs(s)
                if (a > peak) peak = a
            }
            if (peak > 1e-4f) {
                val gain = (0.89f / peak).coerceIn(0.20f, 4.0f)
                for (i in samples.indices) {
                    samples[i] *= gain
                }
            }
        }
        val postGainLin = if (abs(outputGainDb) > 0.05f) {
            10.0.pow(outputGainDb / 20.0).toFloat()
        } else 1f

        for (i in samples.indices) {
            val s = samples[i] * postGainLin
            samples[i] = if (abs(s) > 0.85f) {
                tanh(s.toDouble()).toFloat()
            } else {
                s
            }
        }
    }

    private fun applyBiquad(input: FloatArray, c: BiquadCoeffs): FloatArray {
        val out = FloatArray(input.size)
        var x1 = 0f
        var x2 = 0f
        var y1 = 0f
        var y2 = 0f
        for (i in input.indices) {
            val x0 = input[i]
            val y0 = c.b0 * x0 + c.b1 * x1 + c.b2 * x2 - c.a1 * y1 - c.a2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
            out[i] = y0
        }
        return out
    }

    private data class BiquadCoeffs(
        val b0: Float,
        val b1: Float,
        val b2: Float,
        val a1: Float,
        val a2: Float
    ) {
        companion object {
            fun highPass(sr: Float, freq: Float, q: Float): BiquadCoeffs {
                val w0 = 2.0 * PI * freq / sr
                val alpha = sin(w0) / (2.0 * q)
                val cosW = cos(w0)
                val a0 = 1.0 + alpha
                return BiquadCoeffs(
                    b0 = ((1.0 + cosW) / 2.0 / a0).toFloat(),
                    b1 = (-(1.0 + cosW) / a0).toFloat(),
                    b2 = ((1.0 + cosW) / 2.0 / a0).toFloat(),
                    a1 = (-2.0 * cosW / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat()
                )
            }

            fun lowPass(sr: Float, freq: Float, q: Float): BiquadCoeffs {
                val w0 = 2.0 * PI * freq / sr
                val alpha = sin(w0) / (2.0 * q)
                val cosW = cos(w0)
                val a0 = 1.0 + alpha
                return BiquadCoeffs(
                    b0 = ((1.0 - cosW) / 2.0 / a0).toFloat(),
                    b1 = ((1.0 - cosW) / a0).toFloat(),
                    b2 = ((1.0 - cosW) / 2.0 / a0).toFloat(),
                    a1 = (-2.0 * cosW / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat()
                )
            }

            fun peaking(sr: Float, freq: Float, q: Float, gainDb: Float): BiquadCoeffs {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * freq / sr
                val alpha = sin(w0) / (2.0 * q)
                val cosW = cos(w0)
                val a0 = 1.0 + alpha / a
                return BiquadCoeffs(
                    b0 = ((1.0 + alpha * a) / a0).toFloat(),
                    b1 = (-2.0 * cosW / a0).toFloat(),
                    b2 = ((1.0 - alpha * a) / a0).toFloat(),
                    a1 = (-2.0 * cosW / a0).toFloat(),
                    a2 = ((1.0 - alpha / a) / a0).toFloat()
                )
            }

            fun lowShelf(sr: Float, freq: Float, gainDb: Float): BiquadCoeffs {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * freq / sr
                val cosW = cos(w0)
                val sinW = sin(w0)
                val alpha = sinW / 2.0 * sqrt(2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                val a0 = (a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha
                return BiquadCoeffs(
                    b0 = (a * ((a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha) / a0).toFloat(),
                    b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW) / a0).toFloat(),
                    b2 = (a * ((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat(),
                    a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW) / a0).toFloat(),
                    a2 = (((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat()
                )
            }

            fun highShelf(sr: Float, freq: Float, gainDb: Float): BiquadCoeffs {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * freq / sr
                val cosW = cos(w0)
                val sinW = sin(w0)
                val alpha = sinW / 2.0 * sqrt(2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                val a0 = (a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha
                return BiquadCoeffs(
                    b0 = (a * ((a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha) / a0).toFloat(),
                    b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW) / a0).toFloat(),
                    b2 = (a * ((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat(),
                    a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW) / a0).toFloat(),
                    a2 = (((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat()
                )
            }
        }
    }
}
