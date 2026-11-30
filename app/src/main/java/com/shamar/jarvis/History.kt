package com.shamar.jarvis

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

object History {
    class Item(val time: Long, val you: String, val jarvis: String)

    val items = mutableStateListOf<Item>()
    private lateinit var sp: SharedPreferences

    fun init(c: Context) {
        sp = c.applicationContext.getSharedPreferences("jarvis_history", Context.MODE_PRIVATE)
        items.clear()
        try {
            val arr = JSONArray(sp.getString("history", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                items.add(Item(o.getLong("t"), o.getString("y"), o.getString("j")))
            }
        } catch (e: Exception) {
        }
    }

    fun add(you: String, jarvis: String) {
        items.add(0, Item(System.currentTimeMillis(), you, jarvis))
        while (items.size > 100) items.removeAt(items.size - 1)
        save()
    }

    fun clear() {
        items.clear()
        save()
    }

    private fun save() {
        val arr = JSONArray()
        for (x in items) arr.put(JSONObject().put("t", x.time).put("y", x.you).put("j", x.jarvis))
        sp.edit().putString("history", arr.toString()).apply()
    }
}
