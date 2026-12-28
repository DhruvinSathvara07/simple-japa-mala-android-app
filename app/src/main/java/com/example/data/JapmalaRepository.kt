package com.example.data

import com.example.data.local.ChantSessionDao
import com.example.data.local.ChantSessionEntity
import com.example.data.local.MalaPreferences
import com.example.data.local.MantraDao
import com.example.data.local.MantraEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.SeedMantras
import com.example.data.model.BeadMaterial
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class JapmalaRepository(
    private val mantraDao: MantraDao,
    private val sessionDao: ChantSessionDao,
    private val preferencesStore: PreferencesStore,
) {
    val allMantras: Flow<List<MantraEntity>> = mantraDao.observeAllMantras()
    val allSessions: Flow<List<ChantSessionEntity>> = sessionDao.observeAllSessions()
    val preferences: Flow<MalaPreferences> = preferencesStore.preferencesFlow

    fun observeMalasForToday(): Flow<Int> = sessionDao.observeMalasForDate(DateUtils.todayKey())

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (mantraDao.getMantraCount() == 0) {
            mantraDao.insertAll(SeedMantras.defaults())
        }
        val prefs = preferencesStore.preferencesFlow.first()
        val existing = mantraDao.getMantraById(prefs.activeMantraId)
        if (existing == null) {
            mantraDao.getFirstMantra()?.let { first ->
                preferencesStore.setActiveMantra(first.id, resetBeads = false)
            }
        }
    }

    suspend fun selectActiveMantra(mantraId: Long, resetBeads: Boolean = false) {
        preferencesStore.setActiveMantra(mantraId, resetBeads)
    }

    suspend fun saveBeadProgress(count: Int, roundStartMillis: Long) {
        preferencesStore.setCurrentBeadState(count, roundStartMillis)
    }

    suspend fun logCompletedMala(
        mantra: MantraEntity,
        targetPerMala: Int,
        roundStartMillis: Long,
    ): ChantSessionEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val durationSec = if (roundStartMillis > 0L) {
            ((now - roundStartMillis) / 1000L).toInt().coerceIn(1, 7200)
        } else {
            1
        }
        val session = ChantSessionEntity(
            mantraId = mantra.id,
            mantraTitle = mantra.title,
            beadsCompleted = targetPerMala,
            targetPerMala = targetPerMala,
            malasCompleted = 1,
            durationSeconds = durationSec,
            dateKey = DateUtils.formatDateKey(now),
            completedAtMillis = now,
        )
        val id = sessionDao.insert(session)
        session.copy(id = id)
    }

    suspend fun deleteSession(sessionId: Long) = withContext(Dispatchers.IO) {
        sessionDao.deleteById(sessionId)
    }

    suspend fun toggleFavorite(mantra: MantraEntity) = withContext(Dispatchers.IO) {
        mantraDao.setFavorite(mantra.id, !mantra.isFavorite)
    }

    suspend fun addCustomMantra(
        title: String,
        devanagari: String,
        transliteration: String,
        meaning: String,
        deity: String,
        recommendedCount: Int,
    ): Long = withContext(Dispatchers.IO) {
        mantraDao.insert(
            MantraEntity(
                title = title.trim(),
                devanagari = devanagari.trim(),
                transliteration = transliteration.trim(),
                meaning = meaning.trim(),
                deity = deity.trim().ifEmpty { "Custom" },
                recommendedCount = recommendedCount.coerceIn(9, 1008),
                isCustom = true,
                isFavorite = false,
                createdAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun updateCustomMantra(mantra: MantraEntity) = withContext(Dispatchers.IO) {
        mantraDao.update(mantra)
    }

    suspend fun deleteCustomMantra(id: Long) = withContext(Dispatchers.IO) {
        val prefs = preferencesStore.preferencesFlow.first()
        mantraDao.deleteCustomById(id)
        if (prefs.activeMantraId == id) {
            mantraDao.getFirstMantra()?.let { fallback ->
                preferencesStore.setActiveMantra(fallback.id, resetBeads = true)
            }
        }
    }

    suspend fun setBeadsPerMala(count: Int) = preferencesStore.setBeadsPerMala(count)
    suspend fun setDailySankalpa(malas: Int) = preferencesStore.setDailySankalpa(malas)
    suspend fun setBeadMaterial(material: BeadMaterial) = preferencesStore.setBeadMaterial(material)
    suspend fun setTapAnywhereEnabled(enabled: Boolean) = preferencesStore.setTapAnywhereEnabled(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = preferencesStore.setHapticsEnabled(enabled)
    suspend fun setBellSoundEnabled(enabled: Boolean) = preferencesStore.setBellSoundEnabled(enabled)
    suspend fun setKeepScreenAwake(enabled: Boolean) = preferencesStore.setKeepScreenAwake(enabled)
    suspend fun setAmbientTrack(track: com.example.util.AmbientTrack) = preferencesStore.setAmbientTrack(track)
    suspend fun setAmbientVolume(volume: Float) = preferencesStore.setAmbientVolume(volume)
    suspend fun setMantraVoiceEnabled(enabled: Boolean) = preferencesStore.setMantraVoiceEnabled(enabled)
    suspend fun setMantraVoiceMode(mode: com.example.util.MantraVoiceMode) = preferencesStore.setMantraVoiceMode(mode)
}
