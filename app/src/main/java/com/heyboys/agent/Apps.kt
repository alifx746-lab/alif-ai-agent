package com.heyboys.agent

import android.content.Context
import android.content.Intent
import java.text.Normalizer

data class AppInfo(val label: String, val pkg: String)

fun norm(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFC)
    .map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("")
    .replace(Regex("[^\\p{L}\\p{M}\\p{N} ]"), " ").replace(Regex("\\s+"), " ").trim()

object Apps {
    private val aliases = mapOf(
        "ইউটিউব" to "youtube", "হোয়াটসঅ্যাপ" to "whatsapp", "ফেসবুক" to "facebook",
        "মেসেঞ্জার" to "messenger", "ক্যামেরা" to "camera", "ক্রোম" to "chrome",
        "ম্যাপ" to "maps", "জিমেইল" to "gmail", "গ্যালারি" to "gallery", "বিকাশ" to "bkash",
        "ক্যালকুলেটর" to "calculator", "ইনস্টাগ্রাম" to "instagram", "ঘড়ি" to "clock"
    ).mapKeys { norm(it.key) }

    fun installed(c: Context): List<AppInfo> {
        val pm = c.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(main, 0)
            .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
    }

    fun find(c: Context, spoken: String): AppInfo? {
        val q = norm(spoken).let { aliases[it] ?: it }.replace(" ", "")
        if (q.isEmpty()) return null
        return installed(c).map { it to score(q, norm(it.label).replace(" ", "")) }
            .maxByOrNull { it.second }?.takeIf { it.second >= 0.65 }?.first
    }

    private fun score(q: String, label: String): Double {
        if (q == label) return 1.0
        if (q.length >= 3 && label.contains(q)) return 0.85
        var row = IntArray(label.length + 1) { it }
        for (i in 1..q.length) {
            val next = IntArray(label.length + 1)
            next[0] = i
            for (j in 1..label.length) {
                val cost = if (q[i - 1] == label[j - 1]) 0 else 1
                next[j] = minOf(next[j - 1] + 1, row[j] + 1, row[j - 1] + cost)
            }
            row = next
        }
        return 1.0 - row[label.length].toDouble() / maxOf(q.length, label.length)
    }
}