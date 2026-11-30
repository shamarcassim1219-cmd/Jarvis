package com.shamar.jarvis

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Thin wrapper over the Gemini REST API. */
object Gemini {
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/models/"

    class ApiError(val code: Int, message: String) : Exception(message)

    private fun post(model: String, key: String, body: JSONObject, readTimeoutMs: Int): JSONObject {
        val c = URL(BASE + model + ":generateContent").openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 20000
            c.readTimeout = readTimeoutMs
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("x-goog-api-key", key)
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) throw ApiError(code, text.take(300))
            return JSONObject(text)
        } finally {
            c.disconnect()
        }
    }

    /**
     * Sends the recorded phrase (WAV) plus instructions. Gemini listens to the audio itself,
     * so Sinhala / Tamil / mixed speech is understood without the phone's recognizer.
     * Returns the model's JSON text.
     */
    fun understand(key: String, rules: String, context: String, wav: ByteArray): String {
        val parts = JSONArray()
            .put(JSONObject().put("text", context))
            .put(
                JSONObject().put(
                    "inlineData",
                    JSONObject().put("mimeType", "audio/wav")
                        .put("data", Base64.encodeToString(wav, Base64.NO_WRAP))
                )
            )
        val gen = JSONObject()
            .put("responseMimeType", "application/json")
            .put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", rules))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put("generationConfig", gen)
        val resp = post(Config.CHAT_MODEL, key, body, 60000)
        val ps = resp.getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts")
        val sb = StringBuilder()
        for (i in 0 until ps.length()) {
            val p = ps.getJSONObject(i)
            if (!p.optBoolean("thought", false)) sb.append(p.optString("text"))
        }
        return sb.toString().trim()
    }

    /** Text to natural speech (WAV bytes, 24 kHz mono). Works for Sinhala, Tamil and English. */
    fun speech(key: String, text: String): ByteArray {
        val resp = try {
            post(Config.TTS_MODEL, key, speechBody(text, false), 60000)
        } catch (e: ApiError) {
            // Older field layout for the voice name, in case the new one is rejected.
            if (e.code == 400) post(Config.TTS_MODEL, key, speechBody(text, true), 60000) else throw e
        }
        val ps = resp.getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts")
        for (i in 0 until ps.length()) {
            val p = ps.getJSONObject(i)
            val d = p.optJSONObject("inlineData") ?: p.optJSONObject("inline_data") ?: continue
            val data = d.optString("data")
            if (data.isNotEmpty()) return Base64.decode(data, Base64.DEFAULT)
        }
        throw RuntimeException("No audio in reply")
    }

    private fun speechBody(text: String, legacy: Boolean): JSONObject {
        val voiceCfg = if (legacy) {
            JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", Prefs.voice))
        } else {
            JSONObject().put("voice", Prefs.voice)
        }
        return JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", text)))
                )
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseModalities", JSONArray().put("AUDIO"))
                    .put("speechConfig", JSONObject().put("voiceConfig", voiceCfg))
            )
    }
}
