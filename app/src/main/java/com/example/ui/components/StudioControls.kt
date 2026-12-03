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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PresetCategory
import com.example.audio.VoicePreset
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Parameter slider with unlimited adjustment support:
 * - Slider dynamically expands its track if the value exceeds [defaultRange]
 * - Minus/Plus buttons step freely beyond [defaultRange] (only guarded by physical [hardMin]/[hardMax])
 * - Tapping the numeric readout badge lets the user type any arbitrary value directly
 */
@Composable
fun StudioParameterSlider(
    title: String,
    valueText: String,
    value: Float,
    defaultRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color = CyanAccent,
    hint: String? = null,
    stepAmount: Float = 0.05f,
    displayMultiplier: Float = 1f,
    unitLabel: String = "",
    hardMin: Float? = null,
    hardMax: Float? = null,
    sliderTestTag: String,
    modifier: Modifier = Modifier
) {
    var showNumberDialog by remember { mutableStateOf(false) }

    val effectiveMin = min(defaultRange.start, value)
    val effectiveMax = max(defaultRange.endInclusive, value)
    val sliderRange = if (effectiveMax > effectiveMin) {
        effectiveMin..effectiveMax
    } else {
        defaultRange
    }

    fun clampPhysical(candidate: Float): Float {
        var res = candidate
        if (hardMin != null) res = max(hardMin, res)
        if (hardMax != null) res = min(hardMax, res)
        return res
    }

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
            Surface(
                onClick = { showNumberDialog = true },
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${sliderTestTag}_value_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Nhập số tùy ý cho $title",
                        tint = accentColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onValueChange(clampPhysical(value - stepAmount)) },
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

            Slider(
                value = value.coerceIn(sliderRange.start, sliderRange.endInclusive),
                onValueChange = { onValueChange(clampPhysical(it)) },
                valueRange = sliderRange,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = StudioSurfaceHigh
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag(sliderTestTag)
            )

            IconButton(
                onClick = { onValueChange(clampPhysical(value + stepAmount)) },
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

    if (showNumberDialog) {
        val initialDisplay = (value * displayMultiplier).let { num ->
            val rounded = (num * 100f).roundToInt() / 100f
            if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
        }
        var inputText by remember(value) { mutableStateOf(initialDisplay) }
        val parsedValue = inputText.replace(',', '.').toFloatOrNull()

        AlertDialog(
            onDismissRequest = { showNumberDialog = false },
            containerColor = StudioSurfaceElevated,
            title = {
                Text(
                    text = "$title (${if (unitLabel.isBlank()) "Tự do" else unitLabel})",
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Nhập bất kỳ giá trị nào theo ý muốn (không giới hạn ngưỡng tối đa).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = true,
                        suffix = if (unitLabel.isNotBlank()) {
                            { Text(unitLabel, color = accentColor) }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${sliderTestTag}_number_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (parsedValue != null) {
                            onValueChange(clampPhysical(parsedValue / displayMultiplier))
                            showNumberDialog = false
                        }
                    },
                    enabled = parsedValue != null,
                    modifier = Modifier.testTag("${sliderTestTag}_number_confirm")
                ) {
                    Text(stringResource(R.string.dialog_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNumberDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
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
