package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Process
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

enum class AmbientTrack(
    val storageKey: String,
    val title: String,
    val subtitle: String,
    val devanagari: String,
) {
    OM_NAMAH_SHIVAYA(
        storageKey = "om_namah_shivaya",
        title = "Om Namah Shivaya",
        subtitle = "Raga tanpura & 5-syllable sacred drone",
        devanagari = "ॐ नमः शिवाय",
    ),
    SACRED_OM(
        storageKey = "sacred_om",
        title = "Sacred Om (432 Hz)",
        subtitle = "Deep A–U–M vocal resonance",
        devanagari = "ॐ",
    ),
    GAYATRI_DAWN(
        storageKey = "gayatri_dawn",
        title = "Gayatri Dawn",
        subtitle = "Warm morning bansuri & sunlit drone",
        devanagari = "ॐ भूर्भुवः स्वः",
    ),
    HARE_KRISHNA_PEACE(
        storageKey = "hare_krishna_peace",
        title = "Krishna Vrindavan",
        subtitle = "Devotional Yaman pad & soft shimmer",
        devanagari = "हरे कृष्ण",
    ),
    GANGA_BREEZE(
        storageKey = "ganga_breeze",
        title = "Ganga Dusk & Bells",
        subtitle = "Flowing river mist & distant temple chime",
        devanagari = "गंगा",
    );

    companion object {
        fun fromKey(key: String?): AmbientTrack =
            entries.firstOrNull { it.storageKey == key } ?: OM_NAMAH_SHIVAYA

        fun forMantra(title: String, deity: String): AmbientTrack {
            val t = title.lowercase()
            val d = deity.lowercase()
            return when {
                t.contains("shiv") || t.contains("mrityunjaya") || d.contains("shiva") -> OM_NAMAH_SHIVAYA
                t.contains("gayatri") -> GAYATRI_DAWN
                t.contains("krishna") || t.contains("vasudeva") || t.contains("narayana") || d.contains("vishnu") -> HARE_KRISHNA_PEACE
                t == "pranava — om" || t == "om" -> SACRED_OM
                d.contains("devi") || d.contains("peace") -> GANGA_BREEZE
                else -> OM_NAMAH_SHIVAYA
            }
        }
    }
}

data class AmbientAudioState(
    val isPlaying: Boolean = false,
    val selectedTrack: AmbientTrack = AmbientTrack.OM_NAMAH_SHIVAYA,
    val volume: Float = 0.65f,
)

/**
 * Zero-allocation, dedicated audio-thread streaming synthesizer producing serene,
 * offline Hindu spiritual soundscapes (tanpura drones, formant chanting swells,
 * soft bansuri harmonics, flowing river noise, and distant brass bells).
 */
class SpiritualAudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _state = MutableStateFlow(AmbientAudioState())
    val state: StateFlow<AmbientAudioState> = _state.asStateFlow()

    @Volatile private var running = false
    @Volatile private var targetPlaying = false
    @Volatile private var currentTrack = AmbientTrack.OM_NAMAH_SHIVAYA
    @Volatile private var targetVolume = 0.65f
    private var workerThread: Thread? = null
    private var focusRequest: AudioFocusRequest? = null

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                targetPlaying = false
                _state.value = _state.value.copy(isPlaying = false)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // Smoothly duck handled cleanly without destroying stream
            }
            AudioManager.AUDIOFOCUS_GAIN -> Unit
        }
    }

    fun selectTrack(track: AmbientTrack, autoPlay: Boolean = true) {
        currentTrack = track
        _state.value = _state.value.copy(selectedTrack = track)
        if (autoPlay && !_state.value.isPlaying) {
            setPlaying(true)
        }
    }

    fun togglePlayPause() {
        setPlaying(!_state.value.isPlaying)
    }

    fun setPlaying(play: Boolean) {
        if (play) {
            if (!requestFocus()) return
            targetPlaying = true
            _state.value = _state.value.copy(isPlaying = true)
            ensureThreadStarted()
        } else {
            targetPlaying = false
            _state.value = _state.value.copy(isPlaying = false)
            abandonFocus()
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        targetVolume = clamped
        _state.value = _state.value.copy(volume = clamped)
    }

    fun restorePreferences(track: AmbientTrack, volume: Float) {
        currentTrack = track
        targetVolume = volume.coerceIn(0f, 1f)
        _state.value = _state.value.copy(
            selectedTrack = track,
            volume = targetVolume,
        )
    }

    fun release() {
        targetPlaying = false
        running = false
        abandonFocus()
        workerThread?.interrupt()
        workerThread = null
        _state.value = _state.value.copy(isPlaying = false)
    }

    private fun requestFocus(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { focusRequest = it }
            audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
    }

    @Synchronized
    private fun ensureThreadStarted() {
        if (running && workerThread?.isAlive == true) return
        running = true
        workerThread = Thread(::audioLoop, "JapmalaAmbientAudio").apply {
            isDaemon = true
            start()
        }
    }

    private fun audioLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)
        val chunkSize = 1024
        val pcmBuffer = ShortArray(chunkSize)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf * 2)
                .build()
        }.getOrNull() ?: run {
            running = false
            return
        }

        // Phase accumulators (primitives only -> zero GC in audio loop)
        var ph1 = 0.0
        var ph2 = 0.0
        var ph3 = 0.0
        var ph4 = 0.0
        var ph5 = 0.0
        var phBell1 = 0.0
        var phBell2 = 0.0
        var phSub = 0.0
        var melodyTime = 0.0
        var smoothGain = 0.0
        var smoothVol = targetVolume.toDouble()
        var activeTrack = currentTrack
        var noiseSeed = 123456789L
        var brownState = 0.0
        var lpState = 0.0
        var lpState2 = 0.0
        var bellAge = 10.0

        val twoPi = 2.0 * PI
        val invSr = 1.0 / sampleRate

        // Musical scales (432 Hz reference Sa)
        // Shivaya (Deep D3 ~144 Hz / Raga Bhairavi-inspired calm chant cadence)
        val shivaNotes = doubleArrayOf(144.0, 144.0, 162.0, 152.0, 192.0, 144.0)
        val shivaDurs = doubleArrayOf(1.8, 0.7, 0.7, 1.0, 1.1, 1.8) // 7.1s cycle

        // Gayatri Dawn (Warm G3 / Raga Yaman sunlit fifths)
        val gayatriNotes = doubleArrayOf(192.0, 216.0, 240.0, 288.0, 256.0, 216.0, 192.0)
        val gayatriDurs = doubleArrayOf(1.8, 1.4, 1.6, 2.2, 1.6, 1.4, 2.4)

        // Krishna Vrindavan (Sweet C4 / pentatonic Bhupali glow)
        val krishnaNotes = doubleArrayOf(216.0, 243.0, 272.0, 324.0, 364.0, 324.0, 272.0, 243.0)
        val krishnaDurs = doubleArrayOf(1.4, 1.1, 1.1, 1.6, 1.8, 1.2, 1.2, 1.8)

        try {
            track.play()
            while (running) {
                val wantPlay = targetPlaying
                val selected = currentTrack
                if (selected != activeTrack && smoothGain < 0.015) {
                    activeTrack = selected
                    melodyTime = 0.0
                    bellAge = 0.0
                }
                val gainGoal = if (wantPlay && selected == activeTrack) 1.0 else 0.0
                val volGoal = targetVolume.toDouble()

                // If completely paused and faded out, sleep cheaply without burning CPU!
                if (!wantPlay && smoothGain < 0.0005) {
                    Thread.sleep(60L)
                    continue
                }

                for (i in 0 until chunkSize) {
                    smoothGain += (gainGoal - smoothGain) * 0.0012
                    smoothVol += (volGoal - smoothVol) * 0.002
                    melodyTime += invSr
                    bellAge += invSr

                    var sample = 0.0

                    when (activeTrack) {
                        AmbientTrack.OM_NAMAH_SHIVAYA -> {
                            // Deep tanpura drone: Sa (144 Hz), low Sa (72 Hz), Pa (216 Hz)
                            val root = 144.0
                            val fifth = 216.0
                            val lowSa = 72.0
                            val plucker = 0.72 + 0.28 * sin(twoPi * 0.14 * melodyTime)
                            val shimmer = 0.65 + 0.35 * sin(twoPi * 0.09 * melodyTime + 1.2)

                            phSub += twoPi * lowSa * invSr
                            ph1 += twoPi * root * invSr
                            ph2 += twoPi * (root * 2.0) * invSr
                            ph3 += twoPi * fifth * invSr
                            if (phSub > twoPi) phSub -= twoPi
                            if (ph1 > twoPi) ph1 -= twoPi
                            if (ph2 > twoPi) ph2 -= twoPi
                            if (ph3 > twoPi) ph3 -= twoPi

                            val drone = 0.32 * sin(phSub) +
                                0.22 * sin(ph1) * plucker +
                                0.08 * sin(ph2) * shimmer +
                                0.16 * sin(ph3) * (0.75 + 0.25 * cos(twoPi * 0.11 * melodyTime))

                            // Soft 6-beat chant vocal-formant contour echoing "Om Na-mah Shi-vaa-ya"
                            val cycleLen = 7.1
                            val pos = melodyTime % cycleLen
                            var acc = 0.0
                            var noteFreq = 144.0
                            var noteLocal = 0.0
                            var noteDur = 1.8
                            for (n in shivaNotes.indices) {
                                val d = shivaDurs[n]
                                if (pos < acc + d) {
                                    noteFreq = shivaNotes[n]
                                    noteLocal = pos - acc
                                    noteDur = d
                                    break
                                }
                                acc += d
                            }
                            val env = sin(PI * (noteLocal / noteDur).coerceIn(0.0, 1.0))
                            val vib = 1.0 + 0.004 * sin(twoPi * 4.8 * melodyTime)
                            ph4 += twoPi * (noteFreq * vib) * invSr
                            ph5 += twoPi * (noteFreq * 2.0 * vib) * invSr
                            if (ph4 > twoPi) ph4 -= twoPi
                            if (ph5 > twoPi) ph5 -= twoPi

                            // Warm vocal low-pass smoothed formant swell
                            val rawVoice = (0.68 * sin(ph4) + 0.22 * sin(ph5) + 0.10 * sin(ph4 * 3.0)) * env * env
                            lpState += (rawVoice - lpState) * 0.18
                            val chantVoice = lpState * 0.36

                            // Occasional distant soft temple bell every 14.2 seconds
                            if (bellAge > 14.2) bellAge = 0.0
                            val bellEnv = if (bellAge < 3.5) exp(-bellAge * 1.45) else 0.0
                            phBell1 += twoPi * 432.0 * invSr
                            phBell2 += twoPi * 864.0 * invSr
                            if (phBell1 > twoPi) phBell1 -= twoPi
                            if (phBell2 > twoPi) phBell2 -= twoPi
                            val bell = bellEnv * (0.09 * sin(phBell1) + 0.03 * sin(phBell2))

                            sample = drone + chantVoice + bell
                        }

                        AmbientTrack.SACRED_OM -> {
                            // Deep breathing A-U-M harmonic choir at 432 Hz (108 Hz base)
                            val base = 108.0
                            val breath = 0.5 + 0.5 * sin(twoPi * 0.09 * melodyTime - PI / 2.0) // ~11s inhale/exhale cycle
                            val env = 0.38 + 0.62 * breath * breath

                            phSub += twoPi * (base * 0.5) * invSr
                            ph1 += twoPi * base * invSr
                            ph2 += twoPi * (base * 2.0) * invSr
                            ph3 += twoPi * (base * 1.5) * invSr // Sacred fifth
                            ph4 += twoPi * (base * 3.0) * invSr
                            ph5 += twoPi * (base * 4.0) * invSr
                            if (phSub > twoPi) phSub -= twoPi
                            if (ph1 > twoPi) ph1 -= twoPi
                            if (ph2 > twoPi) ph2 -= twoPi
                            if (ph3 > twoPi) ph3 -= twoPi
                            if (ph4 > twoPi) ph4 -= twoPi
                            if (ph5 > twoPi) ph5 -= twoPi

                            // Crossfade Aaa (richer upper harmonics) -> Ooo (warm mid) -> Mmm (pure hum)
                            val openWeight = breath
                            val humWeight = 1.0 - breath
                            sample = env * (
                                0.34 * sin(phSub) +
                                    0.32 * sin(ph1) +
                                    0.18 * sin(ph3) * (0.65 + 0.35 * openWeight) +
                                    0.14 * sin(ph2) * (0.4 + 0.6 * openWeight) +
                                    0.07 * sin(ph4) * openWeight +
                                    0.04 * sin(ph5) * openWeight * openWeight +
                                    0.06 * sin(ph1) * humWeight
                                )
                        }

                        AmbientTrack.GAYATRI_DAWN -> {
                            val droneBase = 192.0
                            phSub += twoPi * (droneBase * 0.5) * invSr
                            ph1 += twoPi * droneBase * invSr
                            ph2 += twoPi * (droneBase * 1.5) * invSr
                            if (phSub > twoPi) phSub -= twoPi
                            if (ph1 > twoPi) ph1 -= twoPi
                            if (ph2 > twoPi) ph2 -= twoPi

                            val drone = 0.24 * sin(phSub) + 0.16 * sin(ph1) + 0.12 * sin(ph2)

                            val cycleLen = 12.4
                            val pos = melodyTime % cycleLen
                            var acc = 0.0
                            var freq = 192.0
                            var local = 0.0
                            var dur = 1.8
                            for (n in gayatriNotes.indices) {
                                val d = gayatriDurs[n]
                                if (pos < acc + d) {
                                    freq = gayatriNotes[n]
                                    local = pos - acc
                                    dur = d
                                    break
                                }
                                acc += d
                            }
                            val env = sin(PI * (local / dur).coerceIn(0.0, 1.0))
                            val breathVib = 1.0 + 0.005 * sin(twoPi * 5.2 * melodyTime)
                            ph3 += twoPi * (freq * 2.0 * breathVib) * invSr // Bansuri octave
                            ph4 += twoPi * (freq * 4.0 * breathVib) * invSr
                            if (ph3 > twoPi) ph3 -= twoPi
                            if (ph4 > twoPi) ph4 -= twoPi

                            // Breathy soft flute swell
                            noiseSeed = noiseSeed * 1664525L + 1013904223L
                            val white = ((noiseSeed ushr 16) and 0xFFFFL) / 32768.0 - 1.0
                            val flute = (0.78 * sin(ph3) + 0.12 * sin(ph4) + 0.035 * white) * env
                            lpState += (flute - lpState) * 0.22

                            // Gentle dawn chime every 12.4s
                            if (bellAge > 12.4) bellAge = 0.0
                            val bellEnv = if (bellAge < 3.0) exp(-bellAge * 1.6) else 0.0
                            phBell1 += twoPi * 576.0 * invSr
                            if (phBell1 > twoPi) phBell1 -= twoPi
                            val chime = bellEnv * 0.07 * sin(phBell1)

                            sample = drone + lpState * 0.30 + chime
                        }

                        AmbientTrack.HARE_KRISHNA_PEACE -> {
                            val sa = 216.0
                            phSub += twoPi * (sa * 0.5) * invSr
                            ph1 += twoPi * sa * invSr
                            ph2 += twoPi * (sa * 1.5) * invSr
                            if (phSub > twoPi) phSub -= twoPi
                            if (ph1 > twoPi) ph1 -= twoPi
                            if (ph2 > twoPi) ph2 -= twoPi
                            val pad = 0.22 * sin(phSub) + 0.14 * sin(ph1) + 0.12 * sin(ph2)

                            val cycleLen = 11.2
                            val pos = melodyTime % cycleLen
                            var acc = 0.0
                            var freq = 216.0
                            var local = 0.0
                            var dur = 1.4
                            for (n in krishnaNotes.indices) {
                                val d = krishnaDurs[n]
                                if (pos < acc + d) {
                                    freq = krishnaNotes[n]
                                    local = pos - acc
                                    dur = d
                                    break
                                }
                                acc += d
                            }
                            val env = sin(PI * (local / dur).coerceIn(0.0, 1.0))
                            ph3 += twoPi * freq * invSr
                            ph4 += twoPi * (freq * 1.25) * invSr // Warm gentle major third pad
                            if (ph3 > twoPi) ph3 -= twoPi
                            if (ph4 > twoPi) ph4 -= twoPi
                            val mel = (0.72 * sin(ph3) + 0.22 * sin(ph4)) * env
                            lpState += (mel - lpState) * 0.16

                            // Gentle heartbeat-slow temple pulse
                            val pulsePhase = melodyTime % 2.8
                            val softPulse = exp(-pulsePhase * 4.5) * sin(twoPi * 108.0 * pulsePhase) * 0.09

                            sample = pad + lpState * 0.34 + softPulse
                        }

                        AmbientTrack.GANGA_BREEZE -> {
                            // Flowing river water: gently filtered dual-stage brown noise
                            noiseSeed = noiseSeed * 1664525L + 1013904223L
                            val white = ((noiseSeed ushr 16) and 0xFFFFL) / 32768.0 - 1.0
                            brownState = (brownState + 0.025 * white) / 1.025
                            lpState += (brownState - lpState) * 0.06
                            lpState2 += (lpState - lpState2) * 0.04
                            val swell = 0.72 + 0.28 * sin(twoPi * 0.12 * melodyTime)
                            val river = (lpState * 2.1 + lpState2 * 1.4) * swell

                            // Very subtle distant evening tanpura fifth
                            ph1 += twoPi * 144.0 * invSr
                            ph2 += twoPi * 216.0 * invSr
                            if (ph1 > twoPi) ph1 -= twoPi
                            if (ph2 > twoPi) ph2 -= twoPi
                            val hum = (0.09 * sin(ph1) + 0.06 * sin(ph2)) * (0.6 + 0.4 * sin(twoPi * 0.07 * melodyTime))

                            // Soft temple bell echoing across water every 9.5s
                            if (bellAge > 9.5) bellAge = 0.0
                            val bEnv = if (bellAge < 4.0) exp(-bellAge * 1.15) else 0.0
                            phBell1 += twoPi * 432.0 * invSr
                            phBell2 += twoPi * 648.0 * invSr
                            if (phBell1 > twoPi) phBell1 -= twoPi
                            if (phBell2 > twoPi) phBell2 -= twoPi
                            val bell = bEnv * (0.14 * sin(phBell1) + 0.05 * sin(phBell2))

                            sample = river + hum + bell
                        }
                    }

                    val out = (sample * smoothGain * smoothVol * 0.58 * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcmBuffer[i] = out.toShort()
                }

                track.write(pcmBuffer, 0, chunkSize)
            }
        } catch (_: InterruptedException) {
            // Normal shutdown
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
            running = false
        }
    }
}
