@file:OptIn(ExperimentalMaterial3Api::class)

package com.shamar.jarvis

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DarkColors = darkColorScheme(
    primary = Color(0xFF22D3EE), onPrimary = Color(0xFF00363D),
    secondary = Color(0xFF8B5CF6), onSecondary = Color.White,
    background = Color(0xFF0A0E1A), onBackground = Color(0xFFE8ECF5),
    surface = Color(0xFF131A2B), onSurface = Color(0xFFE8ECF5),
    surfaceVariant = Color(0xFF1B2440), onSurfaceVariant = Color(0xFFA9B4CC),
    error = Color(0xFFFF6B6B), onError = Color.White, outline = Color(0xFF3A4668)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0891B2), onPrimary = Color.White,
    secondary = Color(0xFF7C3AED), onSecondary = Color.White,
    background = Color(0xFFF4F6FB), onBackground = Color(0xFF111827),
    surface = Color.White, onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE6EAF4), onSurfaceVariant = Color(0xFF4B5563),
    error = Color(0xFFDC2626), onError = Color.White, outline = Color(0xFFC3CBDD)
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    val dark = when (Prefs.theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    SideEffect {
        val w = (view.context as Activity).window
        val ctl = WindowCompat.getInsetsController(w, view)
        ctl.isAppearanceLightStatusBars = !dark
        ctl.isAppearanceLightNavigationBars = !dark
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}

@Composable
fun LoginScreen(onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val activity = LocalContext.current as Activity
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().background(cs.background).systemBarsPadding().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Orb(VState.IDLE, Modifier.size(220.dp))
        Spacer(Modifier.height(24.dp))
        Text("Jarvis", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
        Spacer(Modifier.height(8.dp))
        Text(
            tr("ඔයාගේ ෆෝන් එකේ AI සහායකයා", "Your AI assistant on your phone"),
            color = cs.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))
        if (err.isNotEmpty()) {
            Text(err, color = cs.error, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 12.dp))
        }
        Button(
            onClick = {
                busy = true
                err = ""
                scope.launch {
                    val e = Auth.signIn(activity)
                    busy = false
                    if (e == null) onDone() else err = e
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, cs.outline),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White, contentColor = Color(0xFF1F1F1F),
                disabledContainerColor = Color.White, disabledContentColor = Color(0xFF777777)
            )
        ) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFF4285F4)), contentAlignment = Alignment.Center) {
                Text("G", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                if (busy) tr("රැඳී සිටින්න…", "Please wait…") else tr("Google සමඟ ඉදිරියට යන්න", "Continue with Google"),
                fontWeight = FontWeight.SemiBold
            )
        }
        TextButton(onClick = { Prefs.login(tr("අමුත්තා", "Guest"), ""); onDone() }) {
            Text(tr("දැනට මඟහරින්න", "Skip for now"), color = cs.onSurfaceVariant)
        }
    }
}

