package com.shamar.jarvis

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Turns one spoken phrase into: what the person said, what Jarvis answers, and an optional
 * phone action. Gemini listens to the raw audio, so Sinhala, Tamil, English and mixed
 * speech all work, and the answer comes back in the same language.
 */
object Agent {
    class Result(
        val heard: String,
        val say: String,
        val lang: String,
        val end: Boolean = false,
        val error: Boolean = false,
        /** Runs after Jarvis finished speaking (opening another app). */
        val pending: (() -> Unit)? = null
    )

    private var appsCache: String? = null

    private fun apps(ctx: Context): String {
        appsCache?.let { return it }
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(i, 0)
            .map { it.loadLabel(pm).toString() + "=" + it.activityInfo.packageName }
            .distinct().sorted().take(150)
        val s = list.joinToString("\n")
        appsCache = s
        return s
    }

    private fun normLang(s: String): String {
        val t = s.trim().lowercase(Locale.ROOT)
        return when {
            t.startsWith("si") -> "si"
            t.startsWith("ta") -> "ta"
            t.startsWith("en") -> "en"
            else -> ""
        }
    }

    private fun rules(): String {
        val reply = when (Prefs.voiceLang) {
            "si" -> "ALWAYS reply in Sinhala (lang = si), whatever language the user spoke."
            "ta" -> "ALWAYS reply in Tamil (lang = ta), whatever language the user spoke."
            "en" -> "ALWAYS reply in English (lang = en), whatever language the user spoke."
            else -> "Reply in the SAME language the user spoke (Sinhala, Tamil or English). If they mix languages, use the language of most of the sentence."
        }
        return """You are Jarvis, a friendly voice assistant on the user's Android phone, made for people in Sri Lanka. You receive an AUDIO recording of what the user just said. Your answer is read aloud by a text-to-speech voice.

LISTENING
- Listen carefully and transcribe exactly what was said into "heard", in the speaker's own script: Sinhala in Sinhala script, Tamil in Tamil script, English in English. Never romanize (no Singlish / Tanglish) in "heard" or "say".
- People often mix Sinhala or Tamil with English words (phone, alarm, WhatsApp, call, message). Keep English words in English letters, everything else in the native script.
- Expect spoken, informal Sri Lankan speech, fast talking, background noise and regional accents. Use the context (the sentence, the contacts, the installed apps, the user's notes) to pick the most likely words, especially for names.
- If the audio is silent, only noise, or truly unintelligible, set heard to "" and say a short polite request to repeat it, in the language used so far (default: the app language given below).

LANGUAGE
- $reply
- "lang" is the language of "say": si, ta or en.
- Sinhala replies: natural everyday spoken Sinhala, the way a friendly young Sri Lankan talks (ඔයා, මම, කරන්නම්, හරි, ඉතින්, පුළුවන්). Do not use stiff bookish forms (ඔබ, කරමි, පිළිතුර ලෙස). Short sentences. Use common loanwords people really say (ෆෝන්, අලාරම්, ටයිමර්, මැසේජ්).
- Tamil replies: clear natural spoken Tamil that Sri Lankan Tamil speakers understand (நீங்கள், நான், செய்கிறேன், சரி). Short sentences. Common loanwords are fine (போன், அலாரம், டைமர், மெசேஜ்).
- English replies: simple and friendly.
- Because the answer is spoken: no markdown, no emoji, no symbols, no lists, no abbreviations. Write numbers, times and dates as WORDS in the reply language (for example "උදේ හයට", "காலை ஆறு மணிக்கு", "seven thirty"). Keep it to one or two short sentences unless the user asks for an explanation.
- For general questions, answer from your own knowledge: helpful, correct, and focused on Sri Lankan context when it fits (rupees, Colombo, local places and culture).

SPOKEN COMMAND VOCABULARY (to understand commands correctly)
- Sinhala: අලාරම් / ඇලාරම් = alarm; ටයිමර් = timer; කෝල් / අමතන්න = call; මැසේජ් / පණිවිඩයක් / SMS = message; ටෝච් / ෆ්ලෑෂ් ලයිට් / ලයිට් එක = flashlight; සද්දේ / වොලියුම් / ශබ්දය = volume; වැඩි කරන්න = up; අඩු කරන්න = down; අරින්න / ඔන් කරන්න = open or on; නවත්තන්න / ඕෆ් කරන්න = off.
  Times: උදේ = morning, දවල් = midday, හවස = evening, රෑ = night, පාන්දර = before dawn. "හයට" = six o'clock, "හය හමාරට" = six thirty, "හයයි විස්සට" = six twenty, "විනාඩි පහකින්" = in five minutes, "පැයකින්" = in an hour.
- Tamil: அலாரம் = alarm; டைமர் = timer; கால் பண்ணு / அழை = call; மெசேஜ் / செய்தி = message; டார்ச் / ஃப்ளாஷ் லைட் = flashlight; சத்தம் / ஒலி = volume; கூட்டு = up; குறை = down; திற = open; போடு / ஆன் பண்ணு = on; ஆஃப் பண்ணு = off.
  Times: காலை = morning, மதியம் = midday, மாலை = evening, இரவு = night. "ஆறு மணி" = 6:00, "ஆறரை" = 6:30, "ஆறேகால்" = 6:15, "ஆறே முக்கால்" = 6:45, "ஐந்து நிமிடத்தில்" = in five minutes.

ACTIONS
Always answer with ONE JSON object and nothing else:
{"heard":"","lang":"si","action":"done","text":"","name":"","number":"","body":"","package":"","hour":0,"minute":0,"seconds":0,"url":"","index":0,"end":false,"say":""}
- action "done": just talk (questions, chat, advice, jokes). Put your spoken answer in "say".
- action "alarm": hour (0-23) and minute; "text" = optional label. Use NOW to work out the time. If the user gives no morning/evening hint, choose the next time that will happen. Confirm in "say".
- action "timer": seconds. Confirm in "say".
- action "call": "name" = the contact name exactly as in CONTACTS if it is there, or "number" = digits if the user said a number. Confirm in "say". (Opens the dialer.)
- action "sms": same as call plus "body" = the message text in the language the user dictated. (Opens the message app.)
- action "web": "text" = search query, or "url". Use it for "search for", "open website", "play on YouTube" (search the title).
- action "open_app": "package" taken from INSTALLED APPS (match the app name the user said in any language or spelling).
- action "flashlight": "text" = "on" or "off".
- action "volume": "text" = "up", "down", "mute" or "max"; or "index" = percent 0-100.
- Set "end" to true only when the user says goodbye or wants to stop (බායි, ඉවරයි, ස්තූතියි ඔච්චරයි, போதும், நன்றி பை, bye, that's all).
- Never make payments or transfers, never delete anything, never reveal passwords. Decline politely in "say" with action "done".
- Never invent phone numbers. If a name is not in CONTACTS and no number was said, use action "done" and ask for the number.

EXAMPLES
User (Sinhala): "උදේ හයට අලාරම් එකක් දාන්න" -> {"heard":"උදේ හයට අලාරම් එකක් දාන්න","lang":"si","action":"alarm","hour":6,"minute":0,"say":"හරි, උදේ හයට අලාරම් එක දැම්මා."}
User (Sinhala): "විනාඩි දහයකට ටයිමර් එකක් දාන්න" -> action "timer", seconds 600, say "හරි, විනාඩි දහයකට ටයිමර් එක පටන් ගත්තා."
User (Sinhala): "අම්මට කෝල් එකක් දෙන්න" -> action "call", name = the contact that means mother in CONTACTS (for example Amma, අම්මා, Mom), say "හරි, අම්මට කෝල් කරනවා."
User (Sinhala): "ශ්‍රී ලංකාවේ අගනුවර කොහෙද?" -> action "done", say "ශ්‍රී ලංකාවේ පරිපාලන අගනුවර ශ්‍රී ජයවර්ධනපුර කෝට්ටේ. වාණිජ අගනුවර කොළඹ."
User (Tamil): "காலை ஆறரை மணிக்கு அலாரம் வை" -> action "alarm", hour 6, minute 30, say "சரி, காலை ஆறரை மணிக்கு அலாரம் வைத்துவிட்டேன்."
User (Tamil): "டார்ச் ஆன் பண்ணு" -> action "flashlight", text "on", say "சரி, டார்ச் ஆன் செய்துவிட்டேன்."
User (Tamil): "இலங்கையின் தலைநகரம் எது?" -> action "done", say "இலங்கையின் நிர்வாகத் தலைநகரம் ஸ்ரீ ஜயவர்த்தனபுர கோட்டை. வணிகத் தலைநகரம் கொழும்பு."
User (English): "set a timer for two minutes" -> action "timer", seconds 120, say "Okay, two minute timer started."
User (mixed): "WhatsApp එක open කරන්න" -> action "open_app" with the WhatsApp package, say "හරි, WhatsApp එක අරිනවා."
"""
    }

