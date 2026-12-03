package com.example.audio

import androidx.compose.runtime.Immutable

@Immutable
data class VoiceTuningParams(
    val pitchSemitones: Float = 0f,
    val formantSemitones: Float = 0f,
    val speedMultiplier: Float = 1.0f,
    val vibratoIntensity: Float = 0f,
    val noiseGateStrength: Float = 0f,
    val compressorAmount: Float = 0f,
    val highPassEnabled: Boolean = true,
    val normalizeEnabled: Boolean = true,
    val bassGainDb: Float = 0f,
    val midGainDb: Float = 0f,
    val trebleGainDb: Float = 0f,
    val reverbMix: Float = 0f,
    val echoMix: Float = 0f,
    val echoDelayMs: Float = 240f,
    val robotIntensity: Float = 0f
) {
    val isNeutral: Boolean
        get() = pitchSemitones == 0f &&
            formantSemitones == 0f &&
            speedMultiplier == 1.0f &&
            vibratoIntensity == 0f &&
            noiseGateStrength == 0f &&
            compressorAmount == 0f &&
            !highPassEnabled &&
            !normalizeEnabled &&
            bassGainDb == 0f &&
            midGainDb == 0f &&
            trebleGainDb == 0f &&
            reverbMix == 0f &&
            echoMix == 0f &&
            robotIntensity == 0f
}

enum class PresetCategory(val label: String) {
    ENHANCE("Cải thiện"),
    CHARACTER("Biến giọng"),
    SPACE("Không gian")
}

@Immutable
data class VoicePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: PresetCategory,
    val params: VoiceTuningParams,
    val isCustom: Boolean = false
)

object BuiltInPresets {
    val Original = VoicePreset(
        id = "original",
        name = "Bản gốc",
        subtitle = "Không chỉnh sửa",
        category = PresetCategory.ENHANCE,
        params = VoiceTuningParams(
            highPassEnabled = false,
            normalizeEnabled = false
        )
    )

    val all: List<VoicePreset> = listOf(
        Original,
        VoicePreset(
            id = "girl_soft",
            name = "Giọng Nữ Dịu",
            subtitle = "Thanh & tự nhiên",
            category = PresetCategory.CHARACTER,
            params = VoiceTuningParams(
                pitchSemitones = 5.5f,
                formantSemitones = 3.2f,
                noiseGateStrength = 0.25f,
                compressorAmount = 0.45f,
                highPassEnabled = true,
                normalizeEnabled = true,
                bassGainDb = -2.5f,
                midGainDb = 2.0f,
                trebleGainDb = 3.0f,
                reverbMix = 0.12f
            )
        ),
        VoicePreset(
            id = "girl_bright",
            name = "Giọng Nữ Cao",
            subtitle = "Trẻ trung & sáng",
            category = PresetCategory.CHARACTER,
            params = VoiceTuningParams(
                pitchSemitones = 7.5f,
                formantSemitones = 4.5f,
                noiseGateStrength = 0.25f,
                compressorAmount = 0.50f,
                highPassEnabled = true,
                normalizeEnabled = true,
                bassGainDb = -3.5f,
                midGainDb = 2.5f,
                trebleGainDb = 4.5f,
                reverbMix = 0.14f
            )
        ),
        VoicePreset(
            id = "studio_clean",
            name = "Phòng Thu",
            subtitle = "Lọc nhiễu & rõ nét",
            category = PresetCategory.ENHANCE,
            params = VoiceTuningParams(
                noiseGateStrength = 0.45f,
                compressorAmount = 0.65f,
                highPassEnabled = true,
                normalizeEnabled = true,
                bassGainDb = 2.0f,
                midGainDb = 2.5f,
                trebleGainDb = 3.0f,
                reverbMix = 0.08f
            )
        ),
        VoicePreset(
            id = "podcast_warm",
            name = "Podcast Ấm",
            subtitle = "Dày & truyền cảm",
            category = PresetCategory.ENHANCE,
            params = VoiceTuningParams(
                pitchSemitones = -1.0f,
                formantSemitones = -0.8f,
                noiseGateStrength = 0.40f,
                compressorAmount = 0.70f,
                highPassEnabled = true,
                normalizeEnabled = true,
                bassGainDb = 4.5f,
                midGainDb = 1.5f,
                trebleGainDb = 1.5f,
                reverbMix = 0.05f
            )
        ),
        VoicePreset(
            id = "deep_male",
            name = "Nam Trầm",
            subtitle = "Trầm ấm & uy lực",
            category = PresetCategory.CHARACTER,
            params = VoiceTuningParams(
                pitchSemitones = -4.5f,
                formantSemitones = -2.5f,
                compressorAmount = 0.50f,
                highPassEnabled = true,
                normalizeEnabled = true,
                bassGainDb = 4.0f,
                midGainDb = 1.0f
            )
        ),
        VoicePreset(
            id = "chibi",
            name = "Em Bé",
            subtitle = "Dễ thương & lanh lảnh",
            category = PresetCategory.CHARACTER,
            params = VoiceTuningParams(
                pitchSemitones = 9.5f,
                formantSemitones = 6.0f,
                speedMultiplier = 1.08f,
                compressorAmount = 0.40f,
                highPassEnabled = true,
                normalizeEnabled = true,
                trebleGainDb = 2.5f
            )
        ),
        VoicePreset(
            id = "giant",
            name = "Khổng Lồ",
            subtitle = "Siêu trầm vang rền",
            category = PresetCategory.CHARACTER,
            params = VoiceTuningParams(
                pitchSemitones = -7.5f,
                formantSemitones = -4.5f,
                speedMultiplier = 0.90f,
                compressorAmount = 0.55f,
                bassGainDb = 5.5f,
                reverbMix = 0.35f
            )
        ),
        VoicePreset(
            id = "robot",
            name = "Robot",
            subtitle = "Điện tử tương lai",
            category = PresetCategory.CHARACTER,
            params = VoiceTuningParams(
                compressorAmount = 0.60f,
                midGainDb = 4.0f,
                reverbMix = 0.18f,
                robotIntensity = 0.85f
            )
        ),
        VoicePreset(
            id = "cave",
            name = "Hang Động",
            subtitle = "Vang vọng sâu",
            category = PresetCategory.SPACE,
            params = VoiceTuningParams(
                pitchSemitones = -1.5f,
                highPassEnabled = true,
                normalizeEnabled = true,
                reverbMix = 0.65f,
                echoMix = 0.50f,
                echoDelayMs = 340f
            )
        )
    )
}
