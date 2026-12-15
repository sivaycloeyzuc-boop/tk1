# GitHub Actions 云端构建 APK

## 修复说明
- 工作流文件必须位于仓库根目录下的 `.github/workflows/main.yml`。
- 本包已将工作流放在正确位置，并确保不是空文件。
- 项目 Gradle 文件、`app/` 目录和工作流都位于仓库根目录，避免嵌套目录导致找不到构建文件。

## 上传方法（修复现有仓库）
1. 解压本 ZIP。
2. 打开现有 GitHub 仓库 `tk1` 的 Code 页面。
3. 将解压后所有内容上传到仓库根目录，选择覆盖同名文件；确保 `.github/workflows/main.yml` 上传且有完整内容。
4. 提交（Commit）到 `main` 分支。
5. 打开 Actions，选择 `Build Android APK`，点击 `Run workflow`；也可以等待 push 自动触发。
6. 成功后打开该次运行，在 Artifacts 下载 `TikTokLikeAssistant-debug-apk`，解压得到 `app-debug.apk`。

## 应用当前真实功能
这是一个本地视频链接管理与关键词筛选原型。用户手动添加 TikTok 链接和标题/描述，应用按关键词筛选，点击后打开 TikTok，由用户自行决定是否点赞。它不会自动读取评论、自动批量点赞或自动刷视频。
