package com.shamar.jarvis

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

/** Phrases the user taught Jarvis: "when I say X, do Y". */
object Shortcuts {
    class Item(val trigger: String, val body: String)

    val items = mutableStateListOf<Item>() // for the UI
    private val data = ArrayList<Item>()
    private val main = Handler(Looper.getMainLooper())
    private lateinit var sp: SharedPreferences
    private val clean = Regex("[^\\p{L}\\p{N} ]")

    private fun norm(s: String): String = s.lowercase().replace(clean, "").replace(Regex(" +"), " ").trim()

    fun init(c: Context) {
        sp = c.applicationContext.getSharedPreferences("jarvis_shortcuts", Context.MODE_PRIVATE)
        synchronized(data) {
            data.clear()
            try {
                val arr = JSONArray(sp.getString("items", "[]"))
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    data.add(Item(o.getString("t"), o.getString("b")))
                }
            } catch (e: Exception) {
            }
        }
        mirror()
    }

    private fun mirror() {
        val copy = synchronized(data) { ArrayList(data) }
        main.post {
            items.clear()
            items.addAll(copy)
        }
    }

    private fun save() {
        val arr = JSONArray()
        synchronized(data) { for (x in data) arr.put(JSONObject().put("t", x.trigger).put("b", x.body)) }
        sp.edit().putString("items", arr.toString()).apply()
    }

    fun add(trigger: String, body: String): Boolean {
        val t = norm(trigger)
        val b = body.trim()
        if (t.isEmpty() || b.isEmpty()) return false
        synchronized(data) {
            data.removeAll { it.trigger == t }
            data.add(Item(t, b))
            while (data.size > 50) data.removeAt(0)
        }
        save()
        mirror()
        return true
    }

    fun remove(trigger: String) {
        synchronized(data) { data.removeAll { it.trigger == trigger } }
        save()
        mirror()
    }

    /** Returns the instruction to run if [goal] is one of the taught phrases. */
    fun match(goal: String): String? {
        val g = norm(goal)
        if (g.isEmpty()) return null
        synchronized(data) {
            for (x in data) if (g == x.trigger) return x.body
            for (x in data) if (x.trigger.length >= 5 && g.contains(x.trigger) && g.length <= x.trigger.length + 15) return x.body
        }
        return null
    }
}
