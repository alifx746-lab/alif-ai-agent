package com.nexora.ai

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

private val AppBg = Color(0xFF080D18)
private val Panel = Color(0xFF111A2A)
private val Panel2 = Color(0xFF17243A)
private val TextMain = Color(0xFFF2F5FF)
private val TextMuted = Color(0xFF91A0BA)
private val Accent = Color(0xFF8B9CFF)
private val Cyan = Color(0xFF55D6D0)
private val Border = Color(0xFF25334B)
private const val BACKEND_STATUS_URL = "https://alif-ai-agent-i8zm.onrender.com/api/status"
private const val OPENAI_VERIFY_URL = "https://alif-ai-agent-i8zm.onrender.com/api/connectors/openai/verify"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NexoraApp() }
    }
}

@Composable
fun NexoraApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedInfo by remember { mutableStateOf<String?>(null) }
    var showDailyEditor by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("nexora_daily_tasks", android.content.Context.MODE_PRIVATE) }
    var shortsTarget by remember { mutableIntStateOf(prefs.getInt("shorts_target", 0)) }
    var longTarget by remember { mutableIntStateOf(prefs.getInt("long_target", 0)) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent, secondary = Cyan, background = AppBg,
            surface = Panel, onBackground = TextMain, onSurface = TextMain
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = AppBg) {
            Scaffold(
                containerColor = AppBg,
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFF0D1523), tonalElevation = 0.dp) {
                        NavigationBarItem(selectedTab == 0, { selectedTab = 0 }, icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("Home") }, colors = navColors())
                        NavigationBarItem(selectedTab == 1, { selectedTab = 1; selectedInfo = "Agent workspace" }, icon = { Icon(Icons.Default.Hub, null) }, label = { Text("Agents") }, colors = navColors())
                        NavigationBarItem(selectedTab == 2, { selectedTab = 2; selectedInfo = "Connected apps" }, icon = { Icon(Icons.Default.Link, null) }, label = { Text("Connectors") }, colors = navColors())
                        NavigationBarItem(selectedTab == 3, { selectedTab = 3; selectedInfo = "Settings" }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Settings") }, colors = navColors())
                    }
                }
            ) { padding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (selectedTab == 2) {
                        item { DashboardTopBar { selectedInfo = "NEXORA AI profile" } }
                        item { SectionHeading("Connector Center", "সার্ভিস সংযোগের অবস্থা ও সেটআপ", "Home") { selectedTab = 0 } }
                        item { ConnectorCenter { name -> selectedInfo = name + " Connector" } }
                        item { FooterNote() }
                    } else {
                        item { DashboardTopBar { selectedInfo = "NEXORA AI profile" } }
                        item { WelcomeHero { selectedInfo = "AI Control Center" } }
                        item { OverviewSection() }
                        item { SectionHeading("Your AI workspace", "দুটি Agent, একটি স্মার্ট কন্ট্রোল সেন্টার", "সব দেখুন") { selectedTab = 1 } }
                        item { AgentCard("Shorts Agent", "Short-form video production", "আইডিয়া থেকে তৈরি ভিডিও—একটি নির্দিষ্ট workflow-তে।", Icons.Default.Bolt, Color(0xFFFFB86B), listOf("Idea", "Create", "Upload")) { selectedInfo = "Shorts Agent" } }
                        item { AgentCard("Long Video Agent", "Long-form video production", "Research, script, visuals, voiceover ও editing একসাথে সমন্বয়।", Icons.Default.Movie, Color(0xFF8D9CFF), listOf("Research", "Voice", "Editing")) { selectedInfo = "Long Video Agent" } }
                        item { SectionHeading("Connected apps", "তোমার workflow-এর সার্ভিসগুলো", "Manage") { selectedTab = 2 } }
                        item { ConnectorGrid { name -> selectedInfo = name + " Connector" } }
                        item { SectionHeading("Daily Task Control", "প্রতিদিনের Shorts ও Long Video লক্ষ্য", "Edit") { showDailyEditor = true } }
                        item { DailyTaskCard(shortsTarget, longTarget) { showDailyEditor = true } }
                        item { FooterNote() }
                    }
                }
            }
        }
        if (showDailyEditor) {
            DailyTaskEditor(shortsTarget, longTarget, { showDailyEditor = false }) { shorts, longs ->
                shortsTarget = shorts
                longTarget = longs
                prefs.edit().putInt("shorts_target", shorts).putInt("long_target", longs).apply()
                showDailyEditor = false
            }
        }
        selectedInfo?.let { info ->
            AlertDialog(
                onDismissRequest = { selectedInfo = null },
                containerColor = Panel2,
                titleContentColor = TextMain,
                textContentColor = TextMuted,
                title = { Text(info, fontWeight = FontWeight.Bold) },
                text = {
                    Text("এই অংশের বিস্তারিত কাজ ও ফিচার তোমার অনুমতি নিয়ে পরের ধাপে তৈরি করা হবে। এই Dashboard-এ এখনো কোনো Connector সংযুক্ত বা ভিডিও আপলোড চালু করা হয়নি।")
                },
                confirmButton = { TextButton(onClick = { selectedInfo = null }) { Text("ঠিক আছে") } }
            )
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Accent, selectedTextColor = TextMain,
    indicatorColor = Color(0xFF202D49), unselectedIconColor = TextMuted,
    unselectedTextColor = TextMuted
)

