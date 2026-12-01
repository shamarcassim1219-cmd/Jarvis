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
    val ACTIONS = setOf("alarm", "timer", "call", "sms", "web", "flashlight", "volume")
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
                "call" -> start(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + digits(o.optString("number")))))
                "sms" -> start(
                    ctx,
                    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + digits(o.optString("number"))))
                        .putExtra("sms_body", o.optString("body"))
                )
                "web" -> {
                    var u = o.optString("url")
                    if (u.isEmpty()) u = "https://www.google.com/search?q=" + Uri.encode(o.optString("text"))
                    else if (!u.startsWith("http")) u = "https://$u"
                    start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                }
                "flashlight" -> torch(ctx, o.optString("text") != "off")
                "volume" -> volume(ctx, o.optInt("index", 50))
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun digits(s: String): String = s.filter { it.isDigit() || it == '+' }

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
