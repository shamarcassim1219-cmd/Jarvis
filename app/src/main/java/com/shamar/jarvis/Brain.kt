package com.shamar.jarvis

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class VState { IDLE, LISTENING, THINKING, SPEAKING }

object Brain {
    var state by mutableStateOf(VState.IDLE)
    var heard by mutableStateOf("")
    var reply by mutableStateOf("")
    var notice by mutableStateOf("")

    @Volatile var active = false
    @Volatile private var gen = 0

    private val main = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private lateinit var voice: Voice
    private val chat = ArrayList<String>()
    private var misses = 0
    private var ready = false

    fun init(ctx: Context) {
        if (ready) return
        app = ctx.applicationContext
        voice = Voice(app)
        voice.init()
        ready = true
    }

    fun start() {
        if (active || !ready) return
        active = true
        gen++
        misses = 0
        heard = ""
        reply = ""
        notice = ""
        loop()
    }

    fun stop() {
        active = false
        gen++
        if (ready) voice.stop()
        state = VState.IDLE
    }

    /** Speaks a short sample so the voice can be checked in Settings. */
    fun testVoice() {
        if (!ready) return
        stop()
        val l = if (Prefs.voiceLang == "auto") Prefs.uiLang else Prefs.voiceLang
        val text = pick(
            l,
            "Hi! I'm Jarvis. How can I help you?",
            "ආයුබෝවන්! මම ජාර්විස්. මම ඔයාට උදව් කරන්නේ කොහොමද?",
            "வணக்கம்! நான் ஜார்விஸ். உங்களுக்கு எப்படி உதவலாம்?"
        )
        notice = ""
        voice.speak(text, l) { ok -> if (!ok) notice = noVoiceText() }
    }

    fun clearChat() { chat.clear() }

    private fun noVoiceText() = tr(
        "This phone has no voice for that language. Turn off \"Use the phone's own voice\" in Settings, or install the language's voice data.",
        "මේ ෆෝන් එකේ ඒ භාෂාවට හඬක් නැහැ. Settings එකේ \"ෆෝන් එකේ හඬ භාවිතා කරන්න\" අක්‍රිය කරන්න, නැත්නම් ඒ භාෂාවේ voice data install කරන්න.",
        "இந்த போனில் அந்த மொழிக்கான குரல் இல்லை. அமைப்புகளில் \"போனின் சொந்த குரலைப் பயன்படுத்து\" என்பதை அணைக்கவும், அல்லது அந்த மொழியின் குரல் தரவை நிறுவவும்."
    )

    private fun loop() {
        if (!active) return
        state = VState.LISTENING
        val g = gen
        Thread {
            val rec = Recorder.capture { active && g == gen }
            main.post {
                if (active && g == gen) onRecorded(rec, g)
            }
        }.start()
    }

    private fun onRecorded(rec: Recorder.Rec, g: Int) {
        when (rec.status) {
            Recorder.OK -> think(rec.wav ?: ByteArray(0), g)
            Recorder.SILENCE -> silence()
            else -> stopWith(
                tr(
                    "The microphone isn't available.",
                    "මයික්‍රෆෝන් එක භාවිතා කරන්න බැහැ.",
                    "மைக்ரோஃபோனைப் பயன்படுத்த முடியவில்லை."
                )
            )
        }
    }

    private fun silence() {
        misses++
        if (misses >= 2) {
            stopWith(
                tr(
                    "I didn't hear anything, so I stopped.",
                    "කිසිවක් ඇහුණේ නැති නිසා නවත්තුවා.",
                    "எதுவும் கேட்காததால் நிறுத்தினேன்."
                )
            )
        } else loop()
    }

    private fun think(wav: ByteArray, g: Int) {
        state = VState.THINKING
        val snapshot = ArrayList(chat)
        Thread {
            val r = Agent.run(app, wav, snapshot)
            main.post {
                if (active && g == gen) onResult(r, g)
            }
        }.start()
    }

    private fun onResult(r: Agent.Result, g: Int) {
        if (r.error) { stopWith(r.say); return }
        if (r.heard.isNotBlank()) heard = r.heard
        if (r.say.isBlank()) {
            if (r.end) stopWith("")
            else if (r.heard.isBlank()) silence()
            else loop()
            return
        }
        misses = 0
        if (r.heard.isNotBlank()) {
            chat.add("User: " + r.heard)
            chat.add("Jarvis: " + r.say)
            while (chat.size > 10) chat.removeAt(0)
            History.add(r.heard, r.say)
        }
        say(r, g)
    }

    private fun say(r: Agent.Result, g: Int) {
        reply = r.say
        state = VState.SPEAKING
        voice.speak(r.say, r.lang) { ok ->
            if (g == gen && active) {
                if (!ok) notice = noVoiceText()
                r.pending?.invoke()
                if (r.end) {
                    active = false
                    state = VState.IDLE
                } else {
                    main.postDelayed({ if (active && g == gen) loop() }, 300)
                }
            }
        }
    }

    private fun stopWith(msg: String) {
        active = false
        gen++
        voice.stop()
        state = VState.IDLE
        heard = ""
        reply = msg
    }
}
