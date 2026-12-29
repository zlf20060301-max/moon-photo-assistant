# 月迹 · Z fc 1.0

独立的原生 Android 离线拍月助手，包名为 `studio.lunafc.moon`。与仓库根目录的 LunaShot 分开构建，可同时安装。

<img src="MuMu.png" width="300" alt="MuMu 上的月相和曝光建议界面">

## 已实现

- 按当地正午和平均朔望月估算月龄、月相和照亮比例。点击日期回到今天。
- 根据光圈、固定 ISO 和亮面比例估算快门，支持 1/3 EV 微调。以满月 f/11、ISO 100、1/100 秒为试拍基准。
- 按 DX 画幅宽 23.5 mm、5568 像素和月球视直径 0.518° 估算月面大小。点击焦距可修改实际焦距。
- 支持 16、32、48、64、100 张计划，倒计时 3 秒后按每秒一张显示进度。需自行启动相机。

## 测试记录

MuMu Android 15 已完成安装与冷启动、日期切换、曝光补偿调整、焦距修改和重启保存、16 张计时全流程。300 mm 与 600 mm 下分别显示约 643 px 和 1285 px。

尚未实拍验证。月相和曝光为近似结果。未实现相机连接、实时取景、快门控制或图像堆栈。

## Windows 构建

使用 JDK 21、Android SDK Platform 35 和 Build Tools 35.0.0。SDK 默认位于 `%LOCALAPPDATA%\Android\Sdk`。在本目录运行以下命令。

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1
adb install -r .\Moon.apk
```

支持 Android 8.0 及以上。脚本使用本机 Android 调试签名并验证 APK。不同签名无法直接覆盖安装。
