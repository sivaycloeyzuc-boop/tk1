# TikTok 评论助手

这是一个独立 Android 项目。它不会自行批量点赞：每次识别到候选评论点赞控件后，由用户点击屏幕浮动按钮确认；确认成功发送点击后，应用尝试滚动到下一条评论。

## 构建
GitHub Actions 工作流 **Build TikTok Comment Helper APK** 会构建 debug APK 并上传为 artifact：`TikTokCommentHelper-debug-apk`。

## 使用
1. 安装 APK。
2. 在系统无障碍设置中启用「TikTok 评论助手」。
3. 回到应用点击「开始辅助」，再打开 TikTok 并展开评论区。
4. 点击屏幕上的「确认点赞并下一条」处理当前识别到的评论。
5. 可随时回应用暂停。

## 兼容性说明
TikTok 的界面和无障碍节点会随版本、地区和账号变化。若 TikTok 不向无障碍服务公开点赞控件的文字/描述，本应用会明确显示未识别，不会盲目点击屏幕上的未知位置。构建成功不等于已在所有 TikTok 版本和设备上验证运行。
