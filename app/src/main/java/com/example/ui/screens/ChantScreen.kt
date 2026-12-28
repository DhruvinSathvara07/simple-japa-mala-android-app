package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BeadMaterial
import com.example.ui.components.CircularMalaCanvas
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.BrassLight
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.IvoryCanvas
import com.example.ui.theme.SacredKumkum
import com.example.ui.theme.SandalwoodLight
import com.example.ui.theme.TempleSaffron
import com.example.ui.theme.WarmApricot
import com.example.ui.theme.WarmUmber
import com.example.ui.viewmodel.MalaUiState
import com.example.util.AmbientAudioState
import com.example.util.AmbientTrack
import com.example.util.MantraVoiceMode
import com.example.util.MantraVoiceState

@Composable
fun ChantScreen(
    state: MalaUiState,
    ambientAudioState: AmbientAudioState,
    mantraVoiceState: MantraVoiceState,
    onAdvanceBead: () -> Unit,
    onStartNextRound: () -> Unit,
    onUndoBead: () -> Unit,
    onResetRound: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenMantras: () -> Unit,
    onToggleTapAnywhere: (Boolean) -> Unit,
    onToggleBell: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleWakeLock: (Boolean) -> Unit,
    onSelectMaterial: (BeadMaterial) -> Unit,
    onSelectBeadsPerMala: (Int) -> Unit,
    onChangeDailySankalpa: (Int) -> Unit,
    onToggleAmbientMusic: () -> Unit,
    onSelectAmbientTrack: (AmbientTrack) -> Unit,
    onSetAmbientVolume: (Float) -> Unit,
    onToggleMantraVoice: (Boolean) -> Unit,
    onSelectVoiceMode: (MantraVoiceMode) -> Unit,
    onPreviewVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    DisposableEffect(view, state.keepScreenAwake) {
        val prev = view.keepScreenOn
        view.keepScreenOn = state.keepScreenAwake
        onDispose { view.keepScreenOn = prev }
    }

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val backgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                IvoryCanvas,
                SandalwoodLight.copy(alpha = 0.45f),
                IvoryCanvas,
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Header row: Today's progress badge + Audio & Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = WarmApricot,
                        border = BorderStroke(1.dp, TempleSaffron.copy(alpha = 0.22f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = TempleSaffron,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${stringResource(R.string.chant_malas_today)}: ${state.malasToday}/${state.dailySankalpaMalas}",
                                style = MaterialTheme.typography.labelMedium,
                                color = EspressoInk,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = state.beadMaterial.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmUmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleBell(!state.bellSoundEnabled) },
                        modifier = Modifier.testTag("quick_bell_toggle"),
                    ) {
                        Icon(
                            imageVector = if (state.bellSoundEnabled) {
                                Icons.Outlined.NotificationsActive
                            } else {
                                Icons.Outlined.NotificationsOff
                            },
                            contentDescription = "Toggle bell sound",
                            tint = if (state.bellSoundEnabled) TempleSaffron else WarmUmber,
                        )
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("mala_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.chant_settings),
                            tint = EspressoInk,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Active Mantra Card (tap to change mantra)
            val mantra = state.activeMantra
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenMantras() }
                    .testTag("active_mantra_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        if (mantra != null && mantra.devanagari.isNotBlank()) {
                            Text(
                                text = mantra.devanagari.replace("\n", " · "),
                                fontFamily = DevanagariFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.Medium,
                                color = TempleSaffron,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        Text(
                            text = mantra?.title ?: "Om Namah Shivaya",
                            style = MaterialTheme.typography.titleMedium,
                            color = EspressoInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (mantra != null) {
                            Text(
                                text = mantra.transliteration,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmUmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = stringResource(R.string.chant_switch_mantra),
                            tint = TempleSaffron,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Compact Peaceful Background Music Bar (Om Namah Shivaya & other spiritual drones)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (ambientAudioState.isPlaying) WarmApricot.copy(alpha = 0.85f)
                else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (ambientAudioState.isPlaying) TempleSaffron.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showMusicSheet = true }
                    .testTag("ambient_music_bar"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (ambientAudioState.isPlaying) Icons.Filled.GraphicEq else Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = if (ambientAudioState.isPlaying) TempleSaffron else AntiqueBrass,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val activeTitle = state.activeMantra?.title ?: ambientAudioState.selectedTrack.title
                        Text(
                            text = if (mantraVoiceState.voiceEnabled) activeTitle else ambientAudioState.selectedTrack.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = EspressoInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                ambientAudioState.isPlaying && mantraVoiceState.voiceEnabled && mantraVoiceState.mode == MantraVoiceMode.CONTINUOUS ->
                                    "Chanting aloud + ${ambientAudioState.selectedTrack.title}"
                                ambientAudioState.isPlaying && mantraVoiceState.voiceEnabled && mantraVoiceState.mode == MantraVoiceMode.ON_TAP ->
                                    "Drone playing · Voice on bead tap"
                                ambientAudioState.isPlaying ->
                                    stringResource(R.string.music_bar_playing)
                                mantraVoiceState.voiceEnabled && mantraVoiceState.mode == MantraVoiceMode.ON_TAP ->
                                    "Voice speaks on each bead · Tap for options"
                                else ->
                                    stringResource(R.string.music_bar_idle)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ambientAudioState.isPlaying) TempleSaffron else WarmUmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onToggleAmbientMusic,
                        modifier = Modifier.testTag("ambient_quick_play_pause"),
                    ) {
                        Icon(
                            imageVector = if (ambientAudioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (ambientAudioState.isPlaying) "Pause chanting music" else "Play chanting music",
                            tint = TempleSaffron,
                        )
                    }
                }
            }

            // Mala completion celebration banner
            AnimatedVisibility(
                visible = state.showMalaCompleteBanner,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BrassLight,
                    border = BorderStroke(1.dp, AntiqueBrass.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clickable { onDismissBanner() }
                        .testTag("mala_complete_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = "ॐ", fontSize = 20.sp, color = SacredKumkum)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.chant_mala_complete_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = EspressoInk,
                            )
                            Text(
                                text = stringResource(R.string.chant_mala_complete_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmUmber,
                            )
                        }
                    }
                }
            }

            // Main centerpiece: High-FPS cached Circular 108-Bead Mala
            CircularMalaCanvas(
                currentBead = state.currentBeadCount,
                beadsPerMala = state.beadsPerMala,
                roundStartMillis = state.roundStartMillis,
                beadMaterial = state.beadMaterial,
                tapAnywhereEnabled = state.tapAnywhereEnabled,
                pulseToken = state.pulseToken,
                onAdvanceBead = onAdvanceBead,
                onStartNextRound = onStartNextRound,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
            )

            // Bottom tactile action bar
            Text(
                text = if (state.currentBeadCount >= state.beadsPerMala) {
                    "Round finished & saved · Tap Start Next Round when ready"
                } else if (state.tapAnywhereEnabled) {
                    "Tap once or swipe once for 1 bead · No auto-advance"
                } else {
                    "Tap inside the ring once for 1 bead"
                },
                style = MaterialTheme.typography.bodySmall,
                color = WarmUmber,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ControlPillButton(
                    icon = Icons.AutoMirrored.Outlined.Undo,
                    label = "Undo",
                    enabled = state.currentBeadCount > 0 && state.currentBeadCount < state.beadsPerMala,
                    onClick = onUndoBead,
                    testTag = "undo_bead_button",
                )

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (state.tapAnywhereEnabled) WarmApricot
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (state.tapAnywhereEnabled) TempleSaffron.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onToggleTapAnywhere(!state.tapAnywhereEnabled) }
                        .testTag("tap_anywhere_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TouchApp,
                            contentDescription = null,
                            tint = if (state.tapAnywhereEnabled) TempleSaffron else WarmUmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.tapAnywhereEnabled) "Tap Mode On" else "Tap Mode Off",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (state.tapAnywhereEnabled) TempleSaffron else WarmUmber,
                        )
                    }
                }

                ControlPillButton(
                    icon = Icons.Outlined.Refresh,
                    label = "Reset",
                    enabled = state.currentBeadCount > 0,
                    onClick = { showResetDialog = true },
                    testTag = "reset_round_button",
                )
            }
        }
    }

    if (showSettingsSheet) {
        MalaSettingsSheet(
            state = state,
            onDismiss = { showSettingsSheet = false },
            onSelectMaterial = onSelectMaterial,
            onSelectBeadsPerMala = onSelectBeadsPerMala,
            onChangeDailySankalpa = onChangeDailySankalpa,
            onToggleTapAnywhere = onToggleTapAnywhere,
            onToggleHaptics = onToggleHaptics,
            onToggleBell = onToggleBell,
            onToggleWakeLock = onToggleWakeLock,
        )
    }

    if (showMusicSheet) {
        AmbientMusicSheet(
            activeMantraTitle = state.activeMantra?.title ?: "Om Namah Shivaya",
            activeMantraDevanagari = state.activeMantra?.devanagari ?: "ॐ नमः शिवाय",
            audioState = ambientAudioState,
            voiceState = mantraVoiceState,
            onDismiss = { showMusicSheet = false },
            onSelectTrack = onSelectAmbientTrack,
            onTogglePlayPause = onToggleAmbientMusic,
            onVolumeChange = onSetAmbientVolume,
            onToggleMantraVoice = onToggleMantraVoice,
            onSelectVoiceMode = onSelectVoiceMode,
            onPreviewVoice = onPreviewVoice,
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.chant_reset_title)) },
            text = { Text(stringResource(R.string.chant_reset_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetRound()
                    },
                    modifier = Modifier.testTag("confirm_reset_button"),
                ) {
                    Text(
                        stringResource(R.string.chant_reset_confirm),
                        color = SacredKumkum,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.chant_cancel))
                }
            },
        )
    }
}

@Composable
private fun ControlPillButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val contentColor = if (enabled) EspressoInk else WarmUmber.copy(alpha = 0.4f)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
        }
    }
}
