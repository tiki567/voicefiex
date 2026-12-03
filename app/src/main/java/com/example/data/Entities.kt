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
    val noiseGateStrength: Float,
    val compressorAmount: Float,
    val highPassEnabled: Boolean,
    val normalizeEnabled: Boolean,
    val bassGainDb: Float,
    val midGainDb: Float,
    val trebleGainDb: Float,
    val reverbMix: Float,
    val echoMix: Float,
    val echoDelayMs: Float,
    val robotIntensity: Float,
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
            noiseGateStrength = noiseGateStrength,
            compressorAmount = compressorAmount,
            highPassEnabled = highPassEnabled,
            normalizeEnabled = normalizeEnabled,
            bassGainDb = bassGainDb,
            midGainDb = midGainDb,
            trebleGainDb = trebleGainDb,
            reverbMix = reverbMix,
            echoMix = echoMix,
            echoDelayMs = echoDelayMs,
            robotIntensity = robotIntensity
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
                noiseGateStrength = params.noiseGateStrength,
                compressorAmount = params.compressorAmount,
                highPassEnabled = params.highPassEnabled,
                normalizeEnabled = params.normalizeEnabled,
                bassGainDb = params.bassGainDb,
                midGainDb = params.midGainDb,
                trebleGainDb = params.trebleGainDb,
                reverbMix = params.reverbMix,
                echoMix = params.echoMix,
                echoDelayMs = params.echoDelayMs,
                robotIntensity = params.robotIntensity
            )
    }
}
