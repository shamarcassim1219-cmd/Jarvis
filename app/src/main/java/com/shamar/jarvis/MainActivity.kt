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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Prefs.init(this)
        History.init(this)
        Local.init(this)
        Brain.init(this)
        setContent {
            JarvisTheme {
                val ctx = LocalContext.current
                var screen by remember { mutableStateOf(if (Prefs.loggedIn) "home" else "login") }
                val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
                    if (ok) Brain.start()
                    else Toast.makeText(ctx, tr("Microphone අවසරය ඕනේ.", "Microphone permission is needed."), Toast.LENGTH_SHORT).show()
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
                        onToggle = {
                            if (Brain.active || Brain.state != VState.IDLE) {
                                Brain.stop()
                            } else if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                Brain.start()
                            } else {
                                mic.launch(Manifest.permission.RECORD_AUDIO)
                            }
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
