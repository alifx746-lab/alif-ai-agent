package com.heyboys.agent

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.Settings

data class Action(val type: String, val value: String = "")
enum class Source { DIRECT, AI, SCHEDULED }

object Actions {
    fun run(c: Context, a: Action, source: Source): String = try {
        when (a.type) {
            "open_app" -> open(c, a.value, source)
            "volume" -> volume(c, a.value)
            "brightness" -> brightness(c, a.value)
            "torch" -> torch(c, a.value == "on")
            "wifi" -> show(c, if (android.os.Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS)
            "bluetooth" -> show(c, Settings.ACTION_BLUETOOTH_SETTINGS)
            "settings" -> show(c, Settings.ACTION_SETTINGS)
            "back", "home", "recents", "notifications" ->
                AutomationService.instance?.global(a.type) ?: "Turn on the accessibility service first"
            "click", "type", "scroll" -> automate(c, a)
            else -> "Unsupported action: ${a.type}"
        }
    } catch (e: Exception) {
        "${a.type} failed: ${e.message}"
    }

    private fun show(c: Context, action: String): String {
        c.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "Opened settings"
    }

    private fun open(c: Context, name: String, source: Source): String {
        val app = Apps.find(c, name) ?: return "No app found for $name"
        if (source == Source.SCHEDULED && Store(c).connectors.none { it.pkg == app.pkg })
            return "${app.label} is not connected"
        if (!Settings.canDrawOverlays(c) && source == Source.SCHEDULED) return "Allow the overlay permission first"
        val intent = c.packageManager.getLaunchIntentForPackage(app.pkg) ?: return "Cannot open ${app.label}"
        c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "Opening ${app.label}"
    }

    private fun volume(c: Context, v: String): String {
        val am = c.getSystemService(AudioManager::class.java)
        val s = AudioManager.STREAM_MUSIC
        val max = am.getStreamMaxVolume(s)
        val now = am.getStreamVolume(s)
        val level = when (v) {
            "up" -> now + max / 5
            "down" -> now - max / 5
            "mute" -> 0
            else -> (v.toInt() * max) / 100
        }.coerceIn(0, max)
        am.setStreamVolume(s, level, AudioManager.FLAG_SHOW_UI)
        return "Volume ${level * 100 / max}%"
    }

    private fun brightness(c: Context, v: String): String {
        if (!Settings.System.canWrite(c)) return "Allow Modify system settings first"
        val cr = c.contentResolver
        val key = Settings.System.SCREEN_BRIGHTNESS
        val now = Settings.System.getInt(cr, key, 128)
        val level = when (v) {
            "up" -> now + 50
            "down" -> now - 50
            else -> v.toInt() * 255 / 100
        }.coerceIn(5, 255)
        Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(cr, key, level)
        return "Brightness ${level * 100 / 255}%"
    }

    private fun torch(c: Context, on: Boolean): String {
        val cm = c.getSystemService(CameraManager::class.java)
        val id = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return "No flashlight"
        cm.setTorchMode(id, on)
        return if (on) "Flashlight on" else "Flashlight off"
    }

    /** Screen automation is enforced here: only in connected apps with automation enabled. */
    private fun automate(c: Context, a: Action): String {
        val service = AutomationService.instance ?: return "Turn on the accessibility service first"
        val current = service.rootInActiveWindow?.packageName?.toString()
        if (Store(c).connectors.none { it.pkg == current && it.automation })
            return "Automation is not allowed in this app"
        return service.perform(a)
    }
}