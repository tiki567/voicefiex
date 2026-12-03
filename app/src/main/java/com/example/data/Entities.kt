package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.audio.PresetCategory
import com.example.audio.VoicePreset
import com.example.audio.VoiceTuningParams

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val filePath: String,
    val durationMs: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val appliedPresetName: String = "Bản gốc",
    val isTunedCopy: Boolean = false
)

@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val pitchSemitones: Float,
    val formantSemitones: Float,
    val speedMultiplier: Float,
    val vibratoIntensity: Float,
    val vibratoRateHz: Float = 5.4f,
    val noiseGateStrength: Float,
    val compressorAmount: Float,
    val deEsserStrength: Float = 0f,
    val warmthDrive: Float = 0f,
    val outputGainDb: Float = 0f,
    val highPassEnabled: Boolean,
    val highPassHz: Float = 80f,
    val lowPassHz: Float = 20000f,
    val autoTrimSilence: Boolean = false,
    val normalizeEnabled: Boolean,
    val bassGainDb: Float,
    val midGainDb: Float,
    val trebleGainDb: Float,
    val chorusMix: Float = 0f,
    val reverbMix: Float,
    val reverbRoomSize: Float = 0.55f,
    val echoMix: Float,
    val echoDelayMs: Float,
    val echoFeedback: Float = 0.42f,
    val robotIntensity: Float,
    val bitcrushAmount: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toVoicePreset(): VoicePreset = VoicePreset(
        id = "custom_$id",
        name = name,
        subtitle = "Cấu hình tự lưu",
        category = PresetCategory.CHARACTER,
        params = VoiceTuningParams(
            pitchSemitones = pitchSemitones,
            formantSemitones = formantSemitones,
            speedMultiplier = speedMultiplier,
            vibratoIntensity = vibratoIntensity,
            vibratoRateHz = vibratoRateHz,
            noiseGateStrength = noiseGateStrength,
            compressorAmount = compressorAmount,
            deEsserStrength = deEsserStrength,
            warmthDrive = warmthDrive,
            outputGainDb = outputGainDb,
            highPassEnabled = highPassEnabled,
            highPassHz = highPassHz,
            lowPassHz = lowPassHz,
            autoTrimSilence = autoTrimSilence,
            normalizeEnabled = normalizeEnabled,
            bassGainDb = bassGainDb,
            midGainDb = midGainDb,
            trebleGainDb = trebleGainDb,
            chorusMix = chorusMix,
            reverbMix = reverbMix,
            reverbRoomSize = reverbRoomSize,
            echoMix = echoMix,
            echoDelayMs = echoDelayMs,
            echoFeedback = echoFeedback,
            robotIntensity = robotIntensity,
            bitcrushAmount = bitcrushAmount
        ),
        isCustom = true
    )

    companion object {
        fun fromParams(name: String, params: VoiceTuningParams): CustomPresetEntity =
            CustomPresetEntity(
                name = name,
                pitchSemitones = params.pitchSemitones,
                formantSemitones = params.formantSemitones,
                speedMultiplier = params.speedMultiplier,
                vibratoIntensity = params.vibratoIntensity,
                vibratoRateHz = params.vibratoRateHz,
                noiseGateStrength = params.noiseGateStrength,
                compressorAmount = params.compressorAmount,
                deEsserStrength = params.deEsserStrength,
                warmthDrive = params.warmthDrive,
                outputGainDb = params.outputGainDb,
                highPassEnabled = params.highPassEnabled,
                highPassHz = params.highPassHz,
                lowPassHz = params.lowPassHz,
                autoTrimSilence = params.autoTrimSilence,
                normalizeEnabled = params.normalizeEnabled,
                bassGainDb = params.bassGainDb,
                midGainDb = params.midGainDb,
                trebleGainDb = params.trebleGainDb,
                chorusMix = params.chorusMix,
                reverbMix = params.reverbMix,
                reverbRoomSize = params.reverbRoomSize,
                echoMix = params.echoMix,
                echoDelayMs = params.echoDelayMs,
                echoFeedback = params.echoFeedback,
                robotIntensity = params.robotIntensity,
                bitcrushAmount = params.bitcrushAmount
            )
    }
}
