package com.katee.tiktokcommenthelper

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var prefs: android.content.SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("comment_helper", MODE_PRIVATE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 24)
            setBackgroundColor(Color.rgb(17, 17, 23))
        }
        fun label(value: String, size: Float, color: Int = Color.WHITE): TextView =
            TextView(this).apply { text = value; textSize = size; setTextColor(color); setPadding(0, 12, 0, 12) }
        root.addView(label("TikTok 评论助手", 25f))
        root.addView(label("逐条识别评论点赞按钮；每次点赞由你确认，确认后自动滚动到下一条。", 15f, Color.LTGRAY))
        status = label("状态：等待启动", 14f, Color.rgb(255, 105, 150))
        root.addView(status)
        fun action(title: String, block: () -> Unit) {
            val b = Button(this).apply { text = title; isAllCaps = false; setOnClickListener { block() } }
            root.addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })
        }
        action("1. 打开无障碍设置") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        action("2. 开始辅助（自动打开 TikTok）") {
            val enabled = Settings.Secure.getString(
                contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty().contains(packageName, ignoreCase = true)
            if (!enabled) {
                prefs.edit().putBoolean("running", false).apply()
                status.text = "请先在无障碍设置中启用「TikTok 评论助手」，返回后再点开始辅助。"
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            } else {
                prefs.edit().putBoolean("running", true).apply()
                status.text = "辅助已启动，正在打开 TikTok。请进入自己发布的视频并展开评论区。"
                val intent = packageManager.getLaunchIntentForPackage("com.zhiliaoapp.musically")
                    ?: packageManager.getLaunchIntentForPackage("com.ss.android.ugc.trill")
                if (intent != null) startActivity(intent)
                else status.text = "辅助已启动，但未找到 TikTok；请先安装 TikTok 后手动打开。"
            }
        }
        action("暂停") {
            prefs.edit().putBoolean("running", false).apply()
            status.text = "状态：已暂停"
        }
        action("打开 TikTok") {
            val intent = packageManager.getLaunchIntentForPackage("com.zhiliaoapp.musically")
                ?: packageManager.getLaunchIntentForPackage("com.ss.android.ugc.trill")
            if (intent != null) startActivity(intent)
            else status.text = "没有找到 TikTok，请先安装并手动打开。"
        }
        action("刷新服务状态") { refreshStatus() }
        root.addView(label("使用方法：启用无障碍 → 开始辅助 → 打开 TikTok → 展开评论区。屏幕上出现「确认点赞并下一条」后，每次点击处理一条评论。若未识别，请把本页显示的诊断状态截图发来。", 13f, Color.LTGRAY))
        setContentView(root)
    }

    override fun onResume() { super.onResume(); if (::status.isInitialized) refreshStatus() }

    private fun refreshStatus() {
        val service = prefs.getString("service_status", "无障碍服务尚未回报状态")
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val active = enabled.contains(packageName, ignoreCase = true)
        status.text = "无障碍：" + if (active) "已启用" else "未启用" + "\\n" + service
        if (active) status.text = "无障碍：已启用\\n$service"
    }
}
