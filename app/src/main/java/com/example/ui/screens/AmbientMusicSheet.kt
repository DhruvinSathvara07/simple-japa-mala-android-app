package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.TempleSaffron
import com.example.ui.theme.WarmApricot
import com.example.ui.theme.WarmUmber
import com.example.util.AmbientAudioState
import com.example.util.AmbientTrack
import com.example.util.MantraVoiceMode
import com.example.util.MantraVoiceState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AmbientMusicSheet(
    activeMantraTitle: String,
    activeMantraDevanagari: String,
    audioState: AmbientAudioState,
    voiceState: MantraVoiceState,
    onDismiss: () -> Unit,
    onSelectTrack: (AmbientTrack) -> Unit,
    onTogglePlayPause: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMantraVoice: (Boolean) -> Unit,
    onSelectVoiceMode: (MantraVoiceMode) -> Unit,
    onPreviewVoice: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.music_sheet_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = EspressoInk,
                    )
                    Text(
                        text = stringResource(R.string.music_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmUmber,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (audioState.isPlaying) TempleSaffron else WarmApricot,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onTogglePlayPause() }
                        .testTag("music_sheet_play_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (audioState.isPlaying) "Pause chanting and music" else "Play chanting and music",
                            tint = if (audioState.isPlaying) MaterialTheme.colorScheme.onPrimary else TempleSaffron,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Spoken Mantra Voice Card (always speaks the EXACT selected mantra!)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (voiceState.voiceEnabled) WarmApricot.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (voiceState.voiceEnabled) TempleSaffron.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RecordVoiceOver,
                            contentDescription = null,
                            tint = TempleSaffron,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Chant Active Mantra Aloud",
                                style = MaterialTheme.typography.titleSmall,
                                color = EspressoInk,
                            )
                            Text(
                                text = if (activeMantraDevanagari.isNotBlank()) {
                                    "$activeMantraTitle (${activeMantraDevanagari.replace("\n", " ")})"
                                } else {
                                    activeMantraTitle
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmUmber,
                                maxLines = 1,
                            )
                        }
                        Switch(
                            checked = voiceState.voiceEnabled,
                            onCheckedChange = onToggleMantraVoice,
                            modifier = Modifier.testTag("switch_mantra_voice"),
                        )
                    }

                    if (voiceState.voiceEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            MantraVoiceMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = voiceState.mode == mode,
                                    onClick = { onSelectVoiceMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("voice_mode_${mode.storageKey}"),
                                )
                            }
                            TextButton(
                                onClick = onPreviewVoice,
                                modifier = Modifier.testTag("preview_mantra_voice_button"),
                            ) {
                                Text("Hear Now", color = TempleSaffron)
                            }
                        }
                        voiceState.errorMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Background Drone & Music",
                style = MaterialTheme.typography.labelLarge,
                color = WarmUmber,
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Volume Slider
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { onVolumeChange((audioState.volume - 0.15f).coerceAtLeast(0f)) },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeDown,
                            contentDescription = "Lower volume",
                            tint = WarmUmber,
                        )
                    }
                    Slider(
                        value = audioState.volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = TempleSaffron,
                            activeTrackColor = TempleSaffron,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ambient_volume_slider"),
                    )
                    IconButton(
                        onClick = { onVolumeChange((audioState.volume + 0.15f).coerceAtMost(1f)) },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = "Raise volume",
                            tint = TempleSaffron,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Track Selection Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AmbientTrack.entries.forEach { track ->
                    val isSelected = audioState.selectedTrack == track
                    val isTrackPlaying = isSelected && audioState.isPlaying

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) WarmApricot else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) TempleSaffron else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (isSelected) onTogglePlayPause() else onSelectTrack(track)
                            }
                            .testTag("ambient_track_${track.storageKey}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isTrackPlaying) TempleSaffron
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = when {
                                        isTrackPlaying -> Icons.Filled.GraphicEq
                                        isSelected -> Icons.Filled.PlayArrow
                                        else -> Icons.Outlined.SelfImprovement
                                    },
                                    contentDescription = null,
                                    tint = if (isTrackPlaying) MaterialTheme.colorScheme.onPrimary else TempleSaffron,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = EspressoInk,
                                )
                                Text(
                                    text = track.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmUmber,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = track.devanagari,
                                fontFamily = DevanagariFontFamily,
                                fontSize = 13.sp,
                                color = TempleSaffron.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
    }
}
