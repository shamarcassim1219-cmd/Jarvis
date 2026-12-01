package com.shamar.jarvis

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import java.io.File
import java.io.FileOutputStream

/** Runs a Gemma .task model fully on the phone (no internet, no API key). */
object Local {
    var ready by mutableStateOf(false); private set
    var importing by mutableStateOf(false); private set
    var copiedMb by mutableStateOf(0); private set
    var error by mutableStateOf(""); private set

    private var llm: LlmInference? = null

    private fun modelFile(ctx: Context) = File(ctx.applicationContext.filesDir, "model.task")

    fun init(ctx: Context) {
        ready = modelFile(ctx).exists()
    }

    @Synchronized
    fun generate(ctx: Context, prompt: String): String {
        var engine = llm
        if (engine == null) {
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(modelFile(ctx).absolutePath)
                .setMaxTokens(1024)
                .build()
            engine = LlmInference.createFromOptions(ctx.applicationContext, options)
            llm = engine
        }
        return engine!!.generateResponse(prompt)
    }

    @Synchronized
    fun release() {
        try { llm?.close() } catch (e: Throwable) {}
        llm = null
    }

    fun import(ctx: Context, uri: Uri) {
        if (importing) return
        importing = true
        error = ""
        copiedMb = 0
        val app = ctx.applicationContext
        Thread {
            try {
                release()
                val dest = modelFile(app)
                val tmp = File(app.filesDir, "model.tmp")
                val input = app.contentResolver.openInputStream(uri) ?: throw RuntimeException("Can't open the file")
                input.use { src ->
                    FileOutputStream(tmp).use { out ->
                        val buf = ByteArray(1 shl 20)
                        var total = 0L
                        while (true) {
                            val n = src.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            total += n
                            copiedMb = (total shr 20).toInt()
                        }
                    }
                }
                if (dest.exists()) dest.delete()
                tmp.renameTo(dest)
                ready = dest.exists()
            } catch (e: Exception) {
                error = e.message ?: "Import failed"
                ready = modelFile(app).exists()
            }
            importing = false
        }.start()
    }

    fun remove(ctx: Context) {
        release()
        modelFile(ctx).delete()
        ready = false
    }
}
