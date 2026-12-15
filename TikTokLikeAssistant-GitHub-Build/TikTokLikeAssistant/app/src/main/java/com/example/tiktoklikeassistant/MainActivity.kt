package com.example.tiktoklikeassistant

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Pink, background = Bg, surface = Panel)) { AppScreen() } }
    }
}

data class VideoItem(val url: String, val caption: String, val matched: List<String>)

@Composable
fun AppScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("local_queue", 0) }
    var keywords by remember { mutableStateOf(prefs.getString("keywords", "科技, AI, 数码, 手机") ?: "科技, AI, 数码, 手机") }
    var url by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("添加视频链接和标题/描述，应用会在本机匹配关键词。") }
    var queue by remember {
        mutableStateOf(runCatching {
            val arr = JSONArray(prefs.getString("items", "[]"))
            (0 until arr.length()).map { i -> arr.getJSONObject(i).let { VideoItem(it.getString("url"), it.getString("caption"), emptyList()) } }
        }.getOrDefault(emptyList()))
    }
    val terms = keywords.split(',', '，').map { it.trim() }.filter { it.isNotBlank() }
    val matched = queue.map { item -> item.copy(matched = terms.filter { item.caption.contains(it, ignoreCase = true) }) }
        .filter { it.matched.isNotEmpty() }

    fun persist(items: List<VideoItem>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("url", it.url).put("caption", it.caption)) }
        prefs.edit().putString("items", arr.toString()).putString("keywords", keywords).apply()
        queue = items
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Favorite, contentDescription = null, tint = Pink, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("TikTok Like Assistant", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Pixel 7 Pro · 本地视频筛选助手", color = Muted, fontSize = 12.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("已添加", queue.size.toString(), Modifier.weight(1f))
                StatCard("关键词匹配", matched.size.toString(), Modifier.weight(1f))
                StatCard("自动点赞", "关闭", Modifier.weight(1f))
            }
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("筛选关键词", color = Color.White, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = keywords, onValueChange = { keywords = it; prefs.edit().putString("keywords", it).apply() }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("科技, AI, 数码, 手机") }, singleLine = false)
                    Text("以逗号分隔；匹配视频标题或描述。", color = Muted, fontSize = 12.sp)
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("添加 TikTok 视频", color = Color.White, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = url, onValueChange = { url = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("视频链接") }, leadingIcon = { Icon(Icons.Default.Link, null) })
                    OutlinedTextField(value = caption, onValueChange = { caption = it }, modifier = Modifier.fillMaxWidth(), label = { Text("视频标题或描述") })
                    Button(onClick = {
                        val valid = runCatching { val u = Uri.parse(url); (u.scheme == "https" || u.scheme == "http") && (u.host?.contains("tiktok.com") == true) }.getOrDefault(false)
                        if (!valid) notice = "请输入有效的 TikTok 视频链接。"
                        else if (caption.isBlank()) notice = "请填写视频标题或描述，以便本地关键词筛选。"
                        else { persist(queue + VideoItem(url.trim(), caption.trim(), emptyList())); url = ""; caption = ""; notice = "视频已加入本地列表。匹配结果已更新。" }
                    }, modifier = Modifier.fillMaxWidth()) { Text("加入筛选列表") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, contentDescription = null, tint = Pink)
                Spacer(Modifier.width(6.dp))
                Text("匹配结果", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("${matched.size} 条", color = Muted, fontSize = 12.sp)
            }
            if (matched.isEmpty()) {
                Text("暂无匹配视频。添加链接和描述后，这里会显示符合关键词的内容。", color = Muted, fontSize = 13.sp)
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matched) { item ->
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(item.caption, color = Color.White, fontWeight = FontWeight.Medium)
                                Text("匹配：${item.matched.joinToString("、")}", color = Pink, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url))) }
                                            .onFailure { notice = "无法打开链接，请确认已安装 TikTok。" }
                                    }, modifier = Modifier.weight(1f)) { Text("打开 TikTok") }
                                    OutlinedButton(onClick = { persist(queue.filterNot { it.url == item.url }); notice = "已从本地列表移除。" }) { Text("移除") }
                                }
                                Text("请在 TikTok 中自行确认并点赞。", color = Muted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            Text(notice, color = Muted, fontSize = 11.sp)
            Text("隐私：列表和关键词仅保存在本机；本应用不会读取 TikTok 账号、密码或自动执行点赞。", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(label, color = Muted, fontSize = 10.sp)
        }
    }
}
