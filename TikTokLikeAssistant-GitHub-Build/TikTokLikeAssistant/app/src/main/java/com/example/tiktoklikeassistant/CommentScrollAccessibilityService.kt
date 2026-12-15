package com.example.tiktoklikeassistant

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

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
        val packageName = event?.packageName?.toString() ?: root.packageName?.toString()
        if (packageName != "com.zhiliaoapp.musically" &&
            packageName != "com.ss.android.ugc.trill") return

        val now = SystemClock.elapsedRealtime()
        if (now - lastActionAt < 1000L) return

        // TikTok often places the "Comments" heading outside the actual scrollable list.
        // Detect the comments panel in the whole active window, then locate a scrollable
        // descendant within that window rather than requiring the label inside that node.
        if (!containsCommentUi(root, 0)) {
            if (now - lastStatusAt > 3000L) {
                saveStatus("已运行：等待识别 TikTok 评论面板")
                lastStatusAt = now
            }
            return
        }

        val candidate = findCommentsList(root)
        if (candidate == null) {
            if (now - lastStatusAt > 3000L) {
                saveStatus("已识别评论界面，但未找到可滚动列表")
                lastStatusAt = now
            }
            return
        }

        if (candidate.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) {
            lastActionAt = now
            saveStatus("已向下滚动评论列表")
        } else {
            lastActionAt = now
            saveStatus("已到达列表底部，或 TikTok 暂不接受滚动")
        }
    }

    private fun containsCommentUi(node: AccessibilityNodeInfo, depth: Int): Boolean {
        if (depth > 12) return false
        val label = (node.text?.toString() ?: "") + " " +
            (node.contentDescription?.toString() ?: "")
        val markers = listOf(
            "评论", "comments", "add a comment", "添加评论",
            "post a comment", "发表评论"
        )
        if (markers.any { label.contains(it, ignoreCase = true) }) return true

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsCommentUi(child, depth + 1)) return true
        }
        return false
    }

    private fun findCommentsList(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val candidates = mutableListOf<Pair<AccessibilityNodeInfo, Long>>()
        collectScrollable(root, candidates, 0)
        if (candidates.isEmpty()) return null

        val screenArea = resources.displayMetrics.widthPixels.toLong() *
            resources.displayMetrics.heightPixels.toLong()
        // Prefer a substantial, smaller scroll container (typically the comments sheet)
        // over a full-screen feed container behind it.
        return candidates
            .filter { it.second >= screenArea / 12L }
            .minByOrNull { it.second }
            ?.first
            ?: candidates.maxByOrNull { it.second }?.first
    }

    private fun collectScrollable(
        node: AccessibilityNodeInfo,
        output: MutableList<Pair<AccessibilityNodeInfo, Long>>,
        depth: Int
    ) {
        if (depth > 16) return
        if (node.isScrollable && node.isVisibleToUser) {
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            val area = bounds.width().coerceAtLeast(0).toLong() *
                bounds.height().coerceAtLeast(0).toLong()
            if (area > 0L) output.add(node to area)
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectScrollable(child, output, depth + 1)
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
