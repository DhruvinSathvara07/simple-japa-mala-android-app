package com.example.util

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class MantraVoiceMode(val storageKey: String, val label: String, val description: String) {
    CONTINUOUS(
        storageKey = "continuous",
        label = "Continuous Loop",
        description = "Calmly repeats the active mantra automatically",
    ),
    ON_TAP(
        storageKey = "on_tap",
        label = "On Every Bead",
        description = "Speaks the mantra once each time you tap a bead",
    );

    companion object {
        fun fromKey(key: String?): MantraVoiceMode =
            entries.firstOrNull { it.storageKey == key } ?: CONTINUOUS
    }
}

data class MantraVoiceState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val isVoiceLoopActive: Boolean = false,
    val voiceEnabled: Boolean = true,
    val mode: MantraVoiceMode = MantraVoiceMode.CONTINUOUS,
    val usingIndianScriptVoice: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Offline spoken mantra engine using Android TextToSpeech tuned to a calm,
 * devotional meditative cadence. Automatically prefers Hindi/Sanskrit (Devanagari)
 * voices when installed, with graceful phonetic transliteration fallback so EVERY
 * mantra (including custom user mantras) is clearly spoken with zero bugs or dead links.
 */
class MantraVoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var useDevanagari = false

    private val _state = MutableStateFlow(MantraVoiceState())
    val state: StateFlow<MantraVoiceState> = _state.asStateFlow()

    private val utteranceCounter = AtomicLong(0L)
    private var activeMantraTextDevanagari: String = "ॐ नमः शिवाय"
    private var activeMantraTextPhonetic: String = "Om Namah Shivaaya"
    private var loopDelayJob: Job? = null

    init {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    configureBestLocale()
                    attachListener()
                    isInitialized = true
                    _state.value = _state.value.copy(
                        isReady = true,
                        usingIndianScriptVoice = useDevanagari,
                        errorMessage = null,
                    )
                    // If user tapped play while TTS was warming up, start immediately
                    if (_state.value.isVoiceLoopActive && _state.value.voiceEnabled) {
                        speakCurrentMantra(flush = true)
                    }
                } else {
                    _state.value = _state.value.copy(
                        isReady = false,
                        errorMessage = "Voice engine unavailable on this device",
                    )
                }
            }
        }.onFailure {
            _state.value = _state.value.copy(
                isReady = false,
                errorMessage = "Voice engine unavailable on this device",
            )
        }
    }

    private fun configureBestLocale() {
        val engine = tts ?: return
        val candidates = listOf(
            Locale("sa", "IN") to true,
            Locale("hi", "IN") to true,
            Locale("en", "IN") to false,
            Locale.US to false,
            Locale.getDefault() to false,
        )

        for ((locale, isIndic) in candidates) {
            val result = runCatching { engine.setLanguage(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                useDevanagari = isIndic
                break
            }
        }

        // Serene, deep meditative temple chanting cadence
        engine.setSpeechRate(0.72f)
        engine.setPitch(0.84f)
    }

    private fun attachListener() {
        val engine = tts ?: return
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                scope.launch {
                    _state.value = _state.value.copy(isSpeaking = true)
                }
            }

            override fun onDone(utteranceId: String?) {
                scope.launch {
                    _state.value = _state.value.copy(isSpeaking = false)
                    val s = _state.value
                    if (s.isVoiceLoopActive && s.voiceEnabled && s.mode == MantraVoiceMode.CONTINUOUS) {
                        scheduleNextLoopChant()
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                scope.launch {
                    _state.value = _state.value.copy(isSpeaking = false)
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                scope.launch {
                    _state.value = _state.value.copy(isSpeaking = false)
                }
            }
        })
    }

    private fun scheduleNextLoopChant() {
        loopDelayJob?.cancel()
        loopDelayJob = scope.launch {
            delay(1750L) // Calm breathing pause between mantra repetitions
            val s = _state.value
            if (s.isVoiceLoopActive && s.voiceEnabled && s.mode == MantraVoiceMode.CONTINUOUS) {
                speakCurrentMantra(flush = true)
            }
        }
    }

    fun updateActiveMantra(devanagari: String, transliteration: String, title: String) {
        val newDev = devanagari.replace("\n", ", ").trim()
        val newPhonetic = normalizePhonetic(transliteration.ifBlank { title })
        val changed = newDev != activeMantraTextDevanagari || newPhonetic != activeMantraTextPhonetic
        activeMantraTextDevanagari = newDev
        activeMantraTextPhonetic = newPhonetic

        if (changed && _state.value.isVoiceLoopActive && _state.value.voiceEnabled &&
            _state.value.mode == MantraVoiceMode.CONTINUOUS
        ) {
            loopDelayJob?.cancel()
            speakCurrentMantra(flush = true)
        }
    }

    fun restorePreferences(voiceEnabled: Boolean, mode: MantraVoiceMode) {
        _state.value = _state.value.copy(
            voiceEnabled = voiceEnabled,
            mode = mode,
        )
    }

    fun setVoiceEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(voiceEnabled = enabled)
        if (!enabled) {
            stopSpeakingOnly()
        } else if (_state.value.isVoiceLoopActive && _state.value.mode == MantraVoiceMode.CONTINUOUS) {
            speakCurrentMantra(flush = true)
        }
    }

    fun setMode(mode: MantraVoiceMode) {
        _state.value = _state.value.copy(mode = mode)
        loopDelayJob?.cancel()
        if (mode == MantraVoiceMode.CONTINUOUS && _state.value.isVoiceLoopActive && _state.value.voiceEnabled) {
            speakCurrentMantra(flush = true)
        } else if (mode == MantraVoiceMode.ON_TAP) {
            stopSpeakingOnly()
        }
    }

    fun syncPlaybackWithAmbient(isAmbientPlaying: Boolean) {
        _state.value = _state.value.copy(isVoiceLoopActive = isAmbientPlaying)
        loopDelayJob?.cancel()
        if (isAmbientPlaying && _state.value.voiceEnabled && _state.value.mode == MantraVoiceMode.CONTINUOUS) {
            speakCurrentMantra(flush = true)
        } else if (!isAmbientPlaying) {
            stopSpeakingOnly()
        }
    }

    fun speakOnceForBeadTap() {
        val s = _state.value
        if (!s.voiceEnabled || s.mode != MantraVoiceMode.ON_TAP) return
        speakCurrentMantra(flush = true)
    }

    fun previewCurrentMantra() {
        if (!_state.value.voiceEnabled) {
            _state.value = _state.value.copy(voiceEnabled = true)
        }
        speakCurrentMantra(flush = true)
    }

    fun stopSpeakingOnly() {
        loopDelayJob?.cancel()
        runCatching { tts?.stop() }
        _state.value = _state.value.copy(isSpeaking = false)
    }

    private fun speakCurrentMantra(flush: Boolean) {
        val engine = tts ?: return
        if (!isInitialized) return
        val text = if (useDevanagari && activeMantraTextDevanagari.isNotBlank()) {
            activeMantraTextDevanagari
        } else {
            activeMantraTextPhonetic
        }.trim()
        if (text.isBlank()) return

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.92f)
        }
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val id = "mantra_${utteranceCounter.incrementAndGet()}"
        runCatching { engine.speak(text, queueMode, params, id) }
    }

    fun release() {
        loopDelayJob?.cancel()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isInitialized = false
        _state.value = _state.value.copy(isSpeaking = false, isVoiceLoopActive = false)
    }

    /**
     * Converts academic IAST Sanskrit diacritics into warm, natural English phonetic
     * pronunciation so TTS engines without Hindi voices still pronounce mantras clearly.
     */
    private fun normalizePhonetic(raw: String): String {
        return raw
            .replace("\n", ", ")
            .replace("Oṁ", "Om")
            .replace("oṁ", "om")
            .replace("ṁ", "m")
            .replace("ṃ", "m")
            .replace("ḥ", "h")
            .replace("Ś", "Sh")
            .replace("ś", "sh")
            .replace("Ṣ", "Sh")
            .replace("ṣ", "sh")
            .replace("ā", "aa")
            .replace("ī", "ee")
            .replace("ū", "oo")
            .replace("ṛ", "ri")
            .replace("ṇ", "n")
            .replace("ṅ", "n")
            .replace("ñ", "n")
            .replace("ṭ", "t")
            .replace("ḍ", "d")
            .replace("Śivāya", "Shivaaya")
            .replace("(A–U–M)", "")
            .replace("  ", " ")
            .trim()
    }
}