@Composable
fun HomeScreen(onSettings: () -> Unit, onHistory: () -> Unit, onCamera: () -> Unit, onToggle: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val s = Brain.state
    val running = s != VState.IDLE
    val status = when (s) {
        VState.IDLE -> tr("පටන් ගන්න බොත්තම ඔබන්න", "Tap start to talk")
        VState.LISTENING -> tr("සවන් දෙනවා…", "Listening…")
        VState.THINKING -> tr("හිතනවා…", "Thinking…")
        VState.SPEAKING -> tr("කතා කරනවා…", "Speaking…")
    }

    Column(
        Modifier.fillMaxSize().background(cs.background).systemBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Jarvis", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
                val name = Prefs.userName
                if (name.isNotEmpty()) {
                    Text(tr("ආයුබෝවන්, ", "Hello, ") + name, fontSize = 14.sp, color = cs.onSurfaceVariant)
                }
            }
            IconButton(onClick = onHistory) {
                Icon(Icons.Rounded.History, contentDescription = "History", tint = cs.onSurfaceVariant)
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = cs.onSurfaceVariant)
            }
        }

        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Orb(s, Modifier.size(230.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            status, color = cs.primary, fontSize = 18.sp, fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        if (Brain.heard.isNotEmpty() || Brain.reply.isNotEmpty() || Brain.steps.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().heightIn(max = 170.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface)
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (Brain.heard.isNotEmpty()) {
                        Text(tr("ඔයා", "You"), fontSize = 12.sp, color = cs.onSurfaceVariant)
                        Text(Brain.heard, color = cs.onSurface)
                    }
                    for (st in Brain.steps) {
                        Text(st, fontSize = 12.sp, color = cs.onSurfaceVariant)
                    }
                    if (Brain.reply.isNotEmpty()) {
                        Text("Jarvis", fontSize = 12.sp, color = cs.primary)
                        Text(Brain.reply, color = cs.onSurface)
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (!Brain.accOn) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant)
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = cs.secondary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        tr("ෆෝන් එක පාලනය කරන්න Accessibility සක්‍රිය කරන්න.", "Turn on Accessibility to let Jarvis control the phone."),
                        modifier = Modifier.weight(1f), fontSize = 13.sp, color = cs.onSurfaceVariant
                    )
                    TextButton(onClick = { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                        Text(tr("සක්‍රිය", "Enable"))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
        Button(
            onClick = onCamera,
            modifier = Modifier.size(60.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = cs.secondary, contentColor = cs.onSecondary)
        ) {
            Icon(Icons.Rounded.PhotoCamera, contentDescription = "Ask about a photo")
        }
        Spacer(Modifier.width(12.dp))
        Button(
            onClick = onToggle,
            modifier = Modifier.weight(1f).height(60.dp),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (running) cs.error else cs.primary,
                contentColor = if (running) cs.onError else cs.onPrimary
            )
        ) {
            Icon(if (running) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text(
                if (running) tr("නවත්තන්න", "Stop") else tr("කතා කිරීම පටන් ගන්න", "Start talking"),
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold
            )
        }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Section(title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = cs.primary)
                Spacer(Modifier.width(10.dp))
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = cs.onSurface)
            }
            content()
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onLogout: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val activity = ctx as Activity
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) Local.import(ctx, uri)
    }
    val pickNote = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) Notes.import(ctx, uri)
    }
    val svcPerms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        AssistService.sync(ctx)
    }
    fun enableService() {
        val need = ArrayList<String>()
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            need.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (need.isEmpty()) AssistService.sync(ctx) else svcPerms.launch(need.toTypedArray())
    }

    Column(Modifier.fillMaxSize().background(cs.background).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
            }
            Text(tr("සැකසුම්", "Settings"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Section(tr("ගිණුම", "Account"), Icons.Rounded.Person) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) {
                        Text(
                            Prefs.userName.firstOrNull()?.uppercase() ?: "J",
                            color = cs.onPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(Prefs.userName, fontWeight = FontWeight.Medium, color = cs.onSurface)
                        if (Prefs.userEmail.isNotEmpty()) {
                            Text(Prefs.userEmail, fontSize = 13.sp, color = cs.onSurfaceVariant)
                        }
                    }
                }
                Button(
                    onClick = {
                        scope.launch {
                            Auth.signOut(activity)
                            Prefs.logout()
                            onLogout()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("ඉවත් වන්න (Logout)", "Log out"))
                }
            }

            Section(tr("", "Voice language"), Icons.Rounded.Language) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice("Sinhala", Prefs.lang == "si") { Prefs.updateLang("si") }
                    Choice("English", Prefs.lang == "en") { Prefs.updateLang("en") }
                }
                Text(
                    tr("මේක Jarvis කතා කරන භාෂාවත්, ඔයා කතා කරන භාෂාවත් වෙනස් කරනවා.", "The language you speak and Jarvis answers in. The app itself stays in English."),
                    fontSize = 12.sp, color = cs.onSurfaceVariant
                )
            }

            Section("Voice speed", Icons.Rounded.Mic) {
                Slider(value = Prefs.speed, onValueChange = { Prefs.updateSpeed(it) }, valueRange = 0.6f..1.6f)
                Text("%.1fx".format(Prefs.speed), fontSize = 13.sp, color = cs.onSurfaceVariant)
            }

            Section(tr("පෙනුම", "Appearance"), Icons.Rounded.Palette) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice(tr("සුදු", "Light"), Prefs.theme == "light") { Prefs.updateTheme("light") }
                    Choice(tr("කළු", "Dark"), Prefs.theme == "dark") { Prefs.updateTheme("dark") }
                    Choice(tr("පද්ධතිය", "System"), Prefs.theme == "system") { Prefs.updateTheme("system") }
                }
            }

            Section(tr("AI මාදිලිය (Agent)", "AI model (Agent)"), Icons.Rounded.SmartToy) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice("3.8 Flash", Prefs.model == "gemini-3.8-flash") { Prefs.updateModel("gemini-3.8-flash") }
                    Choice("3.7 Flash", Prefs.model == "gemini-3.7-flash") { Prefs.updateModel("gemini-3.7-flash") }
                    Choice("3.6 Flash", Prefs.model == "gemini-3.6-flash") { Prefs.updateModel("gemini-3.6-flash") }
                }
                OutlinedTextField(
                    value = Prefs.model, onValueChange = { Prefs.updateModel(it) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(tr("Model නම", "Model name")) }
                )
            }

            Section("Personalise", Icons.Rounded.Person) {
                OutlinedTextField(
                    value = Prefs.assistantName, onValueChange = { Prefs.updateAssistantName(it) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Assistant name") }
                )
                OutlinedTextField(
                    value = Prefs.callMe, onValueChange = { Prefs.updateCallMe(it) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text("What should it call you?") }
                )
                OutlinedTextField(
                    value = Prefs.style, onValueChange = { Prefs.updateStyle(it) },
                    minLines = 3, modifier = Modifier.fillMaxWidth(),
                    label = { Text("How should it talk and behave?") }
                )
                Text(
                    "Example: Be funny and brief. Explain things like I'm a beginner. If you change the assistant name, the wake word changes too.",
                    fontSize = 12.sp, color = cs.onSurfaceVariant
                )
            }

            Section("Memory", Icons.Rounded.History) {
                if (Memory.items.isEmpty()) {
                    Text(
                        "Nothing remembered yet. Say: 'Remember that my sister's name is Nimali.'",
                        fontSize = 13.sp, color = cs.onSurfaceVariant
                    )
                }
                for (m in Memory.items.toList()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(m, modifier = Modifier.weight(1f), fontSize = 14.sp, color = cs.onSurface)
                        TextButton(onClick = { Memory.remove(m) }) { Text("Delete") }
                    }
                }
                if (Memory.items.isNotEmpty()) {
                    TextButton(onClick = { Memory.clear() }) { Text("Clear all memory") }
                }
            }

            Section("My shortcuts", Icons.Rounded.Settings) {
                if (Shortcuts.items.isEmpty()) {
                    Text(
                        "No shortcuts yet. Say: 'When I say going home, set a timer for 20 minutes.'",
                        fontSize = 13.sp, color = cs.onSurfaceVariant
                    )
                }
                for (sc in Shortcuts.items.toList()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(sc.trigger + "  →  " + sc.body, modifier = Modifier.weight(1f), fontSize = 14.sp, color = cs.onSurface)
                        TextButton(onClick = { Shortcuts.remove(sc.trigger) }) { Text("Delete") }
                    }
                }
            }

            Section("Notes (text files)", Icons.Rounded.Language) {
                val status = if (Notes.busy) "Reading the file…"
                else if (Notes.names.isEmpty()) "No notes added"
                else Notes.names.size.toString() + " file(s), " + Notes.totalKb + " KB"
                Text(status, color = cs.onSurface)
                if (Notes.error.isNotEmpty()) Text(Notes.error, color = cs.error, fontSize = 12.sp)
                for (n in Notes.names.toList()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(n, modifier = Modifier.weight(1f), fontSize = 14.sp, color = cs.onSurface)
                        TextButton(onClick = { Notes.remove(ctx, n) }) { Text("Remove") }
                    }
                }
                Button(
                    onClick = { pickNote.launch(arrayOf("*/*")) },
                    enabled = !Notes.busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add a text file (.txt, .md)") }
                Text(
                    "Jarvis finds the parts of your files that match your question and answers from them. Only plain text files work (not PDF or Word).",
                    fontSize = 12.sp, color = cs.onSurfaceVariant
                )
            }

            Section("Always-on assistant", Icons.Rounded.Mic) {
                SwitchRow("Wake word 'Hey Jarvis'", Prefs.wake) { on ->
                    Prefs.updateWake(on)
                    if (on) enableService() else AssistService.sync(ctx)
                }
                SwitchRow("Floating button", Prefs.bubble) { on ->
                    if (on && !Settings.canDrawOverlays(ctx)) {
                        Toast.makeText(ctx, "Allow 'Display over other apps' for Jarvis, then switch this on again.", Toast.LENGTH_LONG).show()
                        ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName)))
                    } else {
                        Prefs.updateBubble(on)
                        if (on) enableService() else AssistService.sync(ctx)
                    }
                }
                Text(
                    "The wake word listens in the background (a notification stays visible) and uses more battery. The wake word works in English. Some phones also need 'Display pop-up windows while running in the background' allowed for the floating button.",
                    fontSize = 12.sp, color = cs.onSurfaceVariant
                )
            }

            Section("AI engine", Icons.Rounded.SmartToy) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice("Auto", Prefs.engine == "auto") { Prefs.updateEngine("auto") }
                    Choice("Cloud (Gemini)", Prefs.engine == "cloud") { Prefs.updateEngine("cloud") }
                    Choice("On-device", Prefs.engine == "local") { Prefs.updateEngine("local") }
                }
                Text(
                    "Auto uses Gemini and switches to the on-device model when Gemini isn't available. On-device mode can chat but cannot control the phone screen. Simple commands (flashlight, volume, timer, alarm, open app, time) work offline in every mode.",
                    fontSize = 12.sp, color = cs.onSurfaceVariant
                )
            }

            Section("On-device model", Icons.Rounded.SmartToy) {
                val status = if (Local.importing) "Importing… " + Local.copiedMb + " MB"
                else if (Local.ready) "Model installed" else "No model installed"
                Text(status, color = cs.onSurface)
                if (Local.error.isNotEmpty()) Text(Local.error, color = cs.error, fontSize = 12.sp)
                Button(
                    onClick = { pick.launch(arrayOf("*/*")) },
                    enabled = !Local.importing,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Choose model file (.task)") }
                if (Local.ready && !Local.importing) {
                    TextButton(onClick = { Local.remove(ctx) }) { Text("Remove model") }
                }
                Text(
                    "First download a Gemma .task model (for example Gemma 3 1B int4) from the litert-community page on Hugging Face, then pick it here. Small models are weak in Sinhala.",
                    fontSize = 12.sp, color = cs.onSurfaceVariant
                )
            }

            Section("Gemini API key", Icons.Rounded.Key) {
                OutlinedTextField(
                    value = Prefs.apiKey, onValueChange = { Prefs.updateApiKey(it) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text("API key") }
                )
                Text("aistudio.google.com", fontSize = 12.sp, color = cs.onSurfaceVariant)
            }

            Section(tr("ෆෝන් පාලනය", "Phone control"), Icons.Rounded.Accessibility) {
                Text(
                    if (Brain.accOn) tr("Accessibility සක්‍රියයි.", "Accessibility is on.")
                    else tr("Accessibility සක්‍රිය කරලා නැහැ.", "Accessibility is off."),
                    color = cs.onSurface
                )
                Button(
                    onClick = { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(tr("Accessibility සැකසුම් විවෘත කරන්න", "Open Accessibility settings")) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val fmt = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }
    Column(Modifier.fillMaxSize().background(cs.background).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
            }
            Text("History", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = cs.onBackground, modifier = Modifier.weight(1f))
            TextButton(onClick = { History.clear() }) { Text("Clear") }
        }
        if (History.items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No conversations yet.", color = cs.onSurfaceVariant)
            }
        } else {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (x in History.items) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cs.surface)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(fmt.format(Date(x.time)), fontSize = 12.sp, color = cs.onSurfaceVariant)
                            Text("You", fontSize = 12.sp, color = cs.onSurfaceVariant)
                            Text(x.you, color = cs.onSurface)
                            Text("Jarvis", fontSize = 12.sp, color = cs.primary)
                            Text(x.jarvis, color = cs.onSurface)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
