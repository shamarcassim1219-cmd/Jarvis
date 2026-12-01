package com.shamar.jarvis

import android.content.Context
import android.content.Intent
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Offline command rules: instant, no AI and no internet needed (English phrases). */
object Quick {
    private val flashRx = Regex("""^(?:please )?(?:turn |switch |put )?(?:on |off )?(?:the |my )?(?:flash ?light|torch)(?: on| off)?$""")
    private val volumeRx = Regex("""^(?:please )?(?:set |turn |put )?(?:the )?volume (?:to |at )?(\d{1,3})(?: ?%| percent)?$""")
    private val timerRx = Regex("""(\d+) ?(seconds?|secs?|minutes?|mins?|hours?)""")
    private val alarmRx = Regex("""(\d{1,2})(?::(\d{2}))? ?(am|pm|a\.m\.|p\.m\.)?""")
    private val openRx = Regex("""^(?:please )?(?:open|launch|start) (.{1,30})$""")

    fun tryHandle(ctx: Context, input: String): Agent.Result? {
        val t = input.lowercase(Locale.US).replace("\u2019", "'").trim().trimEnd('.', '!', '?').trim()
        if (t.isEmpty() || t.length > 70) return null

        if (flashRx.matches(t)) {
            val off = t.contains("off")
            val ok = Direct.run(ctx, "flashlight", JSONObject().put("text", if (off) "off" else "on"))
            val msg = if (!ok) "I couldn't reach the flashlight." else if (off) "Flashlight off." else "Flashlight on."
            return Agent.Result(msg, false)
        }

        val vol = volumeRx.matchEntire(t)
        if (vol != null) return setVolume(ctx, vol.groupValues[1].toInt().coerceIn(0, 100))
        if (t == "max volume" || t == "full volume" || t == "maximum volume") return setVolume(ctx, 100)
        if (t == "mute" || t == "mute the phone" || t == "mute volume") return setVolume(ctx, 0)

        if (t.contains("timer")) {
            val m = timerRx.find(t)
            if (m != null) {
                val n = m.groupValues[1].toInt()
                val unit = m.groupValues[2]
                val secs = n * (if (unit.startsWith("h")) 3600 else if (unit.startsWith("m")) 60 else 1)
                val ok = Direct.run(ctx, "timer", JSONObject().put("seconds", secs))
                return Agent.Result(if (ok) "Timer set for $n $unit." else "I couldn't set the timer.", false)
            }
        }

        if (t.contains("alarm")) {
            val m = alarmRx.find(t)
            if (m != null) {
                var h = m.groupValues[1].toInt()
                val min = m.groupValues[2].ifEmpty { "0" }.toInt()
                val ap = m.groupValues[3]
                if (ap.isEmpty() && h <= 12) return null
                if (ap.startsWith("p") && h < 12) h += 12
                if (ap.startsWith("a") && h == 12) h = 0
                if (h > 23 || min > 59) return null
                val ok = Direct.run(ctx, "alarm", JSONObject().put("hour", h).put("minute", min).put("text", "Jarvis"))
                return Agent.Result(if (ok) "Alarm set for %d:%02d.".format(h, min) else "I couldn't set the alarm.", false)
            }
        }

        if (t == "what time is it" || t == "what's the time" || t == "what is the time" || t == "time") {
            return Agent.Result("It's " + SimpleDateFormat("h:mm a", Locale.US).format(Date()) + ".", false)
        }
        if (t == "what's the date" || t == "what is the date" || t == "what day is it" ||
            t == "what's today's date" || t == "what is today"
        ) {
            return Agent.Result("Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US).format(Date()) + ".", false)
        }

        val o = openRx.matchEntire(t)
        if (o != null) {
            val name = o.groupValues[1].removePrefix("the ").trim()
            val pm = ctx.packageManager
            val list = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            val hit = list.firstOrNull { it.loadLabel(pm).toString().equals(name, true) }
                ?: list.firstOrNull { it.loadLabel(pm).toString().lowercase(Locale.US).contains(name) }
            if (hit != null) {
                val launch = pm.getLaunchIntentForPackage(hit.activityInfo.packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(launch)
                    return Agent.Result("Opening " + hit.loadLabel(pm) + ".", false, true)
                }
            }
        }
        return null
    }

    private fun setVolume(ctx: Context, p: Int): Agent.Result {
        val ok = Direct.run(ctx, "volume", JSONObject().put("index", p))
        return Agent.Result(if (ok) "Volume set to $p percent." else "I couldn't change the volume.", false)
    }
}
