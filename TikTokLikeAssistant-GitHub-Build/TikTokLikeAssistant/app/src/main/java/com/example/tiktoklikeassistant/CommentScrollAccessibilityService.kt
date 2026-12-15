package com.example.tiktoklikeassistant

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.graphics.Path
import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.accessibilityservice.GestureDescription

class CommentScrollAccessibilityService : AccessibilityService() {
    private var lastActionAt = 0L
    private var lastStatusAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        val info = serviceInfo
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
            AccessibilityEvent.TYPE_VIEW_SCROLLED or
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
        info.notificationTimeout = 150
        serviceInfo = info
        saveStatus("无障碍服务已连接")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val prefs = getSharedPreferences("comment_assistant", MODE_PRIVATE)
        if (!prefs.getBoolean("scroll_assistant_running", false)) return

        val root = rootInActiveWindow ?: return
        val activePackage = root.packageName?.toString()
            ?: event?.packageName?.toString()
        if (activePackage != "com.zhiliaoapp.musically" &&
            activePackage != "com.ss.android.ugc.trill") return

        val now = SystemClock.elapsedRealtime()
        if (now - lastActionAt < 1800L) return

        val markerBounds = findCommentMarker(root, 0) ?: run {
            updateStatusThrottled("已连接 TikTok，正在等待评论面板")
            return
        }

        val display = resources.displayMetrics
        val width = display.widthPixels
        val height = display.heightPixels
        val x = (width / 2).toFloat()
        val startY = (height * 0.90f).coerceAtMost((height - 40).toFloat())
        val endY = (markerBounds.bottom + height * 0.12f)
            .coerceAtLeast(height * 0.52f)
            .coerceAtMost(height * 0.78f)

        if (startY - endY < 100f) {
            updateStatusThrottled("已找到评论标题，但评论列表区域无法确定")
            return
        }

        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 420))
            .build()

        lastActionAt = now
        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                saveStatus("已向评论区域发送滚动手势")
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                saveStatus("系统取消了评论区滚动手势")
            }
        }, null)

        if (!dispatched) saveStatus("系统未接受滚动手势")
    }

    private fun findCommentMarker(node: AccessibilityNodeInfo, depth: Int): Rect? {
        if (depth > 18) return null
        val label = ((node.text?.toString() ?: "") + " " +
            (node.contentDescription?.toString() ?: "")).lowercase()
        val markers = listOf("评论", "comments", "add a comment", "添加评论", "post a comment")
        if (markers.any { label.contains(it) }) {
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            if (!bounds.isEmpty) return bounds
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findCommentMarker(child, depth + 1)
            if (found != null) return found
        }
        return null
    }

    private fun updateStatusThrottled(value: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastStatusAt > 2500L) {
            saveStatus(value)
            lastStatusAt = now
        }
    }

    private fun saveStatus(value: String) {
        getSharedPreferences("comment_assistant", MODE_PRIVATE)
            .edit().putString("service_status", value).apply()
    }

    override fun onInterrupt() {
        saveStatus("无障碍服务被系统中断")
    }
}
