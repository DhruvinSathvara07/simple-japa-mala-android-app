package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.di.AppContainer

class JapmalaViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MalaViewModel::class.java) -> {
                MalaViewModel(
                    repository = container.repository,
                    hapticManager = container.hapticManager,
                    bellSynthesizer = container.bellSynthesizer,
                    audioEngine = container.spiritualAudioEngine,
                    voiceEngine = container.mantraVoiceEngine,
                ) as T
            }
            modelClass.isAssignableFrom(MantrasViewModel::class.java) -> {
                MantrasViewModel(repository = container.repository) as T
            }
            modelClass.isAssignableFrom(SadhanaViewModel::class.java) -> {
                SadhanaViewModel(repository = container.repository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
