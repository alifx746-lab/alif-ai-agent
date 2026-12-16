package com.heyboys.agent

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var resumes by mutableIntStateOf(0)
    override fun onResume() { super.onResume(); resumes++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFFFFC857))
                else lightColorScheme(primary = Color(0xFF3D2C8D))
            MaterialTheme(colors) {
                var tab by remember { mutableIntStateOf(0) }
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding()) {
                        TabRow(tab) {
                            listOf("Assistant", "Connectors").forEachIndexed { i, name ->
                                Tab(tab == i, { tab = i }, text = { Text(name) })
                            }
                        }
                        if (tab == 0) Home(resumes) else Connectors()
                    }
                }
            }
        }
    }
}

@Composable
private fun Field(value: String, label: String, onChange: (String) -> Unit) =
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) })

@Composable
private fun Home(resumes: Int) {
    val c = LocalContext.current
    val store = remember { Store(c) }
    val scope = rememberCoroutineScope()
    var key by remember { mutableStateOf(store.apiKey) }
    var model by remember { mutableStateOf(store.model) }
    var lang by remember { mutableStateOf(store.language) }
    var command by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var asked by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { asked++ }
    fun open(action: String, own: Boolean = true) =
        c.startActivity(Intent(action, if (own) Uri.parse("package:${c.packageName}") else null))
    val mic = remember(resumes, asked) {
        ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) == 0
    }
    val overlay = remember(resumes) { Settings.canDrawOverlays(c) }
    val write = remember(resumes) { Settings.System.canWrite(c) }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Field(command, "Command (English or বাংলা)") { command = it }
            Button({ scope.launch { result = Agent.handle(c, command) } }, enabled = command.isNotBlank()) { Text("Run command") }
            Text(result)
        }
        item {
            OutlinedButton({
                ask.launch(if (Build.VERSION.SDK_INT >= 33)
                    arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
                else arrayOf(Manifest.permission.RECORD_AUDIO))
            }) { Text(if (mic) "Microphone: allowed" else "Allow microphone") }
            OutlinedButton({ open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION) }) {
                Text(if (overlay) "Overlay: allowed" else "Allow floating logo")
            }
            OutlinedButton({ open(Settings.ACTION_MANAGE_WRITE_SETTINGS) }) {
                Text(if (write) "Brightness control: allowed" else "Allow brightness control")
            }
            OutlinedButton({ open(Settings.ACTION_ACCESSIBILITY_SETTINGS, false) }) { Text("Accessibility settings") }
            if (Build.VERSION.SDK_INT >= 31)
                OutlinedButton({ open(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM) }) { Text("Allow exact alarms") }
        }
        item {
            Button({ ContextCompat.startForegroundService(c, Intent(c, VoiceService::class.java)) }, enabled = mic) {
                Text("Start listening")
            }
            TextButton({ c.stopService(Intent(c, VoiceService::class.java)) }) { Text("Stop listening") }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("en-US" to "English", "bn-BD" to "বাংলা").forEach { (code, name) ->
                    FilterChip(lang == code, { lang = code; store.language = code }, { Text(name) })
                }
            }
            Field(key, "Gemini API key") { key = it; store.apiKey = it }
            Field(model, "Gemini model") { model = it; store.model = it }
        }
    }
}

@Composable
private fun Connectors() {
    val c = LocalContext.current
    val store = remember { Store(c) }
    val apps = remember { Apps.installed(c) }
    var search by remember { mutableStateOf("") }
    var connected by remember { mutableStateOf(store.connectors) }
    var tasks by remember { mutableStateOf(store.tasks) }
    fun save(list: List<Connector>) { connected = list; store.connectors = list }
    fun remove(t: List<Task>) {
        t.forEach { Scheduler.cancel(c, it.id) }
        tasks = store.tasks - t.toSet()
        store.tasks = tasks
    }
    val shown = apps.filter { it.label.contains(search, true) }
        .sortedByDescending { a -> connected.any { it.pkg == a.pkg } }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item { Field(search, "Search apps") { search = it } }
        items(shown, key = { it.pkg }) { app ->
            val con = connected.find { it.pkg == app.pkg }
            Column(Modifier.padding(vertical = 6.dp)) {
                Toggle(app.label, con != null) { on ->
                    if (on) save(connected + Connector(app.pkg, app.label))
                    else {
                        save(connected.filter { it.pkg != app.pkg })
                        remove(store.tasks.filter { it.pkg == app.pkg })
                    }
                }
                if (con != null) {
                    fun update(n: Connector) = save(connected.map { if (it.pkg == n.pkg) n else it })
                    Toggle("Allow tap, type and scroll", con.automation) { update(con.copy(automation = it)) }
                    Field(con.rules, "Rules for the AI") { update(con.copy(rules = it)) }
                    var time by remember { mutableStateOf("") }
                    var cmd by remember { mutableStateOf("") }
                    var daily by remember { mutableStateOf(true) }
                    Field(cmd, "Scheduled command") { cmd = it }
                    Field(time, "Time, 24-hour (08:30)") { time = it }
                    Toggle("Repeat daily", daily) { daily = it }
                    val m = Regex("([01]?\\d|2[0-3]):([0-5]\\d)").matchEntire(time.trim())
                    Button({
                        val task = Task((System.currentTimeMillis() % 1_000_000_000).toInt(), app.pkg, cmd,
                            m!!.groupValues[1].toInt(), m.groupValues[2].toInt(), daily)
                        tasks = store.tasks + task
                        store.tasks = tasks
                        Scheduler.schedule(c, task)
                        cmd = ""; time = ""
                    }, enabled = m != null && cmd.isNotBlank()) { Text("Schedule task") }
                    tasks.filter { it.pkg == app.pkg }.forEach { t ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("%02d:%02d  %s".format(t.hour, t.minute, t.command), Modifier.weight(1f))
                            TextButton({ remove(listOf(t)) }) { Text("Delete") }
                        }
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}