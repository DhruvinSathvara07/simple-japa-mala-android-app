package com.example.di

import android.content.Context
import com.example.data.JapmalaRepository
import com.example.data.local.JapmalaDatabase
import com.example.data.local.PreferencesStore
import com.example.util.BellAudioSynthesizer
import com.example.util.HapticManager
import com.example.util.MantraVoiceEngine
import com.example.util.SpiritualAudioEngine

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val database: JapmalaDatabase by lazy {
        JapmalaDatabase.getInstance(appContext)
    }

    private val preferencesStore: PreferencesStore by lazy {
        PreferencesStore(appContext)
    }

    val repository: JapmalaRepository by lazy {
        JapmalaRepository(
            mantraDao = database.mantraDao(),
            sessionDao = database.chantSessionDao(),
            preferencesStore = preferencesStore,
        )
    }

    val hapticManager: HapticManager by lazy {
        HapticManager(appContext)
    }

    val bellSynthesizer: BellAudioSynthesizer by lazy {
        BellAudioSynthesizer()
    }

    val spiritualAudioEngine: SpiritualAudioEngine by lazy {
        SpiritualAudioEngine(appContext)
    }

    val mantraVoiceEngine: MantraVoiceEngine by lazy {
        MantraVoiceEngine(appContext)
    }

    fun release() {
        mantraVoiceEngine.release()
        spiritualAudioEngine.release()
    }
}
