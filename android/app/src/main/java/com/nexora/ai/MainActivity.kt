package com.nexora.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NexoraApp() }
    }
}

@Composable
fun NexoraApp() {
    var prompt by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("আপনার AI সহকারী প্রস্তুত") }
    var messages by remember { mutableStateOf(listOf("NEXORA: স্বাগতম! Hybrid AI সংযোগ কনফিগার হলে আমি উত্তর দিতে পারব।")) }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF7C9CFF), background = Color(0xFF080D18),
        surface = Color(0xFF121B2B), onSurface = Color(0xFFEAF0FF)
    )) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
            Column(Modifier.fillMaxSize().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF8CA8FF), modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("NEXORA AI", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text("HYBRID PERSONAL AGENT", color = Color(0xFF91A3C5), fontSize = 10.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    AssistChip(onClick = { status = "Backend সংযোগ এখনো কনফিগার করা হয়নি" }, label = { Text("OFFLINE") })
                }
                Spacer(Modifier.height(26.dp))
                Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF182B50), Color(0xFF111827))), RoundedCornerShape(24.dp)).padding(22.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Hub, null, tint = Color(0xFF8CA8FF), modifier = Modifier.size(54.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Your unified AI brain", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text(status, color = Color(0xFFB4C2DC), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("QUICK TOOLS", color = Color(0xFF91A3C5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickTool("Voice", Icons.Default.Mic, Modifier.weight(1f)) { status = "Voice module: implementation pending" }
                    QuickTool("Vision", Icons.Default.Visibility, Modifier.weight(1f)) { status = "Vision module: implementation pending" }
                    QuickTool("Memory", Icons.Default.Psychology, Modifier.weight(1f)) { status = "Memory module: implementation pending" }
                }
                Spacer(Modifier.height(18.dp))
                Text("CONVERSATION", color = Color(0xFF91A3C5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
                    items(messages) { msg ->
                        Text(msg, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).background(Color(0xFF121B2B), RoundedCornerShape(12.dp)).padding(12.dp), color = Color(0xFFEAF0FF))
                    }
                }
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("বাংলায় নির্দেশ লিখুন…") }, maxLines = 3)
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    if (prompt.isNotBlank()) {
                        messages = messages + "আপনি: $prompt" + "NEXORA: Backend সংযোগ যুক্ত হওয়ার পর আমি এই অনুরোধ প্রক্রিয়া করব।"
                        prompt = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Send, null); Spacer(Modifier.width(8.dp)); Text("Send") }
            }
        }
    }
}

@Composable
private fun QuickTool(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(8.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null)
            Text(label, fontSize = 11.sp)
        }
    }
}
