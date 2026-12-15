# FloatImage（浮图 GIF）

一个可在其他应用上层显示用户所选图片或 GIF 的 Android 悬浮窗示例。

## 功能
- 从系统文件选择器选择图片或 GIF
- 通过 Android 悬浮窗权限显示在其他应用上层
- 单指拖动位置，双指缩放
- 透明度调节
- 悬浮窗内关闭按钮，通知栏关闭操作

## 构建
GitHub Actions 会在推送到 main/master 或手动运行时构建 Debug APK。完成后在 Actions 的运行记录底部下载 `FloatImage-debug-apk` Artifact。

## 安装
下载并解压 Artifact 中的 `app-debug.apk`，在 Android 手机上安装。首次启动时选择图片，点击开启，并在系统设置中允许“显示在其他应用上层”。

Android 系统可能限制悬浮窗出现在安全界面、权限对话框或锁屏等受保护页面。请只显示自己有权使用的图片。
