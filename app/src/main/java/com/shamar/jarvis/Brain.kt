package com.shamar.jarvis

import android.content.Context
import java.io.File
import android.os.Handler
import android.os.Looper
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class VState { IDLE, LISTENING, THINKING, SPEAKING }

object Brain {
    var state by mutableStateOf(VState.IDLE)
    var heard by mutableStateOf("")
    var reply by mutableStateOf("")
    var accOn by mutableStateOf(false)
    val steps = mutableStateListOf<String>()

    @Volatile var active = false

    private val main = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private lateinit var voice: Voice
    private val chat = ArrayList<String>()
    private var misses = 0
    private var ready = false
    private var pendingImage: String? = null

    fun init(ctx: Context) {
        if (ready) return
        app = ctx.applicationContext
        voice = Voice(app)
        voice.init()
        ready = true
    }

    fun start() {
        if (active) return
        active = true
        misses = 0
        heard = ""
        reply = ""
        steps.clear()
        listen()
    }

    fun stop() {
        active = false
        Agent.stop = true
        pendingImage = null
        if (ready) voice.stop()
        state = VState.IDLE
    }

    /** Called by the "Hey Jarvis" wake word. */
    fun wake() {
        main.post {
            if (active || !ready) return@post
            active = true
            misses = 0
            heard = ""
            reply = ""
            steps.clear()
            say(vtr("ඔව්?", "Yes?"), false)
        }
    }

    /** Starts a session about a photo the user just took. */
    fun startWithPhoto(file: File) {
        Thread {
            val b64 = Img.prepare(file)
            main.post {
                if (b64 == null) {
                    reply = tr("", "Couldn't read the photo.")
                    return@post
                }
                if (active) voice.stop()
                pendingImage = b64
                active = true
                misses = 0
                heard = ""
                reply = ""
                steps.clear()
                say(vtr("මේ ගැන ඔයාට දැනගන්න ඕනේ මොකක්ද?", "What would you like to know about this photo?"), false)
            }
        }.start()
    }

    private fun listen() {
        if (!active) return
        state = VState.LISTENING
        voice.listen(
            onPartial = { heard = it },
            onResult = { onHeard(it) },
            onFail = { onFail(it) }
        )
    }

    private fun onFail(code: Int) {
        if (!active) return
        when (code) {
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                if (pendingImage != null) {
                    onHeard(vtr("මේ පින්තූරයේ තියෙන්නේ මොනවාද?", "What is in this picture?"))
                    return
                }
                misses++
                if (misses >= 3) {
                    stopWith(tr("කතා කරන්නේ නැති නිසා නවත්තුවා.", "I didn't hear anything, so I stopped."))
                } else listen()
            }
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT, 10, 11 -> {
                misses++
                if (misses >= 3) stopWith(tr("Voice error ($code). නැවත උත්සාහ කරන්න.", "Voice error ($code). Try again."))
                else main.postDelayed({ listen() }, 900)
            }
            12, 13 -> stopWith(
                tr("ඔබේ ෆෝන් එකේ මේ භාෂාවට voice recognition නැහැ. Settings එකෙන් English තෝරන්න.",
                    "This language isn't available for voice recognition on your phone.")
            )
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> stopWith(
                tr("Microphone අවසරය දෙන්න.", "Allow the microphone permission.")
            )
            -1 -> stopWith(
                tr("මේ ෆෝන් එකේ voice recognition නැහැ. Google app එක update කරන්න.",
                    "Voice recognition isn't available. Update the Google app.")
            )
            else -> stopWith(tr("Voice error ($code). නැවත උත්සාහ කරන්න.", "Voice error ($code). Try again."))
        }
    }

    private fun stopWith(msg: String) {
        active = false
        voice.stop()
        state = VState.IDLE
        heard = ""
        reply = msg
    }

    private fun onHeard(text: String) {
        if (!active) return
        if (text.isBlank()) { onFail(SpeechRecognizer.ERROR_NO_MATCH); return }
        misses = 0
        heard = text
        reply = ""
        steps.clear()
        state = VState.THINKING
        val snapshot = ArrayList(chat)
        val img = pendingImage
        pendingImage = null
        Thread {
            val stepFn: (String) -> Unit = { s ->
                main.post {
                    steps.add(s)
                    if (steps.size > 5) steps.removeAt(0)
                }
            }
            val r = if (img != null) Agent.askImage(app, text, img, snapshot) else Agent.run(app, text, snapshot, stepFn)
            main.post {
                if (!active) return@post
                chat.add("User: $text")
                chat.add("Jarvis: " + r.text)
                while (chat.size > 12) chat.removeAt(0)
                if (r.text.isNotBlank()) History.add(text, r.text)
                if (r.text.isBlank()) {
                    if (r.endsSession) stopWith("") else listen()
                } else if (r.usedPhone) {
                    JarvisService.instance?.bringToFront()
                    main.postDelayed({ if (active) say(r.text, false) }, 900)
                } else {
                    say(r.text, r.endsSession)
                }
            }
        }.start()
    }

    private fun say(t: String, end: Boolean) {
        reply = t
        state = VState.SPEAKING
        voice.speak(t) {
            if (active && !end) main.postDelayed({ listen() }, 350)
            else { active = false; state = VState.IDLE }
        }
    }
}
