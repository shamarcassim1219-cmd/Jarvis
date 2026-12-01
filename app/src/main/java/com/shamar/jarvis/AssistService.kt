package com.shamar.jarvis

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.abs

/**
 * Foreground service that powers the "Hey Jarvis" wake word and the floating button.
 */
class AssistService : Service() {
    companion object {
        private val WAKE = Regex("""\b(?:jarvis|jarvas|jervis|jarves|charvis)\b""")

        fun sync(ctx: Context) {
            val need = Prefs.wake || Prefs.bubble
            val i = Intent(ctx, AssistService::class.java)
            if (!need) {
                ctx.stopService(i)
                return
            }
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
            try {
                ContextCompat.startForegroundService(ctx, i)
            } catch (e: Exception) {
            }
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private var wm: WindowManager? = null
    private var bubble: BubbleView? = null
    private var rec: SpeechRecognizer? = null
    private var wakeOn = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        History.init(this)
        Local.init(this)
        Memory.init(this)
        Shortcuts.init(this)
        Notes.init(this)
        Brain.init(this)
        val ch = NotificationChannel("jarvis_assist", "Jarvis assistant", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            ServiceCompat.startForeground(this, 1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        Prefs.init(this)
        if (Prefs.bubble && Settings.canDrawOverlays(this)) showBubble() else hideBubble()
        if (Prefs.wake) {
            if (!wakeOn) {
                wakeOn = true
                cycle()
            }
        } else {
            wakeOn = false
            killRec()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        wakeOn = false
        hideBubble()
        killRec()
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun notification(): Notification {
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val text = if (Prefs.wake) "Say 'Hey Jarvis' to start" else "Floating button is on"
        return Notification.Builder(this, "jarvis_assist")
            .setContentTitle("Jarvis is ready")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    // ---------------- wake word ----------------

    private fun killRec() {
        try { rec?.destroy() } catch (e: Exception) {}
        rec = null
    }

    private fun cycle() {
        if (!wakeOn) return
        if (Brain.active || Brain.state != VState.IDLE) {
            main.postDelayed({ cycle() }, 1500)
            return
        }
        killRec()
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            main.postDelayed({ cycle() }, 10000)
            return
        }
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        rec = r
        var fired = false
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) {
                if (!fired) main.postDelayed({ cycle() }, 700)
            }
            override fun onResults(results: Bundle?) {
                if (fired) return
                if (hasWake(results)) {
                    fired = true
                    trigger()
                } else {
                    main.postDelayed({ cycle() }, 200)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                if (fired) return
                if (hasWake(partialResults)) {
                    fired = true
                    trigger()
                }
            }
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        r.startListening(i)
    }

    private fun hasWake(b: Bundle?): Boolean {
        val list = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: return false
        val name = Prefs.assistantName.trim().lowercase(Locale.US)
        for (t in list) {
            val l = t.lowercase(Locale.US)
            if (WAKE.containsMatchIn(l)) return true
            if (name.length >= 3 && l.contains(name)) return true
        }
        return false
    }

    private fun trigger() {
        killRec()
        Brain.wake()
        main.postDelayed({ cycle() }, 2500)
    }

    // ---------------- floating button ----------------

    private class BubbleView(ctx: Context) : View(ctx) {
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG)
        private val core = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bg = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            ring.style = Paint.Style.STROKE
            ring.strokeWidth = 5f
            bg.color = 0xE60A0E1A.toInt()
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val r = minOf(cx, cy)
            val col = when (Brain.state) {
                VState.IDLE -> 0xFF22D3EE.toInt()
                VState.LISTENING -> 0xFF34D399.toInt()
                VState.THINKING -> 0xFF8B5CF6.toInt()
                VState.SPEAKING -> 0xFF22D3EE.toInt()
            }
            canvas.drawCircle(cx, cy, r - 2f, bg)
            ring.color = col
            canvas.drawCircle(cx, cy, r - 4f, ring)
            core.color = col
            canvas.drawCircle(cx, cy, r * 0.38f, core)
        }
    }

    private fun toggle() {
        if (Brain.active || Brain.state != VState.IDLE) Brain.stop() else Brain.start()
    }

    private fun showBubble() {
        if (bubble != null) return
        val w = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val size = (56 * resources.displayMetrics.density).toInt()
        val lp = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = 0
        lp.y = 400
        val v = BubbleView(this)
        v.setOnTouchListener(object : View.OnTouchListener {
            var sx = 0
            var sy = 0
            var tx = 0f
            var ty = 0f
            var moved = false
            override fun onTouch(view: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        sx = lp.x
                        sy = lp.y
                        tx = e.rawX
                        ty = e.rawY
                        moved = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (e.rawX - tx).toInt()
                        val dy = (e.rawY - ty).toInt()
                        if (abs(dx) > 10 || abs(dy) > 10) moved = true
                        if (moved) {
                            lp.x = sx + dx
                            lp.y = sy + dy
                            w.updateViewLayout(view, lp)
                        }
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) toggle()
                    }
                }
                return true
            }
        })
        try {
            w.addView(v, lp)
        } catch (e: Exception) {
            return
        }
        wm = w
        bubble = v
        tick()
    }

    private fun tick() {
        val b = bubble ?: return
        b.invalidate()
        main.postDelayed({ tick() }, 400)
    }

    private fun hideBubble() {
        val b = bubble
        if (b != null) {
            try { wm?.removeView(b) } catch (e: Exception) {}
        }
        bubble = null
    }
}
