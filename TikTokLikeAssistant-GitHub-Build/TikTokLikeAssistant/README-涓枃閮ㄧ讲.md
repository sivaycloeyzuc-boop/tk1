# TikTok Like Assistant（手动确认版）

## 功能说明
- 在手机本地保存 TikTok 视频链接和标题/描述。
- 使用自定义关键词筛选本地视频列表。
- 点击“打开 TikTok”跳转到对应视频。
- 点赞与评论操作由用户本人手动确认。
- 不读取 TikTok 账号密码，不抓取评论，不自动批量点赞或自动刷视频。

> 本项目不是自动点赞机器人。自动批量点赞、自动遍历评论和自动连续刷视频可能违反平台规则并造成非真实互动，因此本项目不实现这些行为。

## 云端生成 APK（无需安装 Android Studio）
1. 在 GitHub 新建一个空仓库，例如 `TikTokLikeAssistant`。
2. 将本文件夹内的全部文件上传到仓库根目录，必须包含 `.github/workflows/build-apk.yml`。
3. 打开仓库的 **Actions** 页面，选择 **Build Android APK**。
4. 点击 **Run workflow**；也可以在推送到 `main` 或 `master` 分支时自动触发。
5. 等待工作流显示绿色成功标记，打开本次运行记录，在 **Artifacts** 下载 `TikTokLikeAssistant-debug-apk`。
6. 解压 Artifact，取得 `app-debug.apk`，传到 Android 手机安装。首次安装可能需要允许浏览器或文件管理器“安装未知应用”。

## 本地构建
需要 JDK 17、Android SDK 35 和 Gradle 8.9。在项目根目录运行：

```bash
gradle assembleDebug
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`。

## 隐私
视频列表和关键词保存在设备本地 SharedPreferences。应用没有配置网络权限，也不会上传列表。
