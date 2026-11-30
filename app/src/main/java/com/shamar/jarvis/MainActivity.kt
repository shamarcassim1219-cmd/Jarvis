package com.shamar.jarvis

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var logView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("jarvis", MODE_PRIVATE)
        val pad = (16 * resources.displayMetrics.density).toInt()

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(pad, pad * 2, pad, pad)

        val keyInput = EditText(this)
        keyInput.hint = "Gemini API key"
        keyInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        keyInput.setText(prefs.getString("key", ""))

        val goalInput = EditText(this)
        goalInput.hint = "විධානය (උදා: YouTube ඇරලා lofi හොයන්න)"

        val accBtn = Button(this)
        accBtn.text = "1. Accessibility සක්‍රිය කරන්න"
        accBtn.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

        val startBtn = Button(this)
        startBtn.text = "2. පටන් ගන්න"

        val stopBtn = Button(this)
        stopBtn.text = "නවත්තන්න"
        stopBtn.setOnClickListener { Agent.stop = true }

        logView = TextView(this)
        val scroll = ScrollView(this)
        scroll.addView(logView)

        startBtn.setOnClickListener {
            val key = keyInput.text.toString().trim()
            val goal = goalInput.text.toString().trim()
            if (key.isEmpty() || goal.isEmpty()) { log("Key සහ විධානය දෙකම ඕනේ."); return@setOnClickListener }
            prefs.edit().putString("key", key).apply()
            logView.text = ""
            Thread {
                JarvisService.instance?.home()
                Thread.sleep(1000)
                Agent.run(key, goal) { log(it) }
            }.start()
        }

        root.addView(keyInput)
        root.addView(goalInput)
        root.addView(accBtn)
        root.addView(startBtn)
        root.addView(stopBtn)
        root.addView(scroll)
        setContentView(root)
    }

    private fun log(s: String) {
        runOnUiThread { logView.append(s + "\n") }
    }
}
