package com.shamar.jarvis

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import org.json.JSONObject

object Direct {
    val ACTIONS = setOf("alarm", "timer", "call", "sms", "web", "flashlight", "volume", "remember", "forget", "teach")
    /** Actions that open another app, so the voice session ends afterwards. */
    val EXTERNAL = setOf("call", "sms", "web")

    fun run(ctx: Context, action: String, o: JSONObject): Boolean {
        return try {
            when (action) {
                "alarm" -> start(
                    ctx,
                    Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, o.optInt("hour"))
                        .putExtra(AlarmClock.EXTRA_MINUTES, o.optInt("minute"))
                        .putExtra(AlarmClock.EXTRA_MESSAGE, o.optString("text"))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                )
                "timer" -> start(
                    ctx,
                    Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, o.optInt("seconds"))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                )
                "call" -> start(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + resolveNumber(ctx, o))))
                "sms" -> start(
                    ctx,
                    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + resolveNumber(ctx, o)))
                        .putExtra("sms_body", o.optString("body"))
                )
                "web" -> {
                    var u = o.optString("url")
                    if (u.isEmpty()) u = "https://www.google.com/search?q=" + Uri.encode(o.optString("text"))
                    else if (!u.startsWith("http")) u = "https://$u"
                    start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                }
                "remember" -> { Memory.add(o.optString("text")); true }
                "forget" -> Memory.forget(o.optString("text")) > 0
                "teach" -> Shortcuts.add(o.optString("text"), o.optString("body"))
                "flashlight" -> torch(ctx, o.optString("text") != "off")
                "volume" -> volume(ctx, o.optInt("index", 50))
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun digits(s: String): String = s.filter { it.isDigit() || it == '+' }

    /** Uses the given number, or looks the contact up by name (name may be in "number" or "text"). */
    private fun resolveNumber(ctx: Context, o: JSONObject): String {
        val raw = o.optString("number")
        val d = digits(raw)
        if (d.length >= 3) return d
        val name = if (o.optString("text").isNotEmpty()) o.optString("text") else raw
        val found = Contacts.findNumber(ctx, name) ?: throw RuntimeException("contact not found")
        return digits(found)
    }

    private fun start(ctx: Context, i: Intent): Boolean {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        return true
    }

    private fun torch(ctx: Context, on: Boolean): Boolean {
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        for (id in cm.cameraIdList) {
            val ch = cm.getCameraCharacteristics(id)
            if (ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true) {
                cm.setTorchMode(id, on)
                return true
            }
        }
        return false
    }

    private fun volume(ctx: Context, pct: Int): Boolean {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, pct.coerceIn(0, 100) * max / 100, AudioManager.FLAG_SHOW_UI)
        return true
    }
}
