package com.katee.tiktokcommenthelper

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button

class CommentAccessibilityService : AccessibilityService() {
    private var actionButton: Button? = null
    private var lastScan = 0L
    private var commentHeader: Rect? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or AccessibilityEvent.TYPE_VIEW_SCROLLED
            feedbackType = android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            notificationTimeout = 100
        }
        setStatus("无障碍服务已连接；等待 TikTok 评论区")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!getSharedPreferences("comment_helper", MODE_PRIVATE).getBoolean("running", false)) {
            removeActionButton()
            return
        }
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: event?.packageName?.toString()
        if (pkg != "com.zhiliaoapp.musically" && pkg != "com.ss.android.ugc.trill") {
            removeActionButton()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastScan < 500) return
        lastScan = now
        val header = locateCommentsHeader(root)
        commentHeader = header
        showActionButton()
        val target = locateLikeTarget(root, header)
        setStatus(if (target != null) "已检测到评论点赞控件；点击屏幕浮动按钮确认点赞并滚动。" else
            "TikTok 已打开，评论区按钮尚未识别。请确认评论面板已展开；可尝试重新打开评论区。")
    }

    private fun showActionButton() {
        if (actionButton != null) return
        val button = Button(this).apply {
            text = "确认点赞并下一条"
            textSize = 13f
            isAllCaps = false
            setOnClickListener { likeThenScroll() }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (resources.displayMetrics.heightPixels * 0.16f).toInt()
        }
        runCatching {
            getSystemService(WindowManager::class.java).addView(button, params)
            actionButton = button
        }.onFailure { setStatus("浮动按钮显示失败：${it.message}") }
    }

    private fun likeThenScroll() {
        val root = rootInActiveWindow
        if (root == null) {
            setStatus("当前窗口不可读取；请回到 TikTok 评论区后重试。")
            return
        }
        val header = locateCommentsHeader(root)
        val target = locateLikeTarget(root, header)
        if (target == null) {
            root.recycle()
            setStatus("未找到未点赞的评论按钮。请展开评论区并等待加载；本次没有执行点击。")
            return
        }
        // Important: a second dispatchGesture cancels the first one. Scroll only
        // after the click action/gesture has actually completed.
        val dispatched = clickNodeOrBounds(target, header)
        target.recycle()
        root.recycle()
        if (!dispatched) {
            setStatus("未能向点赞控件发送点击；本次没有滚动。")
        } else {
            setStatus("已发送点赞点击；等待点击完成后再滚动。")
        }
    }

    private fun clickNodeOrBounds(node: AccessibilityNodeInfo, header: Rect?): Boolean {
        var current: AccessibilityNodeInfo? = AccessibilityNodeInfo.obtain(node)
        for (i in 0..5) {
            val item = current ?: break
            val clicked = item.isClickable &&
                item.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            val parent = item.parent
            item.recycle()
            if (clicked) {
                android.os.Handler(mainLooper).postDelayed({ scrollCommentList(header) }, 350)
                return true
            }
            current = parent
        }

        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (rect.isEmpty) return false
        val path = Path().apply { moveTo(rect.exactCenterX(), rect.exactCenterY()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        return dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                setStatus("点赞点击手势已完成，正在滚动到下一条评论。")
                scrollCommentList(header)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                setStatus("点赞点击手势被系统取消；没有执行滚动。")
            }
        }, null)
    }

    private fun locateLikeTarget(root: AccessibilityNodeInfo, header: Rect?): AccessibilityNodeInfo? {
        val displayHeight = resources.displayMetrics.heightPixels
        fun walk(node: AccessibilityNodeInfo, depth: Int): AccessibilityNodeInfo? {
            if (depth > 28 || !node.isVisibleToUser) return null
            val text = (node.text?.toString().orEmpty() + " " +
                node.contentDescription?.toString().orEmpty()).trim().lowercase()
            val rect = Rect().also { node.getBoundsInScreen(it) }
            val inCommentArea = !rect.isEmpty && rect.centerY() > (header?.bottom?.toFloat() ?: displayHeight * 0.30f) &&
                rect.centerY() < displayHeight * 0.96f
            val positive = listOf("like", "赞", "喜欢").any { text == it || text.startsWith("$it ") || text.startsWith("$it,") }
            val alreadyLiked = listOf("unlike", "liked", "已赞", "已点赞", "取消点赞", "取消").any { text.contains(it) }
            if (inCommentArea && positive && !alreadyLiked && rect.width() in 1..220 && rect.height() in 1..220) {
                return AccessibilityNodeInfo.obtain(node)
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                val found = walk(child, depth + 1)
                child.recycle()
                if (found != null) return found
            }
            return null
        }
        return walk(root, 0)
    }

    private fun locateCommentsHeader(root: AccessibilityNodeInfo): Rect? {
        fun walk(node: AccessibilityNodeInfo, depth: Int): Rect? {
            if (depth > 24) return null
            val value = (node.text?.toString().orEmpty() + " " +
                node.contentDescription?.toString().orEmpty()).lowercase()
            if (listOf("comments", "评论", "comment").any { value.contains(it) }) {
                val r = Rect().also { node.getBoundsInScreen(it) }
                if (!r.isEmpty && r.width() > resources.displayMetrics.widthPixels * 0.35f) return r
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                val result = walk(child, depth + 1)
                child.recycle()
                if (result != null) return result
            }
            return null
        }
        return walk(root, 0)
    }

    private fun scrollCommentList(header: Rect?) {
        val w = resources.displayMetrics.widthPixels.toFloat()
        val h = resources.displayMetrics.heightPixels.toFloat()
        val top = ((header?.bottom?.toFloat() ?: h * 0.42f) + 90f).coerceAtMost(h * 0.78f)
        val bottom = h * 0.91f
        if (bottom - top < 100f) { setStatus("已发送点赞；无法确定评论列表滚动区域，请手动滑动。"); return }
        val x = w * 0.86f
        val path = Path().apply { moveTo(x, bottom); lineTo(x, top) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 420))
            .build()
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                setStatus("已完成一次点赞操作并滚动；等待下一条评论控件。")
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                setStatus("点赞点击已发送，但滚动手势被系统取消。")
            }
        }, null)
    }

    private fun setStatus(value: String) {
        getSharedPreferences("comment_helper", MODE_PRIVATE).edit()
            .putString("service_status", value).apply()
    }

    private fun removeActionButton() {
        val button = actionButton ?: return
        runCatching { getSystemService(WindowManager::class.java).removeView(button) }
        actionButton = null
    }

    override fun onInterrupt() { removeActionButton(); setStatus("无障碍服务被系统中断") }
    override fun onDestroy() { removeActionButton(); super.onDestroy() }
}
