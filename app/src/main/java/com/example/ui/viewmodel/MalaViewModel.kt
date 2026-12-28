package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.JapmalaRepository
import com.example.data.local.MalaPreferences
import com.example.data.local.MantraEntity
import com.example.data.model.BeadMaterial
import com.example.util.AmbientAudioState
import com.example.util.AmbientTrack
import com.example.util.BellAudioSynthesizer
import com.example.util.HapticManager
import com.example.util.MantraVoiceEngine
import com.example.util.MantraVoiceMode
import com.example.util.MantraVoiceState
import com.example.util.SpiritualAudioEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class MalaUiState(
    val activeMantra: MantraEntity? = null,
    val currentBeadCount: Int = 0,
    val beadsPerMala: Int = 108,
    val malasToday: Int = 0,
    val dailySankalpaMalas: Int = 4,
    val roundStartMillis: Long = 0L,
    val beadMaterial: BeadMaterial = BeadMaterial.RUDRAKSHA,
    val tapAnywhereEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val bellSoundEnabled: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val showMalaCompleteBanner: Boolean = false,
    val lastCompletedMantraTitle: String = "",
    val pulseToken: Int = 0,
    val isLoading: Boolean = true,
)

private data class LiveBeadState(
    val count: Int = 0,
    val roundStartMillis: Long = 0L,
    val pulseToken: Int = 0,
    val roundLogged: Boolean = false,
    val initialized: Boolean = false,
)

private data class StaticChantSettings(
    val activeMantra: MantraEntity? = null,
    val beadsPerMala: Int = 108,
    val dailySankalpaMalas: Int = 4,
    val beadMaterial: BeadMaterial = BeadMaterial.RUDRAKSHA,
    val tapAnywhereEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val bellSoundEnabled: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val isLoading: Boolean = true,
)

