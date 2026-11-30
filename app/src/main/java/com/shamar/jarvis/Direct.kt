package com.shamar.jarvis

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import org.json.JSONObject

object Direct {
    val ACTIONS = setOf("alarm", "timer", "call", "sms", "web", "flashlight", "volume", "open_app")

    /** Actions that open another app, so they run after Jarvis has spoken and the session ends. */
    val EXTERNAL = setOf("call", "sms", "web", "open_app")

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
                "open_app" -> {
                    val i = ctx.packageManager.getLaunchIntentForPackage(o.optString("package"))
                    if (i == null) false else start(ctx, i)
                }
                "flashlight" -> torch(ctx, o.optString("text") != "off")
                "volume" -> volume(ctx, o)
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }

    fun digits(s: String): String = s.filter { it.isDigit() || it == '+' }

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

    private fun volume(ctx: Context, o: JSONObject): Boolean {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val step = maxOf(1, max / 7)
        val target = when (o.optString("text").lowercase()) {
            "up" -> cur + step
            "down" -> cur - step
            "mute" -> 0
            "max" -> max
            else -> o.optInt("index", 50).coerceIn(0, 100) * max / 100
        }
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target.coerceIn(0, max), AudioManager.FLAG_SHOW_UI)
        return true
    }
}

/** Looks people up in the phone's contacts (only when the permission was given). */
object Contacts {
    fun allowed(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun names(ctx: Context): List<String> {
        if (!allowed(ctx)) return emptyList()
        val out = LinkedHashSet<String>()
        try {
            ctx.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                ContactsContract.Contacts.HAS_PHONE_NUMBER + "=1",
                null,
                ContactsContract.Contacts.DISPLAY_NAME + " ASC"
            )?.use { c ->
                while (c.moveToNext() && out.size < 250) {
                    val n = c.getString(0)
                    if (!n.isNullOrBlank()) out.add(n.trim())
                }
            }
        } catch (e: Exception) {
        }
        return out.toList()
    }

    fun find(ctx: Context, name: String): String? {
        val q = name.trim()
        if (q.isEmpty() || !allowed(ctx)) return null
        val tries = listOf(q, "%$q%")
        for (arg in tries) {
            try {
                ctx.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                    arrayOf(arg),
                    null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val n = c.getString(0)
                        if (!n.isNullOrBlank()) return n
                    }
                }
            } catch (e: Exception) {
            }
        }
        return null
    }
}
