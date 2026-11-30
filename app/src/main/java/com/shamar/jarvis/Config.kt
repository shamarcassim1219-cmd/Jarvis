package com.shamar.jarvis

object Config {
    /** Understands speech (Sinhala / Tamil / English) and decides what to do. */
    const val CHAT_MODEL = "gemini-3.8-flash"

    /** Natural voice for replies (supports Sinhala and Tamil). */
    const val TTS_MODEL = "gemini-3.8-flash-tts"

    val VOICES = listOf("Kore", "Puck", "Zephyr", "Charon", "Aoede")
}