class MalaViewModel(
    private val repository: JapmalaRepository,
    private val hapticManager: HapticManager,
    private val bellSynthesizer: BellAudioSynthesizer,
    private val audioEngine: SpiritualAudioEngine,
    private val voiceEngine: MantraVoiceEngine,
) : ViewModel() {

    private val _liveBead = MutableStateFlow(LiveBeadState())
    private val _bannerState = MutableStateFlow(false to "")

    private var persistJob: Job? = null
    private var bannerJob: Job? = null
    private var volumePersistJob: Job? = null
    private var lastSyncedMantraId: Long? = null

    val ambientAudioState: StateFlow<AmbientAudioState> = audioEngine.state
    val mantraVoiceState: StateFlow<MantraVoiceState> = voiceEngine.state

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val prefs = repository.preferences.first()
            _liveBead.value = LiveBeadState(
                count = prefs.currentBeadCount.coerceIn(0, prefs.beadsPerMala),
                roundStartMillis = prefs.roundStartMillis,
                pulseToken = 0,
                roundLogged = prefs.currentBeadCount >= prefs.beadsPerMala,
                initialized = true,
            )
            audioEngine.restorePreferences(prefs.ambientTrack, prefs.ambientVolume)
            voiceEngine.restorePreferences(prefs.mantraVoiceEnabled, prefs.mantraVoiceMode)
        }
        // Automatically keep the spoken mantra AND matching background drone synced to the selected mantra!
        viewModelScope.launch {
            combine(
                repository.preferences.map { it.activeMantraId }.distinctUntilChanged(),
                repository.allMantras,
            ) { activeId, mantras ->
                mantras.firstOrNull { it.id == activeId } ?: mantras.firstOrNull()
            }.distinctUntilChanged().collect { mantra ->
                if (mantra != null) {
                    voiceEngine.updateActiveMantra(
                        devanagari = mantra.devanagari,
                        transliteration = mantra.transliteration,
                        title = mantra.title,
                    )
                    // When switching to a different mantra, auto-pair its matching sacred soundscape!
                    val previousId = lastSyncedMantraId
                    lastSyncedMantraId = mantra.id
                    if (previousId != null && previousId != mantra.id) {
                        val matchedTrack = AmbientTrack.forMantra(mantra.title, mantra.deity)
                        audioEngine.selectTrack(matchedTrack, autoPlay = audioEngine.state.value.isPlaying)
                        launch(Dispatchers.IO) { repository.setAmbientTrack(matchedTrack) }
                    }
                }
            }
        }
    }

    private val staticSettingsFlow = combine(
        repository.preferences.map { prefs ->
            prefs.copy(currentBeadCount = 0, roundStartMillis = 0L)
        }.distinctUntilChanged(),
        repository.allMantras,
    ) { prefs: MalaPreferences, mantras: List<MantraEntity> ->
        val activeMantra = mantras.firstOrNull { it.id == prefs.activeMantraId } ?: mantras.firstOrNull()
        StaticChantSettings(
            activeMantra = activeMantra,
            beadsPerMala = prefs.beadsPerMala,
            dailySankalpaMalas = prefs.dailySankalpaMalas,
            beadMaterial = prefs.beadMaterial,
            tapAnywhereEnabled = prefs.tapAnywhereEnabled,
            hapticsEnabled = prefs.hapticsEnabled,
            bellSoundEnabled = prefs.bellSoundEnabled,
            keepScreenAwake = prefs.keepScreenAwake,
            isLoading = mantras.isEmpty(),
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    val uiState: StateFlow<MalaUiState> = combine(
        staticSettingsFlow,
        _liveBead,
        repository.observeMalasForToday(),
        _bannerState,
    ) { settings, live, malasToday, banner ->
        MalaUiState(
            activeMantra = settings.activeMantra,
            currentBeadCount = live.count.coerceIn(0, settings.beadsPerMala),
            beadsPerMala = settings.beadsPerMala,
            malasToday = malasToday,
            dailySankalpaMalas = settings.dailySankalpaMalas,
            roundStartMillis = live.roundStartMillis,
            beadMaterial = settings.beadMaterial,
            tapAnywhereEnabled = settings.tapAnywhereEnabled,
            hapticsEnabled = settings.hapticsEnabled,
            bellSoundEnabled = settings.bellSoundEnabled,
            keepScreenAwake = settings.keepScreenAwake,
            showMalaCompleteBanner = banner.first,
            lastCompletedMantraTitle = banner.second,
            pulseToken = live.pulseToken,
            isLoading = settings.isLoading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MalaUiState(),
    )

    fun advanceBead() {
        val state = uiState.value
        val mantra = state.activeMantra ?: return
        val live = _liveBead.value
        val target = state.beadsPerMala

        // Never advance past target automatically — user must explicitly tap "Start Next Round"!
        if (live.count >= target) return

        val nextCount = live.count + 1
        val now = System.currentTimeMillis()
        val roundStart = if (live.count == 0 || live.roundStartMillis == 0L) now else live.roundStartMillis

        // Speak mantra once per bead if user selected "On Every Bead" mode
        voiceEngine.speakOnceForBeadTap()

        if (nextCount >= target) {
            // Hold cleanly at 108/108 (NO silent auto-reset / auto-rollover!)
            _liveBead.value = LiveBeadState(
                count = target,
                roundStartMillis = roundStart,
                pulseToken = live.pulseToken + 1,
                roundLogged = true,
                initialized = true,
            )
            persistJob?.cancel()

            if (state.hapticsEnabled) hapticManager.malaComplete()
            if (state.bellSoundEnabled) bellSynthesizer.playTempleBell()

            if (!live.roundLogged) {
                viewModelScope.launch(Dispatchers.IO) {
                    repository.saveBeadProgress(target, roundStart)
                    repository.logCompletedMala(
                        mantra = mantra,
                        targetPerMala = target,
                        roundStartMillis = roundStart,
                    )
                }
            }
            showCompletionBanner(mantra.title)
        } else {
            _liveBead.value = LiveBeadState(
                count = nextCount,
                roundStartMillis = roundStart,
                pulseToken = live.pulseToken + 1,
                roundLogged = false,
                initialized = true,
            )
            if (state.hapticsEnabled) hapticManager.beadTick()
            scheduleDebouncedPersist(nextCount, roundStart)
        }
    }

    fun startNextRound() {
        persistJob?.cancel()
        bannerJob?.cancel()
        _bannerState.value = false to ""
        _liveBead.value = LiveBeadState(
            count = 0,
            roundStartMillis = 0L,
            pulseToken = _liveBead.value.pulseToken,
            roundLogged = false,
            initialized = true,
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveBeadProgress(0, 0L)
        }
    }

    private fun scheduleDebouncedPersist(count: Int, roundStart: Long) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(350L)
            repository.saveBeadProgress(count, roundStart)
        }
    }

    fun flushPendingProgress() {
        val live = _liveBead.value
        if (!live.initialized) return
        persistJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveBeadProgress(live.count, live.roundStartMillis)
        }
    }

    fun undoBead() {
        val live = _liveBead.value
        // Prevent undoing after a mala is already completed and saved to history
        if (live.count <= 0 || live.roundLogged) return
        val updated = live.count - 1
        val startMillis = if (updated == 0) 0L else live.roundStartMillis
        _liveBead.value = live.copy(count = updated, roundStartMillis = startMillis)
        scheduleDebouncedPersist(updated, startMillis)
    }

    fun resetRound() {
        startNextRound()
    }

    fun dismissCompletionBanner() {
        bannerJob?.cancel()
        _bannerState.value = false to ""
    }

    private fun showCompletionBanner(mantraTitle: String) {
        bannerJob?.cancel()
        _bannerState.value = true to mantraTitle
    }

    fun setBeadMaterial(material: BeadMaterial) {
        viewModelScope.launch(Dispatchers.IO) { repository.setBeadMaterial(material) }
    }

    fun setBeadsPerMala(count: Int) {
        val clamped = count.coerceIn(9, 1008)
        if (_liveBead.value.count >= clamped) {
            _liveBead.value = _liveBead.value.copy(count = 0, roundStartMillis = 0L, roundLogged = false)
        }
        viewModelScope.launch(Dispatchers.IO) { repository.setBeadsPerMala(clamped) }
    }

    fun setDailySankalpa(malas: Int) {
        viewModelScope.launch(Dispatchers.IO) { repository.setDailySankalpa(malas) }
    }

    fun setTapAnywhereEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { repository.setTapAnywhereEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { repository.setHapticsEnabled(enabled) }
    }

    fun setBellSoundEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { repository.setBellSoundEnabled(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { repository.setKeepScreenAwake(enabled) }
    }

    // Coordinated Spoken Mantra Voice + Sacred Background Drone controls
    fun toggleAmbientMusic() {
        val nextPlaying = !audioEngine.state.value.isPlaying
        audioEngine.setPlaying(nextPlaying)
        voiceEngine.syncPlaybackWithAmbient(nextPlaying)
    }

    fun selectAmbientTrack(track: AmbientTrack) {
        audioEngine.selectTrack(track, autoPlay = true)
        voiceEngine.syncPlaybackWithAmbient(true)
        viewModelScope.launch(Dispatchers.IO) { repository.setAmbientTrack(track) }
    }

    fun setAmbientVolume(volume: Float) {
        audioEngine.setVolume(volume)
        volumePersistJob?.cancel()
        volumePersistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(250L)
            repository.setAmbientVolume(volume)
        }
    }

    fun setMantraVoiceEnabled(enabled: Boolean) {
        voiceEngine.setVoiceEnabled(enabled)
        viewModelScope.launch(Dispatchers.IO) { repository.setMantraVoiceEnabled(enabled) }
    }

    fun setMantraVoiceMode(mode: MantraVoiceMode) {
        voiceEngine.setMode(mode)
        viewModelScope.launch(Dispatchers.IO) { repository.setMantraVoiceMode(mode) }
    }

    fun previewActiveMantraVoice() {
        voiceEngine.previewCurrentMantra()
    }

    override fun onCleared() {
        super.onCleared()
        flushPendingProgress()
    }
}
