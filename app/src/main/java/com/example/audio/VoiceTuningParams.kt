package com.example.audio

import androidx.compose.runtime.Immutable

@Immutable
data class VoiceTuningParams(
    val pitchSemitones: Float = 0f,
    val formantSemitones: Float = 0f,
    val speedMultiplier: Float = 1.0f,
    val vibratoIntensity: Float = 0f,
    val vibratoRateHz: Float = 5.4f,
    val noiseGateStrength: Float = 0f,
    val compressorAmount: Float = 0f,
    val deEsserStrength: Float = 0f,
    val warmthDrive: Float = 0f,
    val outputGainDb: Float = 0f,
    val highPassEnabled: Boolean = true,
    val highPassHz: Float = 80f,
    val lowPassHz: Float = 20000f,
    val autoTrimSilence: Boolean = false,
    val normalizeEnabled: Boolean = true,
    val bassGainDb: Float = 0f,
    val midGainDb: Float = 0f,
    val trebleGainDb: Float = 0f,
    val chorusMix: Float = 0f,
    val reverbMix: Float = 0f,
    val reverbRoomSize: Float = 0.55f,
    val echoMix: Float = 0f,
    val echoDelayMs: Float = 240f,
    val echoFeedback: Float = 0.42f,
    val robotIntensity: Float = 0f,
    val bitcrushAmount: Float = 0f
) {
    val isNeutral: Boolean
        get() = pitchSemitones == 0f &&
            formantSemitones == 0f &&
            speedMultiplier == 1.0f &&
            vibratoIntensity == 0f &&
            noiseGateStrength == 0f &&
            compressorAmount == 0f &&
            deEsserStrength == 0f &&
            warmthDrive == 0f &&
            outputGainDb == 0f &&
            !highPassEnabled &&
            lowPassHz >= 19500f &&
            !autoTrimSilence &&
            !normalizeEnabled &&
            bassGainDb == 0f &&
            midGainDb == 0f &&
            trebleGainDb == 0f &&
            chorusMix == 0f &&
            reverbMix == 0f &&
            echoMix == 0f &&
            robotIntensity == 0f &&
            bitcrushAmount == 0f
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
                deEsserStrength = 0.35f,
                warmthDrive = 0.20f,
                highPassEnabled = true,
                normalizeEnabled = true,
                bassGainDb = -2.5f,
                midGainDb = 2.0f,
                trebleGainDb = 3.0f,
                reverbMix = 0.12f
            )
        ),
        VoicePreset(
            id = "girl_sweet",
            name = "Giọng Nữ Ngọt",
            subtitle = "Êm ái & trong trẻo",
            category = PresetCategory.CHARACTER,
            params = VoiceTuningParams(
                pitchSemitones = 6.2f,
                formantSemitones = 3.8f,
                noiseGateStrength = 0.30f,
                compressorAmount = 0.50f,
                deEsserStrength = 0.45f,
                warmthDrive = 0.25f,
                highPassEnabled = true,
                normalizeEnabled = true,
                bassGainDb = -2.0f,
                midGainDb = 2.5f,
                trebleGainDb = 3.5f,
                chorusMix = 0.12f,
                reverbMix = 0.14f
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
                deEsserStrength = 0.45f,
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
                deEsserStrength = 0.30f,
                warmthDrive = 0.15f,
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
                warmthDrive = 0.35f,
                highPassEnabled = true,
                normalizeEnabled = true,
                bassGainDb = 4.5f,
                midGainDb = 1.5f,
                trebleGainDb = 1.5f,
                reverbMix = 0.05f
            )
        ),
        VoicePreset(
            id = "asmr_warm",
            name = "ASMR Êm",
            subtitle = "Gần gũi & mượt mà",
            category = PresetCategory.ENHANCE,
            params = VoiceTuningParams(
                noiseGateStrength = 0.35f,
                compressorAmount = 0.55f,
                deEsserStrength = 0.50f,
                warmthDrive = 0.22f,
                highPassEnabled = true,
                highPassHz = 65f,
                normalizeEnabled = true,
                bassGainDb = 4.0f,
                trebleGainDb = 5.0f
            )
        ),
        VoicePreset(
            id = "stage_singer",
            name = "Ca Sĩ Sân Khấu",
            subtitle = "Hợp ca & vang rộng",
            category = PresetCategory.SPACE,
            params = VoiceTuningParams(
                compressorAmount = 0.65f,
                deEsserStrength = 0.35f,
                warmthDrive = 0.20f,
                highPassEnabled = true,
                normalizeEnabled = true,
                midGainDb = 2.5f,
                trebleGainDb = 3.0f,
                chorusMix = 0.35f,
                reverbMix = 0.40f,
                reverbRoomSize = 0.72f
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
                warmthDrive = 0.25f,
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
                reverbMix = 0.35f,
                reverbRoomSize = 0.80f
            )
        ),
        VoicePreset(
            id = "radio_comms",
            name = "Bộ Đàm",
            subtitle = "Radio cổ điển",
            category = PresetCategory.CHARACTER,
            params = VoiceTuningParams(
                compressorAmount = 0.75f,
                warmthDrive = 0.45f,
                highPassEnabled = true,
                highPassHz = 360f,
                lowPassHz = 3200f,
                normalizeEnabled = true,
                midGainDb = 6.0f,
                bitcrushAmount = 0.25f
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
                reverbRoomSize = 0.90f,
                echoMix = 0.50f,
                echoDelayMs = 340f,
                echoFeedback = 0.55f
            )
        )
    )
}
