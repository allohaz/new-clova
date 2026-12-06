package com.vocab.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

object Sfx {
    private const val RATE = 22050

    private fun synth(notes: List<Pair<Double, Int>>): ShortArray {
        val total = notes.sumOf { it.second } * RATE / 1000
        val out = ShortArray(total)
        var pos = 0
        for ((f, ms) in notes) {
            val n = ms * RATE / 1000
            for (i in 0 until n) {
                val t = i.toDouble() / RATE
                val env = minOf(1.0, i / 200.0) * minOf(1.0, (n - i) / (RATE * 0.04))
                val v = (sin(2 * PI * f * t) + 0.3 * sin(4 * PI * f * t)) * env * 0.35
                if (pos + i < out.size) out[pos + i] = (v * Short.MAX_VALUE).toInt().toShort()
            }
            pos += n
        }
        return out
    }

    private val good by lazy { synth(listOf(523.25 to 80, 659.25 to 80, 783.99 to 160)) }
    private val bad by lazy { synth(listOf(277.18 to 110, 207.65 to 200)) }
    private val done by lazy { synth(listOf(523.25 to 100, 659.25 to 100, 783.99 to 100, 1046.5 to 320)) }
    private val tap by lazy { synth(listOf(880.0 to 35)) }

    private fun play(data: ShortArray) {
        if (!Store.sound) return
        Thread {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(data, 0, data.size)
                track.play()
                Thread.sleep(data.size * 1000L / RATE + 80)
                track.release()
            } catch (e: Exception) {
            }
        }.start()
    }

    fun correct() = play(good)
    fun wrong() = play(bad)
    fun finish() = play(done)
    fun tap() = play(tap)
}
