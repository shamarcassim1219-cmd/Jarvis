package com.shamar.jarvis

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.ArrayDeque
import kotlin.math.sqrt

/**
 * Records one spoken phrase from the microphone (16 kHz mono) and stops by itself
 * when the person stops talking. The audio goes to Gemini, which understands
 * Sinhala, Tamil and English far better than the phone's built-in recognizer.
 */
object Recorder {
    const val OK = 0
    const val SILENCE = 1
    const val ERROR = 2
    const val CANCELLED = 3

    class Rec(val wav: ByteArray?, val status: Int)

    private const val RATE = 16000
    private const val FRAME = RATE / 20          // 50 ms
    private const val WAIT_FRAMES = 8 * 20       // give up after 8 s of silence
    private const val MAX_SPEECH_FRAMES = 25 * 20
    private const val END_SILENCE_FRAMES = 24    // 1.2 s of quiet ends the phrase
    private const val PRE_ROLL = 8

    @SuppressLint("MissingPermission")
    fun capture(alive: () -> Boolean): Rec {
        val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return Rec(null, ERROR)
        val rec = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                maxOf(min, RATE)
            )
        } catch (e: Exception) {
            return Rec(null, ERROR)
        }
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            return Rec(null, ERROR)
        }

        val pcm = ByteArrayOutputStream()
        val pre = ArrayDeque<ShortArray>()
        val buf = ShortArray(FRAME)
        var noise = 120.0
        var frames = 0
        var speech = false
        var loud = 0
        var quiet = 0
        var speechFrames = 0
        var voiced = 0

        try {
            rec.startRecording()
            while (alive()) {
                val n = rec.read(buf, 0, buf.size)
                if (n <= 0) return Rec(null, ERROR)
                frames++
                var sum = 0.0
                for (i in 0 until n) sum += buf[i].toDouble() * buf[i].toDouble()
                val rms = sqrt(sum / n)
                val thr = (noise * 3.0).coerceIn(450.0, 3000.0)
                val copy = buf.copyOf(n)

                if (!speech) {
                    pre.addLast(copy)
                    if (pre.size > PRE_ROLL) pre.removeFirst()
                    if (rms > thr) loud++ else {
                        loud = 0
                        noise = noise * 0.95 + rms * 0.05
                    }
                    if (loud >= 2) {
                        speech = true
                        for (p in pre) put(pcm, p)
                        pre.clear()
                    } else if (frames >= WAIT_FRAMES) {
                        return Rec(null, SILENCE)
                    }
                } else {
                    put(pcm, copy)
                    speechFrames++
                    if (rms > thr * 0.7) {
                        quiet = 0
                        voiced++
                    } else {
                        quiet++
                    }
                    if (quiet >= END_SILENCE_FRAMES || speechFrames >= MAX_SPEECH_FRAMES) break
                }
            }
        } catch (e: Exception) {
            return Rec(null, ERROR)
        } finally {
            try { rec.stop() } catch (e: Exception) { }
            rec.release()
        }

        if (!alive()) return Rec(null, CANCELLED)
        if (voiced < 5) return Rec(null, SILENCE)
        return Rec(wav(pcm.toByteArray()), OK)
    }

    private fun put(out: ByteArrayOutputStream, s: ShortArray) {
        for (v in s) {
            val x = v.toInt()
            out.write(x and 0xFF)
            out.write((x shr 8) and 0xFF)
        }
    }

    private fun wav(pcm: ByteArray): ByteArray {
        val n = pcm.size
        val b = ByteBuffer.allocate(44 + n).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray())
        b.putInt(36 + n)
        b.put("WAVE".toByteArray())
        b.put("fmt ".toByteArray())
        b.putInt(16)
        b.putShort(1)            // PCM
        b.putShort(1)            // mono
        b.putInt(RATE)
        b.putInt(RATE * 2)
        b.putShort(2)
        b.putShort(16)
        b.put("data".toByteArray())
        b.putInt(n)
        b.put(pcm)
        return b.array()
    }
}
