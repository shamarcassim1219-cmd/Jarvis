package com.shamar.jarvis

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/** Text files the user added; Jarvis looks up the relevant parts when answering. */
object Notes {
    val names = mutableStateListOf<String>()
    var totalKb by mutableStateOf(0); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf(""); private set

    private val docs = LinkedHashMap<String, String>()
    private val main = Handler(Looper.getMainLooper())
    private val splitter = Regex("[^\\p{L}\\p{N}]+")

    private fun dir(c: Context): File {
        val d = File(c.applicationContext.filesDir, "notes")
        d.mkdirs()
        return d
    }

    fun init(c: Context) {
        synchronized(this) {
            docs.clear()
            val files = dir(c).listFiles()
            if (files != null) {
                for (f in files) {
                    try { docs[f.name] = f.readText() } catch (e: Exception) {}
                }
            }
        }
        mirror()
    }

    private fun mirror() {
        val n: List<String>
        val kb: Int
        synchronized(this) {
            n = docs.keys.toList()
            kb = docs.values.sumOf { it.length } / 1024
        }
        main.post {
            names.clear()
            names.addAll(n)
            totalKb = kb
        }
    }

    fun import(ctx: Context, uri: Uri) {
        if (busy) return
        busy = true
        error = ""
        val app = ctx.applicationContext
        Thread {
            try {
                var name = "notes.txt"
                app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) name = it.getString(0) ?: name
                }
                val text = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw RuntimeException("Can't open the file")
                val bad = text.count { it == '\u0000' || it == '\uFFFD' }
                if (text.isBlank() || bad > text.length / 50) throw RuntimeException("That doesn't look like a text file.")
                val total = synchronized(this) { docs.values.sumOf { it.length } }
                if (total + text.length > 400000) throw RuntimeException("Notes are full. Remove a file first.")
                val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                File(dir(app), safe).writeText(text)
                synchronized(this) { docs[safe] = text }
                mirror()
            } catch (e: Exception) {
                error = e.message ?: "Import failed"
            }
            busy = false
        }.start()
    }

    fun remove(ctx: Context, name: String) {
        File(dir(ctx), name).delete()
        synchronized(this) { docs.remove(name) }
        mirror()
    }

    fun clear(ctx: Context) {
        dir(ctx).listFiles()?.forEach { it.delete() }
        synchronized(this) { docs.clear() }
        mirror()
    }

    /** Picks the note passages that share the most words with [goal]. */
    fun relevant(goal: String, maxChars: Int): String {
        val all = synchronized(this) { docs.values.toList() }
        if (all.isEmpty()) return ""
        val words = goal.lowercase().split(splitter).filter { it.length >= 3 }.toSet()
        if (words.isEmpty()) return ""
        val chunks = ArrayList<Pair<Int, String>>()
        for (doc in all) {
            var i = 0
            while (i < doc.length) {
                val end = minOf(doc.length, i + 800)
                val ch = doc.substring(i, end)
                val low = ch.lowercase()
                var score = 0
                for (w in words) if (low.contains(w)) score++
                if (score > 0) chunks.add(Pair(score, ch))
                i = end
            }
        }
        chunks.sortByDescending { it.first }
        val sb = StringBuilder()
        for (c in chunks) {
            if (sb.length + c.second.length > maxChars) break
            sb.append(c.second.trim()).append("\n---\n")
        }
        return sb.toString()
    }
}
