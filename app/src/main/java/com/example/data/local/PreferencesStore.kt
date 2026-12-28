package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BeadMaterial
import com.example.util.AmbientTrack
import com.example.util.MantraVoiceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.japmalaDataStore: DataStore<Preferences> by preferencesDataStore(name = "japmala_prefs")

data class MalaPreferences(
    val activeMantraId: Long = 1L,
    val currentBeadCount: Int = 0,
    val roundStartMillis: Long = 0L,
    val beadsPerMala: Int = 108,
    val dailySankalpaMalas: Int = 4,
    val beadMaterial: BeadMaterial = BeadMaterial.RUDRAKSHA,
    val tapAnywhereEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val bellSoundEnabled: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val ambientTrack: AmbientTrack = AmbientTrack.OM_NAMAH_SHIVAYA,
    val ambientVolume: Float = 0.65f,
    val mantraVoiceEnabled: Boolean = true,
    val mantraVoiceMode: MantraVoiceMode = MantraVoiceMode.CONTINUOUS,
)

class PreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.japmalaDataStore

    private object Keys {
        val ACTIVE_MANTRA_ID = longPreferencesKey("active_mantra_id")
        val CURRENT_BEAD_COUNT = intPreferencesKey("current_bead_count")
        val ROUND_START_MILLIS = longPreferencesKey("round_start_millis")
        val BEADS_PER_MALA = intPreferencesKey("beads_per_mala")
        val DAILY_SANKALPA_MALAS = intPreferencesKey("daily_sankalpa_malas")
        val BEAD_MATERIAL = stringPreferencesKey("bead_material")
        val TAP_ANYWHERE = booleanPreferencesKey("tap_anywhere_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val BELL_SOUND = booleanPreferencesKey("bell_sound_enabled")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val AMBIENT_TRACK = stringPreferencesKey("ambient_track")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val MANTRA_VOICE_ENABLED = booleanPreferencesKey("mantra_voice_enabled")
        val MANTRA_VOICE_MODE = stringPreferencesKey("mantra_voice_mode")
    }

    val preferencesFlow: Flow<MalaPreferences> = dataStore.data.map { prefs ->
        MalaPreferences(
            activeMantraId = prefs[Keys.ACTIVE_MANTRA_ID] ?: 1L,
            currentBeadCount = prefs[Keys.CURRENT_BEAD_COUNT] ?: 0,
            roundStartMillis = prefs[Keys.ROUND_START_MILLIS] ?: 0L,
            beadsPerMala = (prefs[Keys.BEADS_PER_MALA] ?: 108).coerceIn(9, 1008),
            dailySankalpaMalas = (prefs[Keys.DAILY_SANKALPA_MALAS] ?: 4).coerceIn(1, 108),
            beadMaterial = BeadMaterial.fromKey(prefs[Keys.BEAD_MATERIAL]),
            tapAnywhereEnabled = prefs[Keys.TAP_ANYWHERE] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            bellSoundEnabled = prefs[Keys.BELL_SOUND] ?: true,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
            ambientTrack = AmbientTrack.fromKey(prefs[Keys.AMBIENT_TRACK]),
            ambientVolume = (prefs[Keys.AMBIENT_VOLUME] ?: 0.65f).coerceIn(0f, 1f),
            mantraVoiceEnabled = prefs[Keys.MANTRA_VOICE_ENABLED] ?: true,
            mantraVoiceMode = MantraVoiceMode.fromKey(prefs[Keys.MANTRA_VOICE_MODE]),
        )
    }

    suspend fun setActiveMantra(mantraId: Long, resetBeads: Boolean = false) {
        dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_MANTRA_ID] = mantraId
            if (resetBeads) {
                prefs[Keys.CURRENT_BEAD_COUNT] = 0
                prefs[Keys.ROUND_START_MILLIS] = 0L
            }
        }
    }

    suspend fun setCurrentBeadState(count: Int, roundStartMillis: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.CURRENT_BEAD_COUNT] = count.coerceAtLeast(0)
            prefs[Keys.ROUND_START_MILLIS] = roundStartMillis
        }
    }

    suspend fun setBeadsPerMala(count: Int) {
        dataStore.edit { prefs ->
            val clamped = count.coerceIn(9, 1008)
            prefs[Keys.BEADS_PER_MALA] = clamped
            val current = prefs[Keys.CURRENT_BEAD_COUNT] ?: 0
            if (current >= clamped) {
                prefs[Keys.CURRENT_BEAD_COUNT] = 0
                prefs[Keys.ROUND_START_MILLIS] = 0L
            }
        }
    }

    suspend fun setDailySankalpa(malas: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.DAILY_SANKALPA_MALAS] = malas.coerceIn(1, 108)
        }
    }

    suspend fun setBeadMaterial(material: BeadMaterial) {
        dataStore.edit { prefs ->
            prefs[Keys.BEAD_MATERIAL] = material.storageKey
        }
    }

    suspend fun setTapAnywhereEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.TAP_ANYWHERE] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.HAPTICS] = enabled }
    }

    suspend fun setBellSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.BELL_SOUND] = enabled }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.KEEP_SCREEN_AWAKE] = enabled }
    }

    suspend fun setAmbientTrack(track: AmbientTrack) {
        dataStore.edit { prefs -> prefs[Keys.AMBIENT_TRACK] = track.storageKey }
    }

    suspend fun setAmbientVolume(volume: Float) {
        dataStore.edit { prefs -> prefs[Keys.AMBIENT_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMantraVoiceEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.MANTRA_VOICE_ENABLED] = enabled }
    }

    suspend fun setMantraVoiceMode(mode: MantraVoiceMode) {
        dataStore.edit { prefs -> prefs[Keys.MANTRA_VOICE_MODE] = mode.storageKey }
    }
}
