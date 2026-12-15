# TikTok Like Assistant（Pixel 7 Pro）

这是一个 Android 原生本地视频筛选助手原型。它允许用户保存 TikTok 视频链接和手动输入的标题/描述，在设备本地按关键词筛选，再由用户打开 TikTok 并自行决定是否点赞。

## 当前版本功能
- 默认关键词：科技、AI、数码、手机；可编辑。
- 添加 TikTok 视频链接及标题/描述。
- 本地关键词匹配、列表管理和简单统计。
- 点击“打开 TikTok”通过 Android 系统打开链接。
- 使用 SharedPreferences 在本机保存关键词和列表。

## 明确限制
- 不会登录 TikTok、读取账号凭据或抓取 TikTok 内容。
- 不会自动浏览、自动点赞、批量点赞或绕过平台安全机制。
- 匹配依据是用户手动输入的标题/描述，不是 TikTok 页面自动识别。

## 构建 APK
需要 Android Studio（推荐 Ladybug 或更新版本）、JDK 17 和 Android SDK Platform 35。
1. 用 Android Studio 打开此文件夹。
2. 等待 Gradle Sync 完成并安装所需 SDK。
3. 选择 Build > Build Bundle(s) / APK(s) > Build APK(s)。
4. APK 通常输出到 `app/build/outputs/apk/debug/app-debug.apk`。

也可在配置好 Android SDK 与 Gradle 后执行：
`gradle assembleDebug`

包名：`com.example.tiktoklikeassistant`  
最低 Android 版本：Android 8.0（API 26）  
目标设备：Google Pixel 7 Pro（Android 版本需满足最低要求）
