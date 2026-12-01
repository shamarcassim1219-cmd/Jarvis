package com.shamar.jarvis

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Prefs.init(this)
        History.init(this)
        Local.init(this)
        Memory.init(this)
        Shortcuts.init(this)
        Notes.init(this)
        Brain.init(this)
        if (Prefs.wake || Prefs.bubble) AssistService.sync(this)
        setContent {
            JarvisTheme {
                val ctx = LocalContext.current
                var screen by remember { mutableStateOf(if (Prefs.loggedIn) "home" else "login") }
                var pending by remember { mutableStateOf("") }
                val photoFile = remember { File(File(ctx.cacheDir, "photos").apply { mkdirs() }, "photo.jpg") }

                fun granted(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED

                val takePic = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
                    if (ok) Brain.startWithPhoto(photoFile)
                }

                fun launchCamera() {
                    if (Prefs.apiKey.isBlank() || Prefs.engine == "local") {
                        Toast.makeText(ctx, "Photos need the Gemini API key and the Cloud or Auto engine.", Toast.LENGTH_LONG).show()
                        return
                    }
                    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", photoFile)
                    takePic.launch(uri)
                }

                fun runAction(a: String) {
                    if (a == "camera") launchCamera() else Brain.start()
                }

                val perms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
                    if (granted(Manifest.permission.RECORD_AUDIO)) runAction(pending)
                    else Toast.makeText(ctx, "Microphone permission is needed.", Toast.LENGTH_SHORT).show()
                    pending = ""
                }

                fun go(action: String) {
                    val need = ArrayList<String>()
                    if (!granted(Manifest.permission.RECORD_AUDIO)) need.add(Manifest.permission.RECORD_AUDIO)
                    if (!granted(Manifest.permission.READ_CONTACTS) && !Prefs.askedContacts) {
                        need.add(Manifest.permission.READ_CONTACTS)
                        Prefs.markAskedContacts()
                    }
                    if (need.isEmpty()) {
                        runAction(action)
                    } else {
                        pending = action
                        perms.launch(need.toTypedArray())
                    }
                }

                BackHandler(enabled = screen == "settings" || screen == "history") { screen = "home" }
                when (screen) {
                    "login" -> LoginScreen { screen = "home" }
                    "settings" -> SettingsScreen(
                        onBack = { screen = "home" },
                        onLogout = { Brain.stop(); screen = "login" }
                    )
                    "history" -> HistoryScreen(onBack = { screen = "home" })
                    else -> HomeScreen(
                        onSettings = { screen = "settings" },
                        onHistory = { screen = "history" },
                        onCamera = {
                            if (Brain.active || Brain.state != VState.IDLE) Brain.stop()
                            go("camera")
                        },
                        onToggle = {
                            if (Brain.active || Brain.state != VState.IDLE) Brain.stop() else go("start")
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Brain.accOn = JarvisService.instance != null
    }
}
