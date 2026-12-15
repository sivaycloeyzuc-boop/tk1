package com.example.tiktoklikeassistant

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Bg = Color(0xFF101014)
private val Panel = Color(0xFF1B1B23)
private val Pink = Color(0xFFFF4F8B)
private val Muted = Color(0xFFAAAAB5)

data class Commenter(val id: Long, val name: String, val liked: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Pink, background = Bg, surface = Panel)) {
                CommentAssistantScreen()
            }
        }
    }
}

@Composable
fun CommentAssistantScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("comment_assistant", 0) }
    var videoUrl by remember { mutableStateOf(prefs.getString("video_url", "") ?: "") }
    var namesText by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("粘贴评论区用户名，每行一个；打开 TikTok 后逐条手动确认点赞。") }
    var commenters by remember {
        mutableStateOf(runCatching {
            val arr = JSONArray(prefs.getString("commenters", "[]"))
            (0 until arr.length()).map { i ->
                arr.getJSONObject(i).let { Commenter(it.optLong("id", i.toLong()), it.optString("name"), it.optBoolean("liked")) }
            }
        }.getOrDefault(emptyList()))
    }

    fun save(items: List<Commenter>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().put("id", item.id).put("name", item.name).put("liked", item.liked))
        }
        prefs.edit().putString("commenters", arr.toString()).putString("video_url", videoUrl).apply()
        commenters = items
    }

    val likedCount = commenters.count { it.liked }
    val pendingCount = commenters.size - likedCount

    Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = Pink, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("TikTok Comment Assistant", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("评论整理 · 手动点赞辅助", color = Muted, fontSize = 12.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("评论名单", commenters.size.toString(), Modifier.weight(1f))
                MetricCard("待处理", pendingCount.toString(), Modifier.weight(1f))
                MetricCard("已完成", likedCount.toString(), Modifier.weight(1f))
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("当前 TikTok 视频", color = Color.White, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it; prefs.edit().putString("video_url", it).apply() },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("粘贴视频链接") },
                        leadingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null) }
                    )
                    Button(
                        onClick = {
                            val valid = runCatching {
                                val u = Uri.parse(videoUrl.trim())
                                (u.scheme == "https" || u.scheme == "http") && (u.host?.contains("tiktok.com") == true)
                            }.getOrDefault(false)
                            if (!valid) notice = "请先输入有效的 TikTok 视频链接。"
                            else runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl.trim())))
                                notice = "已尝试打开 TikTok。请在评论区手动核对名单并点赞。"
                            }.onFailure { notice = "无法打开链接，请检查手机是否安装 TikTok。" }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("打开 TikTok 视频") }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("添加评论用户名", color = Color.White, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = namesText,
                        onValueChange = { namesText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6,
                        placeholder = { Text("例如：\nuser_one\nuser_two\nuser_three") }
                    )
                    Text("每行一个用户名；应用不会读取 TikTok 评论或账号数据。", color = Muted, fontSize = 11.sp)
                    Button(
                        onClick = {
                            val newNames = namesText.lines().map { it.trim().removePrefix("@") }.filter { it.isNotBlank() }.distinct()
                            val existing = commenters.map { it.name.lowercase() }.toSet()
                            val additions = newNames.filterNot { it.lowercase() in existing }
                                .mapIndexed { index, name -> Commenter(System.currentTimeMillis() + index, name, false) }
                            if (additions.isEmpty()) notice = "没有新的用户名可添加。"
                            else {
                                save(commenters + additions)
                                namesText = ""
                                notice = "已添加 ${additions.size} 位评论用户。"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("加入处理列表") }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, tint = Pink)
                Spacer(Modifier.width(6.dp))
                Text("评论处理列表", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("${commenters.size} 位", color = Muted, fontSize = 12.sp)
            }

            if (commenters.isEmpty()) {
                Text("还没有评论用户名。你可以从 TikTok 评论区复制用户名后粘贴到上方。", color = Muted, fontSize = 13.sp)
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(commenters, key = { it.id }) { item ->
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("@${item.name}", color = Color.White, fontWeight = FontWeight.Medium)
                                    Text(if (item.liked) "已手动确认点赞" else "等待处理", color = if (item.liked) Pink else Muted, fontSize = 11.sp)
                                }
                                Checkbox(
                                    checked = item.liked,
                                    onCheckedChange = { checked ->
                                        save(commenters.map { if (it.id == item.id) it.copy(liked = checked) else it })
                                    }
                                )
                                IconButton(onClick = { save(commenters.filterNot { it.id == item.id }) }) {
                                    Text("移除", color = Muted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            Text(notice, color = Muted, fontSize = 11.sp)
            Text(
                "说明：此版本用于整理评论名单和记录人工处理进度，不会自动点击点赞、批量操作账号或自动刷视频。请在 TikTok 内自行确认每条评论。",
                color = Muted,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(label, color = Muted, fontSize = 10.sp)
        }
    }
}
