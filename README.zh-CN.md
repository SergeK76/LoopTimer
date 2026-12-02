[English](README.md) · [Deutsch](README.de.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Português](README.pt.md) · [Русский](README.ru.md) · [हिन्दी](README.hi.md) · [**简体中文**](README.zh-CN.md)

# LoopTimer

一款简洁的 Android 循环间隔计时器，支持每轮确认、重复提醒，以及 3D 轨道或经典倒计时显示。

**[下载最新 APK](https://github.com/SergeK76/LoopTimer/releases/latest)** · Android 8.0+ · 约 10 MB · 无网络权限、无广告、无跟踪

## 为什么有 LoopTimer

LoopTimer 源于一个简单的需求。我身边一位亲近的人在髋关节置换术后康复，正拄着拐杖重新学习走路。练习方式是：休息一段固定时间，提醒响起时起身行走，走完点一下即开始下一轮休息。我们找不到这样工作的计时器，于是我自己做了一个。

## 适合谁

* 康复训练：定时步行或锻炼，中间穿插休息。
* 间歇训练：每一轮只在你准备好时才开始。
* 工作或学习中的定时休息。

## 功能

* **确认每一轮：**计时到 `00:00` 后会等待并重复提醒，直到你在应用或通知中点 **OK**。**停止**只在应用内提供，并需要确认。
* **暂停：**可在应用内或通知中暂停并继续计时。
* **设置间隔：**通过滚轮选择小时（`00–23`）、分钟（`00–59`）和秒（`00–59`），也可使用预设值。长按预设可修改其时长。最近启动的四个间隔会显示在预设下方，方便快速重复使用。
* **查看计时状态：**显示当前轮次、等待确认状态和累计用时。
* **散步模式（可选）：**在“设置 → 散步”中开启。提醒响起后点 **开始散步**：提醒、振动和闪光灯停止，秒表开始计时，并播放散步声音。点终点旗保存本次散步并开始下一轮休息。屏幕和通知显示今天的散步编号。
* **从文件夹播放散步声音：**可为散步选择一段铃声或一个文件夹。文件夹像有声书一样播放：按自然顺序（2 在 10 之前），从上次停下的位置继续，并回退 30 秒。散步声音按媒体播放：可用音量键调节，并通过耳机输出。
* **散步记录：**标题栏的图表图标可查看按日、周、月、年的统计，箭头直接跳到有散步记录的时间段。每周第一天可在设置中选择。长按某次散步可将其删除。
* **选择提醒声音：**可试听系统闹钟、通知和铃声，也可选择设备中的音频文件。单独的开关可关闭声音，同时保留已选铃声。
* **振动和闪光灯：**可为提醒启用振动或相机闪光灯，也可测试振动。
* **屏幕控制：**提醒开始时唤醒屏幕，或在计时期间保持屏幕常亮。
* **切换显示和主题：**选择 3D 轨道或经典数字，以及浅色或深色主题。支持竖屏和横屏。每种主题有六套配色可选。
* **支持 9 种语言：**英语、俄语、西班牙语、葡萄牙语、德语、法语、简体中文、印地语和意大利语。
* **后台计时：**每一轮结束都按 Android 系统闹钟安排，因此熄屏和省电模式下提醒也能准时响起。前台服务保持计时运行；如果 Android 关闭了应用，计时会自动恢复。

## 在本地构建 APK

需要 JDK 17、Android SDK Platform 34 和 Build Tools 34.0.0。可通过 Android Studio 安装 Android SDK。首次运行时，Gradle Wrapper 会下载 Gradle 8.7。如果 Gradle 找不到 Android SDK，请在项目根目录的 `local.properties` 中设置 SDK 路径（`sdk.dir=/path/to/Android/Sdk`）。此本地文件已加入 Git 忽略列表。

在项目根目录运行：

* macOS / Linux：`./gradlew assembleDebug`
* Windows：`gradlew.bat assembleDebug`

APK 将生成在 `app/build/outputs/apk/debug/app-debug.apk`。
上述本地构建用于开发。要构建与 GitHub Actions 签名一致的更新，请使用 `prepareReleaseApk`，并在 `~/.android/looptimer/` 中配置项目签名密钥。
签名后的 APK 位于 `app/build/outputs/distribution/`.

## 从 GitHub Actions 下载 APK

更新 `main` 分支时，GitHub 会自动构建。已发布的 APK 可在 [Releases](https://github.com/SergeK76/LoopTimer/releases) 下载。手动构建步骤如下：

1. 打开仓库的 **Actions** 标签页，选择 **Build Android APK**。
2. 点击 **Run workflow**，选择 `main` 分支并启动构建。
3. 构建成功后，下载 `LoopTimer_<version>` artifact，其中包含 `LoopTimer_<version>.apk`。
4. 在 Android 设备上解压并安装 APK。系统可能会要求允许从该来源安装应用。
5. 为了让计时器在后台更可靠地运行，请允许通知，并将 LoopTimer 的电池使用设置为**不受限制**。

## 项目结构

* `app/src/main/java/io/github/sergek76/looptimer/` — 应用界面、计时服务、设置和语言文本。
* `app/src/main/res/` — Android 资源和应用图标。
* `gradle/wrapper/`、`gradlew` 和 `gradlew.bat` — Gradle Wrapper。
* `.github/workflows/build_apk.yml` — 构建并发布 APK 的 workflow。
