package com.heyboys.agent

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Agent {
    suspend fun handle(c: Context, command: String, scheduled: Boolean = false): String {
        val direct = if (scheduled) null else parse(command)
        if (direct != null && (direct.type != "open_app" || Apps.find(c, direct.value) != null))
            return Actions.run(c, direct, Source.DIRECT)
        return try {
            val plan = withContext(Dispatchers.IO) { ask(c, command) }
            val list = plan.getJSONArray("actions")
            val results = mutableListOf<String>()
            for (i in 0 until minOf(list.length(), 6)) {
                val o = list.getJSONObject(i)
                results += Actions.run(c, Action(o.getString("type"), o.optString("value")),
                    if (scheduled) Source.SCHEDULED else Source.AI)
                delay(1500)
            }
            (listOf(plan.optString("reply")) + results).filter { it.isNotBlank() }.joinToString("\n")
        } catch (e: Exception) {
            "AI request failed: ${e.message}"
        }
    }

    /** Offline commands in English and Bengali. */
    fun parse(raw: String): Action? {
        val t = norm(raw)
        if (" and " in t || norm(" এবং ") in " $t ") return null
        val words = t.split(" ")
        fun has(vararg k: String) = k.any { norm(it) in t }
        val off = "off" in words || has("বন্ধ", "অফ")
        val number = Regex("\\d+").find(t)?.value
        val level = number ?: when {
            has("up", "increase", "বাড়াও", "বাড়াও") -> "up"
            has("down", "decrease", "lower", "কমাও") -> "down"
            else -> null
        }
        if (has("flashlight", "torch", "টর্চ", "ফ্ল্যাশলাইট")) return Action("torch", if (off) "off" else "on")
        if (has("volume", "ভলিউম", "আওয়াজ")) {
            if (has("mute", "মিউট")) return Action("volume", "mute")
            return level?.let { Action("volume", it) }
        }
        if (has("brightness", "ব্রাইটনেস", "উজ্জ্বলতা")) return level?.let { Action("brightness", it) }
        if (has("wifi", "wi fi", "ওয়াইফাই")) return Action("wifi")
        if (has("bluetooth", "ব্লুটুথ")) return Action("bluetooth")
        val exact = mapOf("back" to "back", "go back" to "back", "পেছনে যাও" to "back",
            "home" to "home", "go home" to "home", "হোমে যাও" to "home",
            "recent apps" to "recents", "notifications" to "notifications", "নোটিফিকেশন" to "notifications",
            "settings" to "settings", "open settings" to "settings", "সেটিংস খোলো" to "settings")
        exact.entries.firstOrNull { norm(it.key) == t }?.let { return Action(it.value) }
        val prefix = Regex("^(open|launch|start|${norm("ওপেন")}) ")
        val suffix = Regex(" (${listOf("খোলো", "খুলো", "খুলুন", "খোল", "চালু করো", "চালু কর", "ওপেন করো", "ওপেন কর", "open").joinToString("|") { norm(it) }})$")
        if (!prefix.containsMatchIn(t) && !suffix.containsMatchIn(t)) return null
        val name = t.replace(prefix, "").replace(suffix, "")
            .removeSuffix(" app").removeSuffix(" " + norm("অ্যাপ")).trim()
        return Action("open_app", name)
    }

    private fun ask(c: Context, command: String): JSONObject {
        val store = Store(c)
        require(store.apiKey.isNotBlank()) { "add your Gemini API key in the app" }
        val rules = store.connectors.joinToString("\n") {
            "- ${it.label}: automation=${it.automation}; rules=${it.rules.ifBlank { "none" }}"
        }
        val prompt = """
            You control an Android phone. Turn the command (English or Bengali) into actions.
            Values: open_app=exact installed label; volume=up|down|mute|0-100; brightness=up|down|0-100;
            torch=on|off; scroll=up|down; click=visible text; type=text to enter; others empty.
            Obey the user's per-app rules. Never make payments, delete data or send messages unless
            the command explicitly asks. If unsure or impossible, return no actions and explain in reply.
            Reply in the command's language.
            Installed apps: ${Apps.installed(c).joinToString { it.label }}
            Connected apps:
            $rules
            Command: $command
        """.trimIndent()
        val string = JSONObject().put("type", "STRING")
        val types = JSONArray("open_app,volume,brightness,torch,wifi,bluetooth,settings,back,home,recents,notifications,click,type,scroll".split(","))
        val action = JSONObject().put("type", "OBJECT")
            .put("properties", JSONObject().put("type", JSONObject().put("type", "STRING").put("enum", types)).put("value", string))
            .put("required", JSONArray().put("type"))
        val schema = JSONObject().put("type", "OBJECT")
            .put("properties", JSONObject().put("reply", string).put("actions", JSONObject().put("type", "ARRAY").put("items", action)))
            .put("required", JSONArray().put("reply").put("actions"))
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("responseSchema", schema))
        val con = URL("https://generativelanguage.googleapis.com/v1beta/models/${store.model}:generateContent")
            .openConnection() as HttpURLConnection
        try {
            con.requestMethod = "POST"
            con.connectTimeout = 15000
            con.readTimeout = 45000
            con.doOutput = true
            con.setRequestProperty("Content-Type", "application/json")
            con.setRequestProperty("x-goog-api-key", store.apiKey)
            con.outputStream.use { it.write(body.toString().toByteArray()) }
            check(con.responseCode == 200) { "HTTP ${con.responseCode}" }
            val parts = JSONObject(con.inputStream.bufferedReader().use { it.readText() })
                .getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
            return JSONObject((0 until parts.length()).joinToString("") { parts.getJSONObject(it).optString("text") })
        } finally {
            con.disconnect()
        }
    }
}