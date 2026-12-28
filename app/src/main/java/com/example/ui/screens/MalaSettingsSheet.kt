package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BeadMaterial
import com.example.ui.viewmodel.MalaUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MalaSettingsSheet(
    state: MalaUiState,
    onDismiss: () -> Unit,
    onSelectMaterial: (BeadMaterial) -> Unit,
    onSelectBeadsPerMala: (Int) -> Unit,
    onChangeDailySankalpa: (Int) -> Unit,
    onToggleTapAnywhere: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleBell: (Boolean) -> Unit,
    onToggleWakeLock: (Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val presetCounts = listOf(108, 54, 27)
    var showCustomInput by remember {
        mutableStateOf(state.beadsPerMala !in presetCounts)
    }
    var customCountText by remember {
        mutableStateOf(if (state.beadsPerMala !in presetCounts) state.beadsPerMala.toString() else "21")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Bead Material Picker
            Text(
                text = stringResource(R.string.settings_bead_material),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BeadMaterial.entries.forEach { material ->
                    val isSelected = material == state.beadMaterial
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { onSelectMaterial(material) }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                            .testTag("bead_material_${material.storageKey}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Canvas(modifier = Modifier.size(28.dp)) {
                            val r = size.minDimension / 2f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        material.highlightColor,
                                        material.baseColor,
                                        material.shadowColor,
                                    ),
                                    center = Offset(r * 0.65f, r * 0.65f),
                                    radius = r * 1.4f,
                                ),
                                radius = r,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = material.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Beads per Mala Target
            Text(
                text = stringResource(R.string.settings_beads_per_mala),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presetCounts.forEach { count ->
                    FilterChip(
                        selected = !showCustomInput && state.beadsPerMala == count,
                        onClick = {
                            showCustomInput = false
                            onSelectBeadsPerMala(count)
                        },
                        label = { Text("$count") },
                        modifier = Modifier.testTag("bead_target_$count"),
                    )
                }
                FilterChip(
                    selected = showCustomInput,
                    onClick = { showCustomInput = true },
                    label = { Text(stringResource(R.string.settings_custom_count)) },
                    modifier = Modifier.testTag("bead_target_custom"),
                )
            }
            if (showCustomInput) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = customCountText,
                        onValueChange = { input ->
                            customCountText = input.filter { it.isDigit() }.take(4)
                        },
                        label = { Text(stringResource(R.string.settings_custom_beads_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            val parsed = customCountText.toIntOrNull()?.coerceIn(9, 1008) ?: 108
                            customCountText = parsed.toString()
                            onSelectBeadsPerMala(parsed)
                        },
                    ) {
                        Text(stringResource(R.string.chant_save))
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Daily Sankalpa Stepper
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_daily_sankalpa),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${state.dailySankalpaMalas * state.beadsPerMala} chants daily",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (state.dailySankalpaMalas > 1) {
                                    onChangeDailySankalpa(state.dailySankalpaMalas - 1)
                                }
                            },
                            modifier = Modifier.testTag("sankalpa_decrement"),
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease daily goal")
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "${state.dailySankalpaMalas}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (state.dailySankalpaMalas < 108) {
                                    onChangeDailySankalpa(state.dailySankalpaMalas + 1)
                                }
                            },
                            modifier = Modifier.testTag("sankalpa_increment"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase daily goal")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.settings_toggles),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            PreferenceSwitchRow(
                icon = Icons.Outlined.TouchApp,
                title = stringResource(R.string.settings_tap_mode),
                subtitle = stringResource(R.string.settings_tap_mode_desc),
                checked = state.tapAnywhereEnabled,
                onCheckedChange = onToggleTapAnywhere,
                testTag = "switch_tap_anywhere",
            )
            PreferenceSwitchRow(
                icon = Icons.Outlined.Vibration,
                title = stringResource(R.string.settings_haptics),
                subtitle = stringResource(R.string.settings_haptics_desc),
                checked = state.hapticsEnabled,
                onCheckedChange = onToggleHaptics,
                testTag = "switch_haptics",
            )
            PreferenceSwitchRow(
                icon = Icons.Outlined.MusicNote,
                title = stringResource(R.string.settings_bell),
                subtitle = stringResource(R.string.settings_bell_desc),
                checked = state.bellSoundEnabled,
                onCheckedChange = onToggleBell,
                testTag = "switch_bell",
            )
            PreferenceSwitchRow(
                icon = Icons.Outlined.WbSunny,
                title = stringResource(R.string.settings_wake_lock),
                subtitle = stringResource(R.string.settings_wake_lock_desc),
                checked = state.keepScreenAwake,
                onCheckedChange = onToggleWakeLock,
                testTag = "switch_wake_lock",
            )
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
