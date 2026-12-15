package com.example.tiktoklikeassistant

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class CommentScrollAccessibilityService : AccessibilityService() {
    private var lastScrollAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!getSharedPreferences("comment_assistant", MODE_PRIVATE).getBoolean("scroll_assistant_running", false)) return
        val pkg = event?.packageName?.toString() ?: return
        if (pkg != "com.zhiliaoapp.musically" && pkg != "com.ss.android.ugc.trill") return
        if (SystemClock.elapsedRealtime() - lastScrollAt < 1200L) return

        val root = rootInActiveWindow ?: return
        val candidate = findCommentScrollable(root)
        if (candidate != null && candidate.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) {
            lastScrollAt = SystemClock.elapsedRealtime()
        }
    }

    private fun findCommentScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable && containsCommentLabel(node, 0)) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findCommentScrollable(child)
            if (found != null) return found
        }
        return null
    }

    private fun containsCommentLabel(node: AccessibilityNodeInfo, depth: Int): Boolean {
        if (depth > 5) return false
        val label = (node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")
        if (label.contains("评论") || label.contains("comments", ignoreCase = true)) return true
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsCommentLabel(child, depth + 1)) return true
        }
        return false
    }

    override fun onInterrupt() = Unit
}
