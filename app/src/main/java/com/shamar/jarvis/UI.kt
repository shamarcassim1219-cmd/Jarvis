@file:OptIn(ExperimentalMaterial3Api::class)

package com.shamar.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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

fun openVoiceSettings(ctx: android.content.Context) {
    try {
        ctx.startActivity(Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        try {
            ctx.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (x: Exception) {
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun LangChoices() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Choice("සිංහල", Prefs.uiLang == "si") { Prefs.updateUiLang("si") }
        Choice("தமிழ்", Prefs.uiLang == "ta") { Prefs.updateUiLang("ta") }
        Choice("English", Prefs.uiLang == "en") { Prefs.updateUiLang("en") }
    }
}

@Composable
private fun KeyField(value: String, onChange: (String) -> Unit, show: Boolean, onToggle: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(tr("Gemini API key", "Gemini API යතුර", "Gemini API திறவுகோல்")) },
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = onToggle) {
                Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null)
            }
        }
    )
}

@Composable
fun WelcomeScreen(onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(Prefs.userName) }
    var key by remember { mutableStateOf(Prefs.apiKey) }
    var show by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(cs.background).systemBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Orb(VState.IDLE, Modifier.size(160.dp))
        Spacer(Modifier.height(16.dp))
        Text("Jarvis", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
        Spacer(Modifier.height(6.dp))
        Text(
            tr(
                "Your voice assistant in Sinhala, Tamil and English",
                "සිංහල, දෙමළ, ඉංග්‍රීසි හඬින් වැඩ කරන ඔයාගේ සහායකයා",
                "சிங்களம், தமிழ், ஆங்கிலத்தில் உங்கள் குரல் உதவியாளர்"
            ),
            color = cs.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        LangChoices()
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = name, onValueChange = { name = it }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Your name (optional)", "ඔයාගේ නම (අවශ්‍ය නැහැ)", "உங்கள் பெயர் (விருப்பம்)")) }
        )
        Spacer(Modifier.height(12.dp))
        KeyField(key, { key = it }, show) { show = !show }
        Spacer(Modifier.height(6.dp))
        Text(
            tr(
                "Get a free key at aistudio.google.com/apikey",
                "නොමිලේ යතුරක් ගන්න: aistudio.google.com/apikey",
                "இலவச திறவுகோல்: aistudio.google.com/apikey"
            ),
            fontSize = 12.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                Prefs.updateApiKey(key)
                Prefs.login(name)
                onDone()
            },
            enabled = key.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(tr("Get started", "ආරම්භ කරන්න", "தொடங்குங்கள்"), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        }
    }
}

