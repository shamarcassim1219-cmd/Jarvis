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
        Brain.init(this)
        setContent {
            JarvisTheme {
                val ctx = LocalContext.current
                var screen by remember {
                    mutableStateOf(if (Prefs.loggedIn && Prefs.apiKey.isNotBlank()) "home" else "welcome")
                }
                val perms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
                    if (res[Manifest.permission.RECORD_AUDIO] == true) Brain.start()
                    else Toast.makeText(
                        ctx,
                        tr("Microphone permission is needed.", "Microphone අවසරය ඕනේ.", "மைக்ரோஃபோன் அனுமதி தேவை."),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                BackHandler(enabled = screen == "settings" || screen == "history") { screen = "home" }
                when (screen) {
                    "welcome" -> WelcomeScreen { screen = "home" }
                    "settings" -> SettingsScreen(
                        onBack = { screen = "home" },
                        onLogout = { screen = "welcome" }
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
                                perms.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS))
                            }
                        }
                    )
                }
            }
        }
    }
}
