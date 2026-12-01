package com.shamar.jarvis

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class Voice(private val ctx: Context) {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var rec: SpeechRecognizer? = null

    private fun locale(): Locale = if (Prefs.lang == "si") Locale("si", "LK") else Locale.US
    private fun tag(): String = if (Prefs.lang == "si") "si-LK" else "en-US"

    fun init() {
        tts = TextToSpeech(ctx) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) tts?.setLanguage(locale())
        }
    }

    fun speak(text: String, done: () -> Unit) {
        main.post {
            val t = tts
            if (t == null || !ttsReady) { done(); return@post }
            t.setLanguage(locale())
            t.setSpeechRate(Prefs.speed)
            t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { main.post { done() } }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { main.post { done() } }
            })
            t.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, "u" + System.nanoTime())
        }
    }

    fun listen(onPartial: (String) -> Unit, onResult: (String) -> Unit, onFail: (Int) -> Unit) {
        main.post {
            killRecognizer()
            if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { onFail(-1); return@post }
            val r = SpeechRecognizer.createSpeechRecognizer(ctx)
            rec = r
            r.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
                override fun onError(error: Int) { onFail(error) }
                override fun onResults(results: Bundle?) {
                    val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                    onResult(t)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                    if (t.isNotEmpty()) onPartial(t)
                }
            })
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag())
            i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            r.startListening(i)
        }
    }

    private fun killRecognizer() {
        try { rec?.destroy() } catch (e: Exception) {}
        rec = null
    }

    fun stop() {
        main.post {
            killRecognizer()
            tts?.stop()
        }
    }
}
