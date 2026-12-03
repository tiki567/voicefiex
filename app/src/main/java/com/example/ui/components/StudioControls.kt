package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PresetCategory
import com.example.audio.VoicePreset
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun StudioParameterSlider(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color = CyanAccent,
    hint: String? = null,
    stepAmount: Float? = null,
    sliderTestTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioOutlineSubtle, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                if (!hint.isNullOrBlank()) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (stepAmount != null) {
                IconButton(
                    onClick = {
                        val next = (value - stepAmount).coerceIn(valueRange.start, valueRange.endInclusive)
                        onValueChange(next)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${sliderTestTag}_minus")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Giảm $title",
                        tint = TextSecondary
                    )
                }
            }

            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = StudioSurfaceHigh
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag(sliderTestTag)
            )

            if (stepAmount != null) {
                IconButton(
                    onClick = {
                        val next = (value + stepAmount).coerceIn(valueRange.start, valueRange.endInclusive)
                        onValueChange(next)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${sliderTestTag}_plus")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tăng $title",
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accentColor: Color = AmberWarm,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioOutlineSubtle, RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = StudioSurfaceHigh,
                uncheckedBorderColor = StudioOutline
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun PresetChipCard(
    preset: VoicePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when {
        preset.isCustom -> AmberWarm
        preset.id == "original" -> TextSecondary
        preset.category == PresetCategory.ENHANCE -> CyanAccent
        preset.category == PresetCategory.SPACE -> AmberWarm
        else -> CoralPrimary
    }

    val icon: ImageVector = when {
        preset.isCustom -> Icons.Rounded.Tune
        preset.id == "original" -> Icons.Rounded.Mic
        preset.id == "robot" -> Icons.Rounded.SmartToy
        preset.category == PresetCategory.ENHANCE -> Icons.Rounded.AutoAwesome
        preset.category == PresetCategory.SPACE -> Icons.Rounded.SpatialAudioOff
        else -> Icons.Rounded.GraphicEq
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else StudioSurfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else StudioOutlineSubtle
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(136.dp)
            .testTag("preset_card_${preset.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (selected) 0.28f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
                if (preset.isCustom) {
                    Text(
                        text = "TỰ LƯU",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberWarm
                    )
                }
            }
            Text(
                text = preset.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) accent else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun formatSignedSemitones(st: Float): String {
    val rounded = (st * 10f).roundToInt() / 10f
    return when {
        rounded > 0.05f -> "+%.1f st".format(rounded)
        rounded < -0.05f -> "%.1f st".format(rounded)
        else -> "0.0 st"
    }
}

fun formatSignedDb(db: Float): String {
    val rounded = (db * 10f).roundToInt() / 10f
    return when {
        rounded > 0.05f -> "+%.1f dB".format(rounded)
        rounded < -0.05f -> "%.1f dB".format(rounded)
        else -> "0.0 dB"
    }
}

fun formatPercent(fraction: Float): String {
    return "${(fraction * 100f).roundToInt()}%"
}
