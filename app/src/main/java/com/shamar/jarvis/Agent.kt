package com.shamar.jarvis

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Agent {
    @Volatile var stop = false

    class Result(val text: String, val usedPhone: Boolean, val endsSession: Boolean = false)

    private var appsCache: String? = null

    private fun apps(ctx: Context): String {
        appsCache?.let { return it }
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(i, 0)
            .map { it.loadLabel(pm).toString() + "=" + it.activityInfo.packageName }
            .distinct().sorted().take(120)
        val s = list.joinToString("\n")
        appsCache = s
        return s
    }

    private fun rules(goal: String): String {
        val who = Prefs.assistantName.trim().ifEmpty { "Jarvis" }
        val language = if (Prefs.lang == "si")
            "Sinhala, written ONLY in Sinhala script (never romanized/Singlish)"
        else "English"
        return """You are $who, a friendly voice assistant living on the user's Android phone. The user talks to you by voice and your answers are read aloud, so keep them short, natural and conversational: no markdown, no emoji, no lists.
Reply language: $language.
On every step reply with ONE JSON object only:
{"action":"click|type|scroll_down|scroll_up|back|home|open_app|alarm|timer|call|sms|web|flashlight|volume|remember|forget|teach|done","index":0,"text":"","package":"","number":"","body":"","hour":0,"minute":0,"seconds":0,"url":"","say":""}
- If the user is just chatting or asking a question, answer at once with action done and put your spoken answer in say. Do not touch the phone.
- If the user wants something done on the phone, do it step by step using the SCREEN list (click = index of element, type = index of an (input) element plus text, open_app = package from INSTALLED APPS). When finished use action done and say in one short sentence what you did.
- Direct actions need no screen and finish immediately; put a short spoken confirmation in say: alarm (hour 0-23, minute, text = label; work out the time from NOW), timer (seconds), call (number in digits, OR the contact name in text; opens the dialer), sms (number in digits OR contact name in text, plus body; opens the message composer), web (text = search query, or url), flashlight (text = on or off), volume (index = 0-100 percent).
- For call or sms, if you only know a name, put the name in text and leave number empty.
- remember: when the user asks you to remember something, or shares a lasting personal fact (name, family, preferences, routines), save ONE short fact in text and confirm in say. forget: remove memories containing the words in text. teach: when the user teaches a shortcut such as "when I say X, do Y", put X in text and the instruction Y in body, and confirm in say.
- If the screen shows the Jarvis app itself, first use home or open_app.
- Never make payments or transfers and never delete data. Refuse politely using done.""" + extras(goal, false)
    }

    fun run(ctx: Context, goalIn: String, chat: List<String>, step: (String) -> Unit): Result {
        stop = false
        val taught = Shortcuts.match(goalIn)
        val goal = taught ?: goalIn
        if (taught != null) step("Shortcut: " + taught)
        Quick.tryHandle(ctx, goal)?.let { return it }
        val key = Prefs.apiKey.trim()
        val engine = Prefs.engine
        if (engine == "local") {
            return if (Local.ready) localChat(ctx, goal, chat)
            else Result("No on-device model is installed. Add one in Settings.", false)
        }
        if (key.isEmpty()) {
            if (engine == "auto" && Local.ready) return localChat(ctx, goal, chat)
            return Result(vtr("Settings එකේ Gemini API key එක දාන්න.", "Add your Gemini API key in Settings."), false)
        }
        var usedPhone = false
        val history = StringBuilder()
        val appList = apps(ctx)
        for (n in 1..15) {
            if (stop) return Result("", usedPhone)
            val svc = JarvisService.instance
            val screen = if (svc != null) svc.readScreen() else "(accessibility is off)"
            val prompt = rules(goal) +
                "\nNOW: " + SimpleDateFormat("EEEE yyyy-MM-dd HH:mm", Locale.US).format(Date()) +
                "\nINSTALLED APPS:\n" + appList +
                "\nCONVERSATION:\n" + chat.joinToString("\n") +
                "\nGOAL: " + goal +
                "\nACTIONS SO FAR:\n" + history +
                "\nSCREEN:\n" + screen
            val raw = try {
                ask(key, prompt)
            } catch (e: Exception) {
                step("Error: " + e.message)
                if (engine == "auto" && Local.ready && !usedPhone) return localChat(ctx, goal, chat)
                return Result(
                    vtr("AI එකට සම්බන්ධ වෙන්න බැරි වුණා. API key එකයි ඉන්ටර්නෙට් එකයි බලන්න.",
                        "Couldn't reach the AI. Check your API key and internet."),
                    usedPhone
                )
            }
            val o = try { JSONObject(raw) } catch (e: Exception) {
                step("Bad reply: " + raw.take(80))
                return Result(vtr("AI පිළිතුර තේරුම් ගන්න බැරි වුණා.", "I couldn't understand the AI's reply."), usedPhone)
            }
            val action = o.optString("action")
            val say = o.optString("say")
            val idx = o.optInt("index", -1)
            val text = o.optString("text")
            if (action == "done") return Result(say, usedPhone)
            if (action in Direct.ACTIONS) {
                val ok = Direct.run(ctx, action, o)
                step("$n. $action" + (if (ok) "" else " (failed)"))
                val spoken = if (ok) say
                else if (action == "call" || action == "sms")
                    vtr("ඒ contact එක හොයාගන්න බැරි වුණා. Contacts අවසරය බලන්න.", "I couldn't find that contact. Check the Contacts permission.")
                else vtr("ඒක කරන්න බැරි වුණා.", "I couldn't do that.")
                return Result(spoken, false, ok && action in Direct.EXTERNAL)
            }
            if (svc == null) {
                return Result(
                    vtr("ෆෝන් එක පාලනය කරන්න Accessibility සක්‍රිය කරන්න ඕනේ.",
                        "I need Accessibility turned on to control the phone."),
                    usedPhone
                )
            }
            usedPhone = true
            var line = "$n. $action"
            if (idx >= 0) line += " #$idx"
            if (text.isNotEmpty()) line += " \"" + text + "\""
            step(line)
            history.append(line).append("\n")
            when (action) {
                "click" -> svc.click(idx)
                "type" -> svc.type(idx, text)
                "scroll_down" -> svc.scroll(true)
                "scroll_up" -> svc.scroll(false)
                "back" -> svc.back()
                "home" -> svc.home()
                "open_app" -> svc.openApp(o.optString("package"))
                else -> return Result(vtr("මට ඒක කරන්න බැරි වුණා.", "I couldn't do that."), usedPhone)
            }
            Thread.sleep(1500)
        }
        return Result(vtr("පියවර ගොඩක් ගියා, නවත්තනවා.", "That took too many steps, so I'm stopping."), usedPhone)
    }

    private fun extras(goal: String, small: Boolean): String {
        val sb = StringBuilder()
        if (Prefs.callMe.isNotBlank()) sb.append("\nThe user wants to be called: ").append(Prefs.callMe).append(".")
        if (Prefs.style.isNotBlank()) sb.append("\nThe user's instructions for how you should talk and behave: ").append(Prefs.style)
        val mem = Memory.promptText(if (small) 800 else 3000)
        if (mem.isNotEmpty()) sb.append("\nTHINGS YOU REMEMBER ABOUT THE USER:\n").append(mem)
        val notes = Notes.relevant(goal, if (small) 700 else 2500)
        if (notes.isNotEmpty()) sb.append("\nNOTES FROM THE USER'S FILES (use them when relevant, otherwise ignore):\n").append(notes)
        return sb.toString()
    }

    fun askImage(ctx: Context, question: String, imageB64: String, chat: List<String>): Result {
        val key = Prefs.apiKey.trim()
        if (key.isEmpty() || Prefs.engine == "local") {
            return Result(
                vtr("පින්තූර බලන්න Gemini API key එකයි Cloud හෝ Auto engine එකයි ඕනේ.",
                    "Looking at photos needs the Gemini API key and the Cloud or Auto engine."),
                false
            )
        }
        val language = if (Prefs.lang == "si") "Sinhala, written ONLY in Sinhala script" else "English"
        val prompt = "You are Jarvis, a friendly voice assistant. The user took a photo and asks about it. " +
            "Answer in " + language + ", short and natural (1 to 4 sentences), no markdown, no emoji.\n" +
            "CONVERSATION:\n" + chat.joinToString("\n") + "\nQUESTION: " + question
        return try {
            Result(ask(key, prompt, imageB64, false).trim(), false)
        } catch (e: Exception) {
            Result(vtr("පින්තූරය විශ්ලේෂණය කරන්න බැරි වුණා.", "I couldn't analyse the photo."), false)
        }
    }

    private fun localChat(ctx: Context, goal: String, chat: List<String>): Result {
        return try {
            val language = if (Prefs.lang == "si") "Sinhala script" else "English"
            val sb = StringBuilder()
            sb.append("<start_of_turn>user\nYou are " + Prefs.assistantName.ifBlank { "Jarvis" } + ", a friendly voice assistant on the user's phone. Answer in ")
            sb.append(language)
            sb.append(". Keep it short and natural: one to three sentences, no markdown, no emoji. ")
            sb.append("You cannot control the phone screen in this mode; if asked to, say that needs the online mode.")
            sb.append(extras(goal, true)).append("\n\n")
            for (c in chat.takeLast(6)) sb.append(c).append("\n")
            sb.append("User: ").append(goal).append("<end_of_turn>\n<start_of_turn>model\n")
            val out = Local.generate(ctx, sb.toString()).trim()
            Result(out.ifBlank { vtr("මට ඒක තේරුණේ නැහැ.", "I didn't get that.") }, false)
        } catch (e: Throwable) {
            Result("The on-device model failed: " + (e.message ?: e.javaClass.simpleName), false)
        }
    }

    private fun ask(key: String, prompt: String, imageB64: String? = null, json: Boolean = true): String {
        val model = Prefs.model.trim().ifEmpty { "gemini-3.8-flash" }
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent")
        val c = url.openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.connectTimeout = 20000
        c.readTimeout = 60000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("x-goog-api-key", key)
        val gen = JSONObject()
        if (json) gen.put("responseMimeType", "application/json")
        if (model.startsWith("gemini-3")) {
            // Gemini 3 family: no temperature, thinking is set with thinkingLevel.
            gen.put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
        } else {
            gen.put("temperature", 0.4)
            if (model.contains("2.5") && model.contains("flash")) {
                gen.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            }
        }
        val parts = JSONArray().put(JSONObject().put("text", prompt))
        if (imageB64 != null) {
            parts.put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", imageB64)))
        }
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            .put("generationConfig", gen)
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