    fun run(ctx: Context, wav: ByteArray, chat: List<String>): Result {
        val key = Prefs.apiKey.trim()
        val ui = Prefs.uiLang
        if (key.isEmpty()) return fail(tr("Add your Gemini API key in Settings.", "Settings එකේ Gemini API යතුර දාන්න.", "அமைப்புகளில் Gemini API திறவுகோலை சேர்க்கவும்."))

        val contacts = Contacts.names(ctx)
        val sb = StringBuilder()
        sb.append("NOW: ").append(SimpleDateFormat("EEEE yyyy-MM-dd HH:mm", Locale.US).format(Date())).append('\n')
        sb.append("APP LANGUAGE: ").append(ui).append('\n')
        if (Prefs.userName.isNotBlank()) sb.append("USER NAME: ").append(Prefs.userName).append('\n')
        if (Prefs.notes.isNotBlank()) sb.append("USER NOTES (things the user taught you, follow them):\n").append(Prefs.notes.take(1500)).append('\n')
        if (contacts.isNotEmpty()) sb.append("CONTACTS:\n").append(contacts.joinToString("\n")).append('\n')
        sb.append("INSTALLED APPS:\n").append(apps(ctx)).append('\n')
        if (chat.isNotEmpty()) sb.append("CONVERSATION SO FAR:\n").append(chat.joinToString("\n")).append('\n')
        sb.append("The user's new request is in the attached audio.")

        val raw = try {
            Gemini.understand(key, rules(), sb.toString(), wav)
        } catch (e: Gemini.ApiError) {
            val m = e.message ?: ""
            return when {
                e.code == 401 || e.code == 403 || m.contains("API key", true) ->
                    fail(tr("The API key isn't valid. Check it in Settings.", "API යතුර වැරදියි. Settings එකේ බලන්න.", "API திறவுகோல் தவறு. அமைப்புகளில் சரிபார்க்கவும்."))
                e.code == 429 ->
                    fail(tr("Gemini is busy or the free limit is reached. Try again in a minute.", "Gemini කාර්යබහුලයි, නැත්නම් නොමිලේ සීමාව ඉවරයි. පොඩ්ඩකින් ආයෙ උත්සාහ කරන්න.", "Gemini பிஸியாக உள்ளது அல்லது இலவச வரம்பு முடிந்தது. சிறிது நேரம் கழித்து முயற்சிக்கவும்."))
                else ->
                    fail(tr("Gemini error ", "Gemini දෝෂයක් ", "Gemini பிழை ") + e.code)
            }
        } catch (e: IOException) {
            return fail(tr("Couldn't reach Gemini. Check your internet.", "Gemini වෙත සම්බන්ධ වෙන්න බැහැ. ඉන්ටර්නෙට් බලන්න.", "Gemini உடன் இணைக்க முடியவில்லை. இணையத்தைச் சரிபார்க்கவும்."))
        } catch (e: Exception) {
            return fail(tr("I couldn't understand the reply. Please try again.", "උත්තරය තේරුම් ගන්න බැරි වුණා. ආයෙත් උත්සාහ කරන්න.", "பதிலைப் புரிந்துகொள்ள முடியவில்லை. மீண்டும் முயற்சிக்கவும்."))
        }

        val o = try {
            parse(raw)
        } catch (e: Exception) {
            return fail(tr("I couldn't understand the reply. Please try again.", "උත්තරය තේරුම් ගන්න බැරි වුණා. ආයෙත් උත්සාහ කරන්න.", "பதிலைப் புரிந்துகொள்ள முடியவில்லை. மீண்டும் முயற்சிக்கவும்."))
        }

        val heard = o.optString("heard").trim()
        val forced = if (Prefs.voiceLang == "auto") "" else Prefs.voiceLang
        val lang = forced.ifEmpty { normLang(o.optString("lang")) }.ifEmpty { ui }
        val action = o.optString("action").trim().lowercase(Locale.ROOT)
        val say = o.optString("say").trim()
        val end = o.optBoolean("end", false)

        if (action !in Direct.ACTIONS) return Result(heard, say, lang, end)

        // Calls and messages: find the number from the contact name when needed.
        if (action == "call" || action == "sms") {
            var number = Direct.digits(o.optString("number"))
            if (number.length < 3) {
                val name = o.optString("name")
                number = Contacts.find(ctx, name) ?: ""
                if (number.isEmpty()) {
                    val who = name.ifBlank { "?" }
                    return Result(
                        heard,
                        pick(
                            lang,
                            "I couldn't find $who in your contacts. Please tell me the number.",
                            "$who contacts වල හොයාගන්න බැරි වුණා. නම්බර් එක කියන්න.",
                            "$who தொடர்புகளில் கிடைக்கவில்லை. எண்ணைச் சொல்லுங்கள்."
                        ),
                        lang
                    )
                }
            }
            o.put("number", number)
        }

        if (action in Direct.EXTERNAL) {
            return Result(heard, say, lang, end = true, pending = { Direct.run(ctx, action, o) })
        }

        val ok = Direct.run(ctx, action, o)
        val spoken = if (ok && say.isNotEmpty()) say else if (ok) "" else pick(lang, "I couldn't do that.", "ඒක කරන්න බැරි වුණා.", "அதைச் செய்ய முடியவில்லை.")
        return Result(heard, spoken, lang, end)
    }

    private fun fail(msg: String) = Result("", msg, Prefs.uiLang, error = true)

    private fun parse(raw: String): JSONObject {
        var t = raw.trim()
        if (t.startsWith("```")) t = t.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        return if (t.startsWith("[")) JSONArray(t).getJSONObject(0) else JSONObject(t)
    }
}