@Composable
private fun DashboardTopBar(onProfile: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(Color(0xFF788CFF), Color(0xFF43CFC7)))), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF07111E), modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("NEXORA", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
            Text("AI STUDIO  •  CREATOR OS", color = TextMuted, fontSize = 9.sp, letterSpacing = 1.1.sp)
        }
        Box(Modifier.size(42.dp).clip(CircleShape).background(Panel).border(1.dp, Border, CircleShape).clickable { onProfile() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Person, "Profile", tint = TextMain)
        }
    }
}

@Composable
private fun WelcomeHero(onOpen: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1B3155), Color(0xFF17213A), Color(0xFF172B38))))
            .border(1.dp, Color(0xFF344B70), RoundedCornerShape(26.dp))
            .clickable { onOpen() }.padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(color = Color(0x332ED4C7), shape = RoundedCornerShape(30.dp)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Cyan))
                    Spacer(Modifier.width(7.dp))
                    Text("CREATOR CONTROL CENTER", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFFB8C6FF))
        }
        Spacer(Modifier.height(18.dp))
        Text("Create more.\nManage smarter.", color = TextMain, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text("তোমার YouTube workflow-এর জন্য এক জায়গায় দুইটি AI Agent।", color = Color(0xFFB8C6DA), fontSize = 12.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Explore workspace", color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(7.dp))
            Icon(Icons.Default.ArrowForward, null, tint = Cyan, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun OverviewSection() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        MetricCard("ACTIVE AGENTS", "02", "Shorts + Long", Icons.Default.Hub, Accent, Modifier.weight(1f))
        MetricCard("AI CONNECTORS", "00/06", "Setup pending", Icons.Default.Link, Cyan, Modifier.weight(1f))
        MetricCard("TODAY'S VIDEOS", "00", "Not started", Icons.Default.PlayCircle, Color(0xFFFFB86B), Modifier.weight(1f))
    }
}

@Composable
private fun MetricCard(label: String, value: String, hint: String, icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp, Border, RoundedCornerShape(18.dp)).padding(12.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(13.dp))
        Text(value, color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .4.sp, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(hint, color = TextMuted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String, action: String, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
        TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 4.dp)) {
            Text(action, color = Accent, fontSize = 11.sp)
            Icon(Icons.Default.ChevronRight, null, tint = Accent, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun AgentCard(title: String, subtitle: String, description: String, icon: ImageVector, accent: Color, tags: List<String>, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Panel)
            .border(1.dp, Border, RoundedCornerShape(22.dp)).clickable { onClick() }.padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(accent.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = TextMuted, fontSize = 10.sp)
            }
            Surface(color = Color(0xFF293247), shape = RoundedCornerShape(20.dp)) {
                Text("SETUP", color = Color(0xFFFFC477), fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
            }
        }
        Spacer(Modifier.height(13.dp))
        Text(description, color = Color(0xFFB2BED2), fontSize = 11.sp, lineHeight = 17.sp)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            tags.forEach { tag ->
                Surface(color = Color(0xFF1C2940), shape = RoundedCornerShape(8.dp)) {
                    Text(tag, color = Color(0xFFB7C6E5), fontSize = 9.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.ArrowForward, "Open " + title, tint = accent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ConnectorGrid(onSelect: (String) -> Unit) {
    val apps = listOf(
        ConnectorItem("ChatGPT", Icons.Default.AutoAwesome, Color(0xFF6ED6B5)),
        ConnectorItem("Gemini", Icons.Default.Brightness5, Color(0xFF91A8FF)),
        ConnectorItem("Flow", Icons.Default.Movie, Color(0xFF72B7FF)),
        ConnectorItem("ElevenLabs", Icons.Default.Mic, Color(0xFFC5A1FF)),
        ConnectorItem("CapCut", Icons.Default.Movie, Color(0xFFE2E8F5)),
        ConnectorItem("Claude AI", Icons.Default.AutoAwesome, Color(0xFFD7A47B))
    )
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        apps.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                rowItems.forEach { app -> ConnectorCard(app, Modifier.weight(1f)) { onSelect(app.name) } }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private data class ConnectorItem(val name: String, val icon: ImageVector, val tint: Color)

@Composable
private fun ConnectorCard(item: ConnectorItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(15.dp)).background(Panel).border(1.dp, Border, RoundedCornerShape(15.dp))
            .clickable { onClick() }.padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(item.tint.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
            Icon(item.icon, null, tint = item.tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, color = TextMain, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("Not connected", color = TextMuted, fontSize = 8.sp)
        }
        Icon(Icons.Default.Add, "Connect " + item.name, tint = TextMuted, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun ProductionCard(onEdit: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).border(1.dp, Border, RoundedCornerShape(20.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Today's target", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Daily count এখনো সেট করা হয়নি", color = TextMuted, fontSize = 10.sp)
            }
            TextButton(onClick = onEdit) {
                Icon(Icons.Default.Tune, null, tint = Accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Set target", color = Accent, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TargetPill("Shorts", "—", Modifier.weight(1f), Color(0xFFFFB86B))
            TargetPill("Long videos", "—", Modifier.weight(1f), Accent)
        }
        Spacer(Modifier.height(13.dp))
        HorizontalDivider(color = Border)
        Spacer(Modifier.height(11.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, null, tint = TextMuted, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(7.dp))
            Text("কাজের সংখ্যা নির্ধারণ করলে এখানে অগ্রগতি দেখা যাবে।", color = TextMuted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun TargetPill(label: String, count: String, modifier: Modifier, tint: Color) {
    Row(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF19263B)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(tint))
        Spacer(Modifier.width(8.dp))
        Text(label, color = TextMuted, fontSize = 10.sp, modifier = Modifier.weight(1f))
        Text(count, color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun FooterNote() {
    Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Shield, null, tint = Color(0xFF5E718F), modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(6.dp))
        Text("NEXORA AI  •  YOU STAY IN CONTROL", color = Color(0xFF71819C), fontSize = 8.sp, letterSpacing = .8.sp)
    }
}


@Composable
private fun DailyTaskCard(shorts: Int, longs: Int, onEdit: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).border(1.dp, Border, RoundedCornerShape(20.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Daily production targets", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(if (shorts == 0 && longs == 0) "এখনো লক্ষ্য নির্ধারণ করা হয়নি" else "লক্ষ্য এই ডিভাইসে সংরক্ষিত", color = TextMuted, fontSize = 10.sp)
            }
            TextButton(onClick = onEdit) { Icon(Icons.Default.Edit, null, tint = Accent, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp)); Text("Edit", color = Accent) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TargetPill("Shorts / day", if (shorts == 0) "—" else shorts.toString(), Modifier.weight(1f), Color(0xFFFFB86B))
            TargetPill("Long / day", if (longs == 0) "—" else longs.toString(), Modifier.weight(1f), Accent)
        }
        Spacer(Modifier.height(12.dp))
        Text("এগুলো দৈনিক লক্ষ্য; স্বয়ংক্রিয় ভিডিও তৈরি বা আপলোড এখনো চালু নয়।", color = TextMuted, fontSize = 9.sp)
    }
}

@Composable
private fun DailyTaskEditor(initialShorts: Int, initialLong: Int, onDismiss: () -> Unit, onSave: (Int, Int) -> Unit) {
    var shortsText by remember { mutableStateOf(if (initialShorts == 0) "" else initialShorts.toString()) }
    var longText by remember { mutableStateOf(if (initialLong == 0) "" else initialLong.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel2,
        titleContentColor = TextMain,
        textContentColor = TextMuted,
        title = { Text("Set daily targets", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("প্রতিদিন কতটি ভিডিওর লক্ষ্য রাখবে তা লিখো। ০ দিলে সেই ধরনের লক্ষ্য বন্ধ থাকবে।", fontSize = 12.sp)
                OutlinedTextField(value = shortsText, onValueChange = { shortsText = it.filter(Char::isDigit); error = null }, label = { Text("Shorts per day") }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                OutlinedTextField(value = longText, onValueChange = { longText = it.filter(Char::isDigit); error = null }, label = { Text("Long videos per day") }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                error?.let { Text(it, color = Color(0xFFFF8A8A), fontSize = 11.sp) }
            }
        },
        confirmButton = { TextButton(onClick = {
            val shorts = shortsText.toIntOrNull()
            val longs = longText.toIntOrNull()
            if (shorts == null || longs == null || shorts > 100 || longs > 30) error = "সঠিক সংখ্যা দাও (Shorts সর্বোচ্চ ১০০, Long সর্বোচ্চ ৩০)।"
            else onSave(shorts, longs)
        }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ConnectorCenter(onSelect: (String) -> Unit) {
    var backendStatus by remember { mutableStateOf("Not tested") }
    var backendDetail by remember { mutableStateOf("Backend-এর সঙ্গে সংযোগ পরীক্ষা করো।") }
    var isChecking by remember { mutableStateOf(false) }
    var chatGptStatus by remember { mutableStateOf("Not verified") }
    var chatGptDetail by remember { mutableStateOf("OpenAI account configuration has not been checked yet.") }
    var isVerifyingChatGpt by remember { mutableStateOf(false) }
    val httpClient = remember { OkHttpClient() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    fun verifyChatGPT() {
        if (isVerifyingChatGpt) return
        isVerifyingChatGpt = true
        chatGptStatus = "Checking..."
        chatGptDetail = "OpenAI credentials are being verified securely by the backend."
        val request = Request.Builder().url(OPENAI_VERIFY_URL).get().build()
        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                mainHandler.post {
                    isVerifyingChatGpt = false
                    chatGptStatus = "Verification failed"
                    chatGptDetail = "Network request failed. Check your internet connection and try again."
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val code = response.code
                val body = response.use { it.body?.string().orEmpty() }
                val connected = response.isSuccessful && body.contains("\\"connected\\":true")
                mainHandler.post {
                    isVerifyingChatGpt = false
                    chatGptStatus = when {
                        connected -> "Connected"
                        code == 503 -> "Not configured"
                        code == 502 -> "Verification failed"
                        else -> "Not connected"
                    }
                    chatGptDetail = when {
                        connected -> "OpenAI API credentials verified successfully. No API key is stored in the app."
                        code == 503 -> "Add OPENAI_API_KEY to the Render backend environment, then verify again."
                        else -> "OpenAI verification returned HTTP $code. Check the backend configuration."
                    }
                }
            }
        })
    }

    val apps = listOf(
        ConnectorItem("ChatGPT", Icons.Default.AutoAwesome, Color(0xFF6ED6B5)),
        ConnectorItem("Gemini", Icons.Default.Brightness5, Color(0xFF91A8FF)),
        ConnectorItem("Flow", Icons.Default.Movie, Color(0xFF72B7FF)),
        ConnectorItem("ElevenLabs", Icons.Default.Mic, Color(0xFFC5A1FF)),
        ConnectorItem("CapCut", Icons.Default.Movie, Color(0xFFE2E8F5)),
        ConnectorItem("Claude AI", Icons.Default.AutoAwesome, Color(0xFFD7A47B))
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = Panel,
            shape = RoundedCornerShape(17.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, Border, RoundedCornerShape(17.dp))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Backend Connection", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(backendStatus, color = if (backendStatus == "Connected") Cyan else if (backendStatus == "Checking...") Accent else TextMuted, fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            isChecking = true
                            backendStatus = "Checking..."
                            backendDetail = "Backend থেকে Response অপেক্ষা করা হচ্ছে..."
                            val request = Request.Builder().url(BACKEND_STATUS_URL).get().build()
                            httpClient.newCall(request).enqueue(object : Callback {
                                override fun onFailure(call: Call, e: IOException) {
                                    mainHandler.post {
                                        isChecking = false
                                        backendStatus = "Disconnected"
                                        backendDetail = "Request ব্যর্থ: ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করো।"
                                    }
                                }

                                override fun onResponse(call: Call, response: Response) {
                                    val code = response.code
                                    val body = response.use { it.body?.string().orEmpty() }
                                    val connected = response.isSuccessful && body.contains("\"ok\":true")
                                    mainHandler.post {
                                        isChecking = false
                                        backendStatus = if (connected) "Connected" else "Disconnected"
                                        backendDetail = if (connected) {
                                            "Backend সচল • HTTP $code"
                                        } else {
                                            "Backend Response পাওয়া গেছে, কিন্তু প্রত্যাশিত Status নয় • HTTP $code"
                                        }
                                    }
                                }
                            })
                        },
                        enabled = !isChecking,
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color(0xFF07111E)),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(if (isChecking) "Checking..." else "Test", fontSize = 11.sp)
                    }
                }
                Text(backendDetail, color = TextMuted, fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
        apps.forEach { app ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Panel).border(1.dp, Border, RoundedCornerShape(17.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(app.tint.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
                    Icon(app.icon, null, tint = app.tint, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.name, color = TextMain, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        when (app.name) {
                            "CapCut" -> "Official integration unavailable"
                            "ChatGPT" -> chatGptStatus
                            else -> "Not connected • Setup required"
                        },
                        color = if (app.name == "ChatGPT" && chatGptStatus == "Connected") Cyan else TextMuted,
                        fontSize = 10.sp
                    )
                    if (app.name == "ChatGPT") {
                        Text(chatGptDetail, color = TextMuted, fontSize = 8.sp, lineHeight = 12.sp)
                    }
                }
                TextButton(
                    onClick = { if (app.name == "ChatGPT") verifyChatGPT() else onSelect(app.name) },
                    enabled = app.name != "ChatGPT" || !isVerifyingChatGpt
                ) {
                    Text(
                        if (app.name == "ChatGPT" && isVerifyingChatGpt) "Checking..." else if (app.name == "ChatGPT") "Verify" else "Connect",
                        color = Accent,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Surface(color = Color(0xFF19263B), shape = RoundedCornerShape(14.dp)) {
            Text("নোট: YouTube অ্যাকাউন্ট আলাদা YouTube OAuth Connector দিয়ে যুক্ত হবে। এই ছয়টি AI/Creator connector এখন catalog-এ আছে; provider authorization ও বাস্তব action আলাদাভাবে সম্পন্ন না হওয়া পর্যন্ত connected দেখানো হবে না। CapCut-এর verified official integration এখনো নেই।", color = TextMuted, fontSize = 10.sp, lineHeight = 16.sp, modifier = Modifier.padding(13.dp))
        }
    }
}
