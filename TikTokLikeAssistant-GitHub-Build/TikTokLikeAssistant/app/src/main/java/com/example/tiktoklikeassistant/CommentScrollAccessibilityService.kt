package com.example.tiktoklikeassistant

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button

class CommentScrollAccessibilityService : AccessibilityService() {
    private var overlay: Button? = null
    private var commentHeader: Rect? = null
    private var lastScanAt = 0L
    private var lastStatusAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                AccessibilityEvent.TYPE_VIEW_SCROLLED or
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 180
        }
        saveStatus("无障碍服务已连接，打开 TikTok 评论区后会寻找评论点赞按钮")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val prefs = getSharedPreferences("comment_assistant", MODE_PRIVATE)
        if (!prefs.getBoolean("scroll_assistant_running", false)) {
            hideOverlay()
            return
        }
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: event?.packageName?.toString()
        if (pkg != "com.zhiliaoapp.musically" && pkg != "com.ss.android.ugc.trill") {
            hideOverlay()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastScanAt < 700L) return
        lastScanAt = now

        val header = findCommentHeader(root, 0)
        if (header == null) {
            hideOverlay()
            updateStatusThrottled("已连接 TikTok，等待识别评论面板")
            return
        }
        commentHeader = header
        val target = findNextLikeControl(root, header, 0)
        if (target == null) {
            hideOverlay()
            updateStatusThrottled("已识别评论面板，暂未找到可确认的评论点赞按钮")
            return
        }
        showOverlay()
        updateStatusThrottled("已定位到评论点赞按钮；点击屏幕辅助按钮确认后，才会点赞并滚动")
    }

    private fun showOverlay() {
        if (overlay != null) return
        val button = Button(this).apply {
            text = "确认点赞并看下一条"
            textSize = 13f
            setOnClickListener {
                val root = rootInActiveWindow
                val header = root?.let { findCommentHeader(it, 0) }
                val target = if (root != null && header != null) findNextLikeControl(root, header, 0) else null
                if (target == null) {
                    saveStatus("当前未找到可确认的评论点赞按钮，请稍等评论列表加载")
                    return@setOnClickListener
                }
                val clicked = target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                if (clicked) {
                    saveStatus("已按你的确认点击当前评论点赞，正在滚动到下一条")
                    scrollComments(header!!)
                } else {
                    saveStatus("已定位点赞按钮，但 TikTok 未接受点击；请尝试手动点击")
                }
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (resources.displayMetrics.heightPixels * 0.18f).toInt()
        }
        runCatching {
            getSystemService(WindowManager::class.java).addView(button, params)
            overlay = button
        }.onFailure { saveStatus("无法显示屏幕确认按钮：${it.message ?: "系统限制"}") }
    }

    private fun hideOverlay() {
        val current = overlay ?: return
        runCatching { getSystemService(WindowManager::class.java).removeView(current) }
        overlay = null
    }

    private fun scrollComments(header: Rect) {
        val width = resources.displayMetrics.widthPixels.toFloat()
        val height = resources.displayMetrics.heightPixels.toFloat()
        val x = width * 0.78f
        val bottom = (height * 0.92f).coerceAtMost(height - 30f)
        val top = (header.bottom + 100f).coerceAtMost(height * 0.72f)
        if (bottom - top < 120f) {
            saveStatus("点赞已确认，但无法确定评论列表滚动范围")
            return
        }
        val path = Path().apply { moveTo(x, bottom); lineTo(x, top) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 380))
            .build()
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                saveStatus("已完成本条确认，正在寻找下一条评论")
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                saveStatus("评论区滚动手势被系统取消")
            }
        }, null)
    }

    private fun findCommentHeader(node: AccessibilityNodeInfo, depth: Int): Rect? {
        if (depth > 20) return null
        val label = ((node.text?.toString() ?: "") + " " +
            (node.contentDescription?.toString() ?: "")).lowercase()
        if (listOf("评论", "comments", "add a comment", "添加评论", "post a comment").any { label.contains(it) }) {
            val r = Rect()
            node.getBoundsInScreen(r)
            if (!r.isEmpty) return r
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findCommentHeader(child, depth + 1)
            if (found != null) return found
        }
        return null
    }

    private fun findNextLikeControl(node: AccessibilityNodeInfo, header: Rect, depth: Int): AccessibilityNodeInfo? {
        if (depth > 22 || !node.isVisibleToUser) return null
        val label = ((node.text?.toString() ?: "") + " " +
            (node.contentDescription?.toString() ?: "")).lowercase().trim()
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        val inCommentArea = !bounds.isEmpty && bounds.top >= header.bottom &&
            bounds.top < resources.displayMetrics.heightPixels * 0.94f
        val isLikeLabel = listOf("like", "赞", "喜欢").any { label == it || label.startsWith("$it ") || label.contains("$it,") }
        if (inCommentArea && isLikeLabel && node.isClickable && !label.contains("unlike") &&
            !label.contains("取消") && !label.contains("已赞")) return AccessibilityNodeInfo.obtain(node)

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findNextLikeControl(child, header, depth + 1)
            if (found != null) return found
        }
        return null
    }

    private fun updateStatusThrottled(value: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastStatusAt > 1800L) {
            saveStatus(value)
            lastStatusAt = now
        }
    }

    private fun saveStatus(value: String) {
        getSharedPreferences("comment_assistant", MODE_PRIVATE)
            .edit().putString("service_status", value).apply()
    }

    override fun onInterrupt() {
        hideOverlay()
        saveStatus("无障碍服务被系统中断")
    }

    override fun onDestroy() {
        hideOverlay()
        super.onDestroy()
    }
}
