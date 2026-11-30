package com.shamar.jarvis

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** App text in the language chosen in Settings (en / si / ta). */
fun tr(en: String, si: String, ta: String): String = pick(Prefs.uiLang, en, si, ta)

/** Text in a specific language code (en / si / ta). */
fun pick(lang: String, en: String, si: String, ta: String): String = when (lang) {
    "si" -> si
    "ta" -> ta
    else -> en
}

object Prefs {
    private lateinit var sp: SharedPreferences

    /** App interface language: en, si, ta */
    var uiLang by mutableStateOf("en"); private set

    /** Spoken language: auto (follow what the user speaks), si, ta, en */
    var voiceLang by mutableStateOf("auto"); private set
    var theme by mutableStateOf("system"); private set
    var apiKey by mutableStateOf(""); private set
    var speed by mutableStateOf(1.0f); private set
    var voice by mutableStateOf("Kore"); private set
    var phoneVoice by mutableStateOf(false); private set
    var notes by mutableStateOf(""); private set
    var userName by mutableStateOf(""); private set
    var loggedIn by mutableStateOf(false); private set

    fun init(c: Context) {
        sp = c.applicationContext.getSharedPreferences("jarvis", Context.MODE_PRIVATE)
        val sys = Locale.getDefault().language
        val defUi = if (sys == "si" || sys == "ta") sys else "en"
        uiLang = sp.getString("uiLang", defUi) ?: defUi
        voiceLang = sp.getString("voiceLang", "auto") ?: "auto"
        theme = sp.getString("theme", "system") ?: "system"
        apiKey = sp.getString("apiKey", sp.getString("key", "")) ?: ""
        speed = sp.getFloat("speed", 1.0f)
        voice = sp.getString("voice", "Kore") ?: "Kore"
        phoneVoice = sp.getBoolean("phoneVoice", false)
        notes = sp.getString("notes", "") ?: ""
        userName = sp.getString("userName", "") ?: ""
        loggedIn = sp.getBoolean("loggedIn", false)
    }

    fun updateUiLang(v: String) { uiLang = v; sp.edit().putString("uiLang", v).apply() }
    fun updateVoiceLang(v: String) { voiceLang = v; sp.edit().putString("voiceLang", v).apply() }
    fun updateTheme(v: String) { theme = v; sp.edit().putString("theme", v).apply() }
    fun updateSpeed(v: Float) { speed = v; sp.edit().putFloat("speed", v).apply() }
    fun updateVoice(v: String) { voice = v; sp.edit().putString("voice", v).apply() }
    fun updatePhoneVoice(v: Boolean) { phoneVoice = v; sp.edit().putBoolean("phoneVoice", v).apply() }
    fun updateNotes(v: String) { notes = v; sp.edit().putString("notes", v).apply() }
    fun updateName(v: String) { userName = v; sp.edit().putString("userName", v).apply() }
    fun updateApiKey(v: String) { apiKey = v.trim(); sp.edit().putString("apiKey", apiKey).apply() }

    fun login(name: String) {
        userName = name.trim()
        loggedIn = true
        sp.edit().putString("userName", userName).putBoolean("loggedIn", true).apply()
    }

    /** Removes everything personal: name, API key, notes. Look & language settings stay. */
    fun logout() {
        userName = ""
        apiKey = ""
        notes = ""
        loggedIn = false
        sp.edit().remove("userName").remove("apiKey").remove("key").remove("notes")
            .putBoolean("loggedIn", false).apply()
    }
}
