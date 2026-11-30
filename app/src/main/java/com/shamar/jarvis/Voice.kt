package com.shamar.jarvis

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale

/**
 * Speaks replies. First choice is Gemini's natural voice (supports Sinhala and Tamil).
 * If that fails or "phone voice" is chosen, the phone's own text-to-speech is used.
 * All methods must be called on the main thread.
 */
class Voice(private val ctx: Context) {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var player: MediaPlayer? = null
    private var token = 0

    fun init() {
        tts = TextToSpeech(ctx) { status -> ttsReady = status == TextToSpeech.SUCCESS }
    }

    /** [done] is called with false when no voice could speak the text. */
    fun speak(text: String, lang: String, done: (Boolean) -> Unit) {
        stopPlayback()
        token++
        val my = token
        val key = Prefs.apiKey.trim()
        if (Prefs.phoneVoice || key.isEmpty()) {
            phone(text, lang, my, done)
            return
        }
        Thread {
            val file: File? = try {
                val wav = Gemini.speech(key, text.take(1500))
                val f = File(ctx.cacheDir, "reply_$my.wav")
                f.writeBytes(wav)
                f
            } catch (e: Exception) {
                null
            }
            main.post {
                if (my != token) {
                    file?.delete()
                } else if (file != null) {
                    play(file, my, text, lang, done)
                } else {
                    phone(text, lang, my, done)
                }
            }
        }.start()
    }

    private fun play(file: File, my: Int, text: String, lang: String, done: (Boolean) -> Unit) {
        val mp = MediaPlayer()
        player = mp
        fun finish(ok: Boolean) {
            try { mp.release() } catch (e: Exception) { }
            if (player === mp) player = null
            file.delete()
            if (my == token) done(ok)
        }
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { p ->
                try { p.playbackParams = p.playbackParams.setSpeed(Prefs.speed) } catch (e: Exception) { }
                p.start()
            }
            mp.setOnCompletionListener { finish(true) }
            mp.setOnErrorListener { _, _, _ ->
                // Could not play the file: fall back to the phone's voice.
                try { mp.release() } catch (e: Exception) { }
                if (player === mp) player = null
                file.delete()
                if (my == token) phone(text, lang, my, done)
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            try { mp.release() } catch (x: Exception) { }
            if (player === mp) player = null
            file.delete()
            if (my == token) phone(text, lang, my, done)
        }
    }

    private fun phone(text: String, lang: String, my: Int, done: (Boolean) -> Unit) {
        val t = tts
        if (t == null || !ttsReady) { done(false); return }
        val loc = when (lang) {
            "si" -> Locale("si", "LK")
            "ta" -> Locale("ta", "IN")
            else -> Locale.US
        }
        val r = t.setLanguage(loc)
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            done(false)
            return
        }
        t.setSpeechRate(Prefs.speed)
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { main.post { if (my == token) done(true) } }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { main.post { if (my == token) done(true) } }
        })
        t.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, "u$my")
    }

    private fun stopPlayback() {
        player?.let {
            try { it.stop() } catch (e: Exception) { }
            try { it.release() } catch (e: Exception) { }
        }
        player = null
        try { tts?.stop() } catch (e: Exception) { }
    }

    fun stop() {
        token++
        stopPlayback()
    }
}
