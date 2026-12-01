package com.shamar.jarvis

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// App interface is English only.
fun tr(si: String, en: String): String = en

// Spoken replies follow the voice language chosen in Settings.
fun vtr(si: String, en: String): String = if (Prefs.lang == "si") si else en

object Prefs {
    private lateinit var sp: SharedPreferences

    var lang by mutableStateOf("en"); private set
    var theme by mutableStateOf("system"); private set
    var model by mutableStateOf("gemini-3.8-flash"); private set
    var apiKey by mutableStateOf(""); private set
    var speed by mutableStateOf(1.0f); private set
    var engine by mutableStateOf("auto"); private set
    var wake by mutableStateOf(false); private set
    var bubble by mutableStateOf(false); private set
    var askedContacts by mutableStateOf(false); private set
    var assistantName by mutableStateOf("Jarvis"); private set
    var callMe by mutableStateOf(""); private set
    var style by mutableStateOf(""); private set
    var userName by mutableStateOf(""); private set
    var userEmail by mutableStateOf(""); private set
    var loggedIn by mutableStateOf(false); private set

    fun init(c: Context) {
        sp = c.applicationContext.getSharedPreferences("jarvis", Context.MODE_PRIVATE)
        lang = sp.getString("lang", "en") ?: "en"
        theme = sp.getString("theme", "system") ?: "system"
        model = sp.getString("model", "gemini-3.8-flash") ?: "gemini-3.8-flash"
        if (model == "gemini-2.5-flash") model = "gemini-3.8-flash"
        apiKey = sp.getString("apiKey", sp.getString("key", "")) ?: ""
        speed = sp.getFloat("speed", 1.0f)
        engine = sp.getString("engine", "auto") ?: "auto"
        wake = sp.getBoolean("wake", false)
        bubble = sp.getBoolean("bubble", false)
        askedContacts = sp.getBoolean("askedContacts", false)
        assistantName = sp.getString("assistantName", "Jarvis") ?: "Jarvis"
        callMe = sp.getString("callMe", "") ?: ""
        style = sp.getString("style", "") ?: ""
        userName = sp.getString("userName", "") ?: ""
        userEmail = sp.getString("userEmail", "") ?: ""
        loggedIn = sp.getBoolean("loggedIn", false)
    }

    fun updateLang(v: String) { lang = v; sp.edit().putString("lang", v).apply() }
    fun updateTheme(v: String) { theme = v; sp.edit().putString("theme", v).apply() }
    fun updateModel(v: String) { model = v; sp.edit().putString("model", v).apply() }
    fun updateWake(v: Boolean) { wake = v; sp.edit().putBoolean("wake", v).apply() }
    fun updateBubble(v: Boolean) { bubble = v; sp.edit().putBoolean("bubble", v).apply() }
    fun updateAssistantName(v: String) { assistantName = v; sp.edit().putString("assistantName", v).apply() }
    fun updateCallMe(v: String) { callMe = v; sp.edit().putString("callMe", v).apply() }
    fun updateStyle(v: String) { style = v; sp.edit().putString("style", v).apply() }
    fun markAskedContacts() { askedContacts = true; sp.edit().putBoolean("askedContacts", true).apply() }
    fun updateEngine(v: String) { engine = v; sp.edit().putString("engine", v).apply() }
    fun updateSpeed(v: Float) { speed = v; sp.edit().putFloat("speed", v).apply() }
    fun updateApiKey(v: String) { apiKey = v; sp.edit().putString("apiKey", v).apply() }

    fun login(name: String, email: String) {
        userName = name; userEmail = email; loggedIn = true
        sp.edit().putString("userName", name).putString("userEmail", email).putBoolean("loggedIn", true).apply()
    }

    fun logout() {
        userName = ""; userEmail = ""; loggedIn = false
        sp.edit().remove("userName").remove("userEmail").putBoolean("loggedIn", false).apply()
    }
}
