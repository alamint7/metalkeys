package com.ghosttypewriter

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates crisp, realistic vintage typewriter click/clack and carriage-return bell
 * sounds completely in code (no external MP3 files required).
 */
object TypewriterSound {

    private const val SAMPLE_RATE = 22050
    private var clickSamples: ShortArray? = null
    private var returnBellSamples: ShortArray? = null

    fun playClick() {
        val pcm = clickSamples ?: buildClick().also { clickSamples = it }
        playPcm(pcm)
    }

    fun playBell() {
        val pcm = returnBellSamples ?: buildBell().also { returnBellSamples = it }
        playPcm(pcm)
    }

    private fun buildClick(): ShortArray {
        val length = (SAMPLE_RATE * 0.045).toInt()
        val data = ShortArray(length)
        val rng = Random(42)
        for (i in 0 until length) {
            val t = i.toDouble() / SAMPLE_RATE
            val snap = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 240.0)
            val thud = sin(2.0 * Math.PI * 190.0 * t) * exp(-t * 95.0)
            val metal = sin(2.0 * Math.PI * 2400.0 * t) * exp(-t * 320.0)
            val value = (snap * 0.55 + thud * 0.45 + metal * 0.25).coerceIn(-1.0, 1.0)
            data[i] = (value * Short.MAX_VALUE * 0.65).toInt().toShort()
        }
        return data
    }

    private fun buildBell(): ShortArray {
        val length = (SAMPLE_RATE * 0.28).toInt()
        val data = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toDouble() / SAMPLE_RATE
            val ring = (sin(2.0 * Math.PI * 1850.0 * t) * 0.6 +
                        sin(2.0 * Math.PI * 3710.0 * t) * 0.25) * exp(-t * 14.0)
            val value = ring.coerceIn(-1.0, 1.0)
            data[i] = (value * Short.MAX_VALUE * 0.45).toInt().toShort()
        }
        return data
    }

    private fun playPcm(pcm: ShortArray) {
        Thread {
            try {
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
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((pcm.size * 1000L / SAMPLE_RATE) + 40L)
                track.release()
            } catch (_: Exception) {
            }
        }.start()
    }
}
