package com.heyboys.agent

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Connector(val pkg: String, val label: String, val automation: Boolean = false, val rules: String = "")
data class Task(val id: Int, val pkg: String, val command: String, val hour: Int, val minute: Int, val daily: Boolean)

class Store(context: Context) {
    private val p = context.getSharedPreferences("heyboys", Context.MODE_PRIVATE)

    var apiKey: String
        get() = p.getString("key", "")!!
        set(v) = p.edit().putString("key", v.trim()).apply()
    var model: String
        get() = p.getString("model", "gemini-3.8-flash")!!
        set(v) = p.edit().putString("model", v.trim()).apply()
    var language: String
        get() = p.getString("lang", "en-US")!!
        set(v) = p.edit().putString("lang", v).apply()

    private fun read(name: String): List<JSONObject> {
        val a = JSONArray(p.getString(name, "[]"))
        return List(a.length()) { a.getJSONObject(it) }
    }
    private fun write(name: String, items: List<JSONObject>) =
        p.edit().putString(name, JSONArray(items).toString()).apply()

    var connectors: List<Connector>
        get() = read("connectors").map {
            Connector(it.getString("pkg"), it.getString("label"), it.getBoolean("auto"), it.getString("rules"))
        }
        set(v) = write("connectors", v.map {
            JSONObject().put("pkg", it.pkg).put("label", it.label).put("auto", it.automation).put("rules", it.rules)
        })

    var tasks: List<Task>
        get() = read("tasks").map {
            Task(it.getInt("id"), it.getString("pkg"), it.getString("cmd"), it.getInt("h"), it.getInt("m"), it.getBoolean("daily"))
        }
        set(v) = write("tasks", v.map {
            JSONObject().put("id", it.id).put("pkg", it.pkg).put("cmd", it.command)
                .put("h", it.hour).put("m", it.minute).put("daily", it.daily)
        })
}