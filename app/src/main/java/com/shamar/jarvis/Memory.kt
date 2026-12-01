package com.shamar.jarvis

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray

/** Things Jarvis remembers about the user. */
object Memory {
    val items = mutableStateListOf<String>() // for the UI
    private val data = ArrayList<String>()   // source of truth
    private val main = Handler(Looper.getMainLooper())
    private lateinit var sp: SharedPreferences

    fun init(c: Context) {
        sp = c.applicationContext.getSharedPreferences("jarvis_memory", Context.MODE_PRIVATE)
        synchronized(data) {
            data.clear()
            try {
                val arr = JSONArray(sp.getString("items", "[]"))
                for (i in 0 until arr.length()) data.add(arr.getString(i))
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
        synchronized(data) { for (x in data) arr.put(x) }
        sp.edit().putString("items", arr.toString()).apply()
    }

    fun add(fact: String) {
        val t = fact.trim()
        if (t.isEmpty()) return
        synchronized(data) {
            data.removeAll { it.equals(t, true) }
            data.add(t)
            while (data.size > 100) data.removeAt(0)
        }
        save()
        mirror()
    }

    /** Removes memories containing the keyword. Returns how many were removed. */
    fun forget(keyword: String): Int {
        val k = keyword.trim().lowercase()
        if (k.isEmpty()) return 0
        var n = 0
        synchronized(data) {
            val before = data.size
            data.removeAll { it.lowercase().contains(k) }
            n = before - data.size
        }
        if (n > 0) { save(); mirror() }
        return n
    }

    fun remove(text: String) {
        synchronized(data) { data.remove(text) }
        save()
        mirror()
    }

    fun clear() {
        synchronized(data) { data.clear() }
        save()
        mirror()
    }

    fun promptText(max: Int): String {
        val s = synchronized(data) { data.takeLast(60).joinToString("\n") { "- " + it } }
        return if (s.length > max) s.takeLast(max) else s
    }
}
