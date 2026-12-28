package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pre-synthesizes and caches a warm brass temple bell chime PCM buffer once in memory
 * so completing a mala fires instantaneously with zero CPU spike.
 */
class BellAudioSynthesizer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    private var cachedPcm: ShortArray? = null

    private fun getOrCreatePcm(): ShortArray {
        cachedPcm?.let { return it }
        synchronized(this) {
            cachedPcm?.let { return it }
            val durationSeconds = 1.9
            val totalSamples = (sampleRate * durationSeconds).toInt()
            val pcm = ShortArray(totalSamples)

            val partials = arrayOf(
                432.0 to 0.55,
                864.0 to 0.22,
                1298.0 to 0.14,
                1740.0 to 0.09,
            )
            val decays = doubleArrayOf(2.1, 3.2, 4.4, 5.8)

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val attack = if (t < 0.006) t / 0.006 else 1.0
                var sample = 0.0
                for (p in partials.indices) {
                    val (freq, amp) = partials[p]
                    sample += amp * exp(-decays[p] * t) * sin(2.0 * PI * freq * t)
                }
                pcm[i] = (sample * attack * 0.65 * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            cachedPcm = pcm
            return pcm
        }
    }

    fun playTempleBell() {
        scope.launch {
            runCatching {
                val pcm = getOrCreatePcm()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay(2050)
                track.stop()
                track.release()
            }
        }
    }
}
