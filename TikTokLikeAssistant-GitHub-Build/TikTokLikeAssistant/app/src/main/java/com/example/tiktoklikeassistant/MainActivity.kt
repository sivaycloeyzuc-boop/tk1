package com.example.tiktoklikeassistant

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF101014)
private val Panel = Color(0xFF1B1B23)
private val Pink = Color(0xFFFF4F8B)
private val Muted = Color(0xFFAAAAB5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Pink, background = Bg, surface = Panel)) {
                AssistantDashboard()
            }
        }
    }
}

@Composable
private fun AssistantDashboard() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("comment_assistant", 0) }
    var running by remember { mutableStateOf(prefs.getBoolean("scroll_assistant_running", false)) }
    var notice by remember { mutableStateOf("先启用本应用的无障碍服务，再打开 TikTok 评论区。") }

    fun setRunning(value: Boolean) {
        running = value
        prefs.edit().putBoolean("scroll_assistant_running", value).apply()
        notice = if (value) "辅助滚动已开启。进入 TikTok 评论区后，将尝试向下滚动评论列表。" else "辅助滚动已暂停。"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = Pink, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("TikTok 评论辅助", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("逐条确认点赞与评论区滚动", color = Muted, fontSize = 12.sp)
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("辅助状态", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = if (running) Color(0xFF174D37) else Color(0xFF393943), shape = RoundedCornerShape(50)) {
                            Text(if (running) "运行中" else "已暂停", color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 12.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Text("TikTok 评论区滚动", color = Muted, fontSize = 12.sp)
                    }
                    Button(onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            notice = "请在无障碍设置中找到 TikTok 评论辅助并启用服务。"
                        }.onFailure { notice = "无法打开无障碍设置，请到系统设置中手动查找。" }
                    }, modifier = Modifier.fillMaxWidth()) { Text("1. 设置无障碍权限") }
                    OutlinedButton(onClick = {
                        runCatching {
                            val launch = context.packageManager.getLaunchIntentForPackage("com.zhiliaoapp.musically")
                                ?: context.packageManager.getLaunchIntentForPackage("com.ss.android.ugc.trill")
                            if (launch != null) context.startActivity(launch)
                            else context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/")))
                            notice = "已尝试打开 TikTok。进入你选定视频的评论区即可。"
                        }.onFailure { notice = "暂时无法打开 TikTok，请手动启动应用。" }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("2. 打开 TikTok")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { setRunning(true) }, modifier = Modifier.weight(1f), enabled = !running) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null); Text("开始")
                        }
                        OutlinedButton(onClick = { setRunning(false) }, modifier = Modifier.weight(1f), enabled = running) {
                            Icon(Icons.Default.Pause, contentDescription = null); Text("暂停")
                        }
                        OutlinedButton(onClick = { setRunning(false); notice = "已停止辅助滚动。" }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Stop, contentDescription = null); Text("停止")
                        }
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("使用说明", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("• 启用无障碍服务后，打开 TikTok 并进入你选定的视频评论区。", color = Muted, fontSize = 13.sp)
                    Text("• 点击「开始」后，进入评论区，屏幕上会尝试显示「确认点赞并看下一条」按钮。", color = Muted, fontSize = 13.sp)
                    Text("• 每次都由你点击屏幕上的确认按钮；应用才会尝试给当前评论点赞，并滚动寻找下一条。", color = Muted, fontSize = 13.sp)
                    Text("• 你可以随时返回本应用暂停或停止辅助滚动。", color = Muted, fontSize = 13.sp)
                }
            }
            Text(notice, color = Pink, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("提示：按钮识别依赖 TikTok 暴露的无障碍文字；若 TikTok 未提供点赞按钮信息，应用无法准确定位。", color = Muted, fontSize = 10.sp)
        }
    }
}
