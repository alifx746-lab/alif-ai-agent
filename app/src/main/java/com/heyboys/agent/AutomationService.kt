package com.heyboys.agent

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class AutomationService : AccessibilityService() {
    companion object { var instance: AutomationService? = null }

    override fun onServiceConnected() { instance = this }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    fun global(name: String): String {
        performGlobalAction(when (name) {
            "back" -> GLOBAL_ACTION_BACK
            "home" -> GLOBAL_ACTION_HOME
            "recents" -> GLOBAL_ACTION_RECENTS
            else -> GLOBAL_ACTION_NOTIFICATIONS
        })
        return name
    }

    private fun find(n: AccessibilityNodeInfo?, test: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (n == null) return null
        if (test(n)) return n
        for (i in 0 until n.childCount) find(n.getChild(i), test)?.let { return it }
        return null
    }

    fun perform(a: Action): String {
        val root = rootInActiveWindow ?: return "Screen not readable"
        val ok = when (a.type) {
            "click" -> {
                var node = find(root) {
                    "${it.text ?: ""} ${it.contentDescription ?: ""}".contains(a.value, ignoreCase = true)
                }
                while (node != null && !node.isClickable) node = node.parent
                node?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            "type" -> find(root) { it.isEditable }?.performAction(
                AccessibilityNodeInfo.ACTION_SET_TEXT,
                Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, a.value) })
            else -> find(root) { it.isScrollable }?.performAction(
                if (a.value == "up") AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                else AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        }
        return if (ok == true) "Done: ${a.type}" else "Could not ${a.type} ${a.value}"
    }
}