@Composable
fun HomeScreen(onSettings: () -> Unit, onHistory: () -> Unit, onToggle: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val s = Brain.state
    val running = s != VState.IDLE
    val status = when (s) {
        VState.IDLE -> tr("Tap start to talk", "කතා කරන්න පටන් ගන්න බොත්තම ඔබන්න", "பேச தொடங்கு பொத்தானை அழுத்தவும்")
        VState.LISTENING -> tr("Listening…", "සවන් දෙනවා…", "கேட்கிறேன்…")
        VState.THINKING -> tr("Thinking…", "හිතනවා…", "யோசிக்கிறேன்…")
        VState.SPEAKING -> tr("Speaking…", "කතා කරනවා…", "பேசுகிறேன்…")
    }

    Column(
        Modifier.fillMaxSize().background(cs.background).systemBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Jarvis", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
                val name = Prefs.userName
                if (name.isNotEmpty()) {
                    Text(tr("Hello, ", "ආයුබෝවන්, ", "வணக்கம், ") + name, fontSize = 14.sp, color = cs.onSurfaceVariant)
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

        if (Brain.heard.isNotEmpty() || Brain.reply.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface)
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (Brain.heard.isNotEmpty()) {
                        Text(tr("You", "ඔයා", "நீங்கள்"), fontSize = 12.sp, color = cs.onSurfaceVariant)
                        Text(Brain.heard, color = cs.onSurface)
                    }
                    if (Brain.reply.isNotEmpty()) {
                        Text("Jarvis", fontSize = 12.sp, color = cs.primary)
                        Text(Brain.reply, color = cs.onSurface)
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (Brain.notice.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant)
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = cs.secondary)
                    Spacer(Modifier.width(10.dp))
                    Text(Brain.notice, modifier = Modifier.weight(1f), fontSize = 13.sp, color = cs.onSurfaceVariant)
                    TextButton(onClick = { openVoiceSettings(ctx) }) {
                        Text(tr("Open", "විවෘත කරන්න", "திற"))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Button(
            onClick = onToggle,
            modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (running) cs.error else cs.primary,
                contentColor = if (running) cs.onError else cs.onPrimary
            )
        ) {
            Icon(if (running) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text(
                if (running) tr("Stop", "නවත්තන්න", "நிறுத்து") else tr("Start talking", "කතා කරන්න", "பேசுங்கள்"),
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold
            )
        }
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
fun SettingsScreen(onBack: () -> Unit, onLogout: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current

    var confirmLogout by remember { mutableStateOf(false) }
    var keyDraft by remember { mutableStateOf(Prefs.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var keySaved by remember { mutableStateOf(false) }
    var notesDraft by remember { mutableStateOf(Prefs.notes) }
    var notesSaved by remember { mutableStateOf(false) }
    var contactsOk by remember { mutableStateOf(Contacts.allowed(ctx)) }
    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        contactsOk = ok
    }

    Column(Modifier.fillMaxSize().background(cs.background).systemBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
            }
            Text(tr("Settings", "සැකසුම්", "அமைப்புகள்"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ---- Account + logout
            Section(tr("Account", "ගිණුම", "கணக்கு"), Icons.Rounded.Person) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) {
                        Text(
                            Prefs.userName.firstOrNull()?.uppercase() ?: "J",
                            color = cs.onPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    OutlinedTextField(
                        value = Prefs.userName, onValueChange = { Prefs.updateName(it) },
                        singleLine = true, modifier = Modifier.weight(1f),
                        label = { Text(tr("Name", "නම", "பெயர்")) }
                    )
                }
                Button(
                    onClick = { confirmLogout = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Log out", "ඉවත් වන්න (Logout)", "வெளியேறு (Logout)"))
                }
            }

            // ---- API key with Save
            Section("Gemini API key", Icons.Rounded.Key) {
                KeyField(keyDraft, { keyDraft = it; keySaved = false }, showKey) { showKey = !showKey }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = {
                            Prefs.updateApiKey(keyDraft)
                            keyDraft = Prefs.apiKey
                            keySaved = true
                            Toast.makeText(ctx, tr("API key saved", "API යතුර සුරැකුවා", "API திறவுகோல் சேமிக்கப்பட்டது"), Toast.LENGTH_SHORT).show()
                        },
                        enabled = keyDraft.isNotBlank() && keyDraft.trim() != Prefs.apiKey
                    ) { Text(tr("Save", "සුරකින්න", "சேமி")) }
                    Spacer(Modifier.width(12.dp))
                    if (keySaved || (keyDraft.isNotBlank() && keyDraft.trim() == Prefs.apiKey)) {
                        Text(tr("Saved ✓", "සුරැකුවා ✓", "சேமிக்கப்பட்டது ✓"), color = cs.primary, fontSize = 14.sp)
                    }
                }
                Text("aistudio.google.com/apikey", fontSize = 12.sp, color = cs.onSurfaceVariant)
            }

            // ---- Languages
            Section(tr("Language", "භාෂාව", "மொழி"), Icons.Rounded.Translate) {
                Text(tr("App language", "ඇප් භාෂාව", "செயலி மொழி"), fontSize = 13.sp, color = cs.onSurfaceVariant)
                LangChoices()
                Text(tr("Voice language", "හඬ භාෂාව", "குரல் மொழி"), fontSize = 13.sp, color = cs.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice(tr("Auto", "ස්වයංක්‍රීය", "தானாக"), Prefs.voiceLang == "auto") { Prefs.updateVoiceLang("auto") }
                    Choice("සිංහල", Prefs.voiceLang == "si") { Prefs.updateVoiceLang("si") }
                    Choice("தமிழ்", Prefs.voiceLang == "ta") { Prefs.updateVoiceLang("ta") }
                    Choice("English", Prefs.voiceLang == "en") { Prefs.updateVoiceLang("en") }
                }
                Text(
                    tr(
                        "Auto: Jarvis understands Sinhala, Tamil and English and answers in the language you speak.",
                        "ස්වයංක්‍රීය: සිංහල, දෙමළ, ඉංග්‍රීසි තේරුම් අරන්, ඔයා කතා කරන භාෂාවෙන්ම Jarvis උත්තර දෙනවා.",
                        "தானாக: சிங்களம், தமிழ், ஆங்கிலம் புரிந்துகொண்டு, நீங்கள் பேசும் மொழியிலேயே Jarvis பதில் சொல்லும்."
                    ),
                    fontSize = 12.sp, color = cs.onSurfaceVariant
                )
            }

            // ---- Voice
            Section(tr("Voice", "හඬ", "குரல்"), Icons.Rounded.RecordVoiceOver) {
                Text(tr("Speed", "වේගය", "வேகம்"), fontSize = 13.sp, color = cs.onSurfaceVariant)
                Slider(value = Prefs.speed, onValueChange = { Prefs.updateSpeed(it) }, valueRange = 0.6f..1.6f)
                Text("%.1fx".format(Locale.US, Prefs.speed), fontSize = 13.sp, color = cs.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (v in Config.VOICES) Choice(v, Prefs.voice == v) { Prefs.updateVoice(v) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("Use the phone's own voice", "ෆෝන් එකේ හඬ භාවිතා කරන්න", "போனின் சொந்த குரலைப் பயன்படுத்து"),
                        modifier = Modifier.weight(1f), color = cs.onSurface
                    )
                    Switch(checked = Prefs.phoneVoice, onCheckedChange = { Prefs.updatePhoneVoice(it) })
                }
                OutlinedButton(onClick = { Brain.testVoice() }, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("Test voice", "හඬ පරීක්ෂා කරන්න", "குரலைச் சோதி"))
                }
            }

            // ---- Teach Jarvis
            Section(tr("Teach Jarvis", "ජාර්විස්ට උගන්වන්න", "ஜார்விஸுக்கு கற்றுக்கொடுங்கள்"), Icons.Rounded.School) {
                Text(
                    tr(
                        "Write names, nicknames, words or habits Jarvis should remember. Example: Amma is saved as 'Mom' in my contacts. Call me Machan.",
                        "ජාර්විස් මතක තියාගන්න ඕන නම්, ආදර නම්, වචන ලියන්න. උදා: අම්මා කියන්නේ contacts වල 'Mom' කියලා save කරලා තියෙන කෙනා.",
                        "ஜார்விஸ் நினைவில் வைக்க வேண்டிய பெயர்கள், செல்லப்பெயர்கள், சொற்களை எழுதுங்கள். எ.கா: அம்மா என்பது contacts இல் 'Mom' என்று சேமிக்கப்பட்டவர்."
                    ),
                    fontSize = 12.sp, color = cs.onSurfaceVariant
                )
                OutlinedTextField(
                    value = notesDraft, onValueChange = { notesDraft = it.take(1500); notesSaved = false },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
                    minLines = 4
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { Prefs.updateNotes(notesDraft.trim()); notesSaved = true },
                        enabled = notesDraft.trim() != Prefs.notes
                    ) { Text(tr("Save", "සුරකින්න", "சேமி")) }
                    Spacer(Modifier.width(12.dp))
                    if (notesSaved || notesDraft.trim() == Prefs.notes) {
                        if (Prefs.notes.isNotEmpty()) Text(tr("Saved ✓", "සුරැකුවා ✓", "சேமிக்கப்பட்டது ✓"), color = cs.primary, fontSize = 14.sp)
                    }
                }
            }

            // ---- Contacts
            Section(tr("Contacts", "Contacts", "தொடர்புகள்"), Icons.Rounded.Contacts) {
                Text(
                    tr(
                        "Lets Jarvis call or text people by name.",
                        "නමින් call / SMS කරන්න Jarvis ට ඉඩ දෙනවා.",
                        "பெயரைச் சொல்லி அழைக்க / SMS அனுப்ப அனுமதிக்கும்."
                    ),
                    fontSize = 13.sp, color = cs.onSurfaceVariant
                )
                if (contactsOk) {
                    Text(tr("Allowed ✓", "ඉඩ දීලා ✓", "அனுமதிக்கப்பட்டது ✓"), color = cs.primary)
                } else {
                    Button(onClick = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Allow contacts", "Contacts වලට ඉඩ දෙන්න", "தொடர்புகளை அனுமதி"))
                    }
                }
            }

            // ---- Appearance
            Section(tr("Appearance", "පෙනුම", "தோற்றம்"), Icons.Rounded.Palette) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice(tr("Light", "සුදු", "வெளிச்சம்"), Prefs.theme == "light") { Prefs.updateTheme("light") }
                    Choice(tr("Dark", "කළු", "இருள்"), Prefs.theme == "dark") { Prefs.updateTheme("dark") }
                    Choice(tr("System", "පද්ධතිය", "சாதனம்"), Prefs.theme == "system") { Prefs.updateTheme("system") }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text(tr("Log out?", "ඉවත් වෙනවාද?", "வெளியேறவா?")) },
            text = {
                Text(
                    tr(
                        "This removes your name, API key, notes and history from this phone.",
                        "ඔයාගේ නම, API යතුර, සටහන් සහ ඉතිහාසය මේ ෆෝන් එකෙන් මකනවා.",
                        "உங்கள் பெயர், API திறவுகோல், குறிப்புகள் மற்றும் வரலாறு இந்த போனிலிருந்து நீக்கப்படும்."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    Brain.stop()
                    Brain.clearChat()
                    History.clear()
                    Prefs.logout()
                    onLogout()
                }) { Text(tr("Log out", "ඉවත් වන්න", "வெளியேறு"), color = cs.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text(tr("Cancel", "අවලංගුයි", "ரத்து")) }
            }
        )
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
            Text(
                tr("History", "ඉතිහාසය", "வரலாறு"), fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = cs.onBackground, modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { History.clear() }) { Text(tr("Clear", "මකන්න", "அழி")) }
        }
        if (History.items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    tr("No conversations yet.", "තවම සංවාද නැහැ.", "இன்னும் உரையாடல்கள் இல்லை."),
                    color = cs.onSurfaceVariant
                )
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
                            Text(tr("You", "ඔයා", "நீங்கள்"), fontSize = 12.sp, color = cs.onSurfaceVariant)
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
