package com.shamar.jarvis

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Agent {
    @Volatile var stop = false

    // Change the model name here if Google retires it.
    private const val MODEL = "gemini-2.5-flash"

    private const val RULES = """You control an Android phone. Given the GOAL, the HISTORY of your past actions and the current SCREEN, reply with ONE JSON object only:
{"action":"click|type|scroll_down|scroll_up|back|home|open_app|done","index":0,"text":"","package":"","say":"short note"}
- click: index of the element to tap.
- type: index of an (input) element and the text to enter.
- open_app: Android package name, e.g. com.google.android.youtube.
- done: when the goal is finished; put the result in say.
Never perform payments or delete data."""

    fun run(key: String, goal: String, log: (String) -> Unit) {
        stop = false
        val svc = JarvisService.instance
        if (svc == null) { log("Accessibility සක්‍රිය කරලා නැහැ."); return }
        val history = StringBuilder()
        for (step in 1..20) {
            if (stop) { log("නවත්තුවා."); return }
            val screen = JarvisService.instance?.readScreen() ?: run { log("Service නැති වුණා."); return }
            val prompt = RULES + "\nGOAL: " + goal + "\nHISTORY:\n" + history + "\nSCREEN:\n" + screen
            val reply = try { ask(key, prompt) } catch (e: Exception) { log("Error: " + e.message); return }
            val obj = try { JSONObject(reply) } catch (e: Exception) { log("AI පිළිතුර තේරුණේ නැහැ: " + reply); return }
            val action = obj.optString("action")
            val say = obj.optString("say")
            val idx = obj.optInt("index", -1)
            val text = obj.optString("text")
            log("$step. $action $say")
            history.append(step).append(". ").append(action).append(" ").append(idx).append(" ").append(text).append("\n")
            when (action) {
                "click" -> svc.click(idx)
                "type" -> svc.type(idx, text)
                "scroll_down" -> svc.scroll(true)
                "scroll_up" -> svc.scroll(false)
                "back" -> svc.back()
                "home" -> svc.home()
                "open_app" -> svc.openApp(obj.optString("package"))
                "done" -> { log("✔ " + say); return }
                else -> { log("නොදන්නා action: " + action); return }
            }
            Thread.sleep(1500)
        }
        log("පියවර 20ක් ඉවරයි. නවත්තුවා.")
    }

    private fun ask(key: String, prompt: String): String {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent")
        val c = url.openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 20000
        c.readTimeout = 60000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("x-goog-api-key", key)
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val resp = stream.bufferedReader().readText()
        if (code !in 200..299) throw RuntimeException("HTTP $code: " + resp.take(200))
        val text = JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
        return text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    }
}
