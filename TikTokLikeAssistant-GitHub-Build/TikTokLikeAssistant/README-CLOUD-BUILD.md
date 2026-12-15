# 不安装 Android Studio：在线构建 APK

本项目已附带 GitHub Actions 工作流 `.github/workflows/build-apk.yml`，可由 GitHub 云端构建 APK。

## 操作步骤
1. 登录 GitHub，创建一个新仓库（Repository）。
2. 将本项目文件上传到仓库根目录，确保 `.github/workflows/build-apk.yml` 也一并上传。
3. 打开仓库的 **Actions** 页面，选择 **Build Android APK**，点击 **Run workflow**（如果上传到 main/master，通常也会自动触发）。
4. 等待任务完成，打开成功的运行记录，在页面底部 **Artifacts** 下载 `TikTokLikeAssistant-debug-apk`。
5. 解压下载的文件，得到 `app-debug.apk`，传到 Pixel 7 Pro 并点击安装。Android 可能要求允许该来源安装未知应用。

## 当前 App 的真实功能
这是一个本地关键词筛选与视频链接管理原型：用户手动添加 TikTok 链接和视频标题/描述，应用按“科技、AI、数码、手机”等关键词筛选，再由用户点击打开 TikTok 并自行决定是否点赞。它不自动抓取视频、不自动浏览、不自动点赞。
