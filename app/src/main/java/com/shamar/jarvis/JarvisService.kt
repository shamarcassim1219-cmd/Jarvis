package com.shamar.jarvis

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class JarvisService : AccessibilityService() {
    companion object { @Volatile var instance: JarvisService? = null }

    private val nodes = ArrayList<AccessibilityNodeInfo>()
    private var scrollNode: AccessibilityNodeInfo? = null

    override fun onServiceConnected() { instance = this; Brain.accOn = true }
    override fun onUnbind(intent: Intent?): Boolean { instance = null; Brain.accOn = false; return super.onUnbind(intent) }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun readScreen(): String {
        nodes.clear()
        scrollNode = null
        val root = rootInActiveWindow ?: return "(screen empty)"
        val sb = StringBuilder()
        walk(root, sb)
        return sb.toString()
    }

    private fun walk(n: AccessibilityNodeInfo, sb: StringBuilder) {
        val t = n.text?.toString() ?: ""
        val d = n.contentDescription?.toString() ?: ""
        if (n.isScrollable && scrollNode == null) scrollNode = n
        if (t.isNotEmpty() || d.isNotEmpty() || n.isClickable || n.isEditable) {
            sb.append("[").append(nodes.size).append("] ")
            if (n.isEditable) sb.append("(input) ") else if (n.isClickable) sb.append("(button) ")
            sb.append(t).append(" ").append(d).append("\n")
            nodes.add(n)
        }
        for (i in 0 until n.childCount) n.getChild(i)?.let { walk(it, sb) }
    }

    fun click(i: Int): Boolean {
        var n: AccessibilityNodeInfo? = nodes.getOrNull(i)
        while (n != null && !n.isClickable) n = n.parent
        return n?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
    }

    fun type(i: Int, text: String): Boolean {
        val n = nodes.getOrNull(i) ?: return false
        n.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val b = Bundle()
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)
    }

    fun scroll(down: Boolean): Boolean {
        val a = if (down) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        return scrollNode?.performAction(a) ?: false
    }

    fun back() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun home() = performGlobalAction(GLOBAL_ACTION_HOME)

    fun openApp(pkg: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        return true
    }

    fun bringToFront() {
        val i = Intent(this, MainActivity::class.java)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        startActivity(i)
    }
}
