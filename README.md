# ClipGuard

[中文](#中文) | [English](#english)

---

## 中文

### 这是什么

ClipGuard 是一个 LSPosed / Xposed 模块。启用后，设备上**任何应用**试图读取剪贴板时，都只会拿到一份**伪造数据**，而不是你真正复制的内容。

### 为什么需要它

很多国产 App（微信、小红书、得物、淘宝、拼多多、抖音等）会在你不知情时读剪贴板，用来识别购物口令、分享链接、商品码，再去做**关联推荐、广告推送、好友关系推测**。系统虽然有“仅前台 App 可读剪贴板”的限制，但 App 只要在前台，依然可以读走你复制的一切。

ClipGuard 把这条路堵死：App 读到的永远是 `12345` 这种 5 位随机数字（或空字符串）。

### 工作原理

在目标应用进程内 hook `android.content.ClipboardManager`：

| 方法 | 原行为 | 拦截后 |
| --- | --- | --- |
| `getPrimaryClip()` | 返回真实 `ClipData` | 返回伪造 `ClipData`（随机 5 位数字 / 空串） |
| `hasPrimaryClip()` | true / false | 恒为 `true` |
| `getPrimaryClipDescription()` | 真实描述 | 伪造 `ClipDescription("clip", text/plain)` |

- 一律在 `beforeHookedMethod` 中短路，不触发 Android 10+ 的 `SecurityException`
- 每个 hook 独立 `try/catch`，失败不影响应用正常运行
- 只拦**读**，不拦**写**：`setPrimaryClip()` 照常执行，自己复制粘贴不受影响
- 跳过 `android`、`com.android.systemui` 与模块自身进程

### 特性

- 零权限申请、无界面、无网络、无遥测
- 载荷模式可切换（源码常量 `MODE`）：
  - `random`（默认）：5 位随机数字
  - `empty`：空字符串
  - `custom`：`CUSTOM_TEXT` 自定义文本
- 内置 **LSPosed 推荐作用域**：124 个国产应用包名（社交 / 电商 / 出行 / 内容 / 工具 / 输入法 / AI / 厂商服务）

### 安装

1. 安装 APK（Release 页有 `ClipGuard-debug.apk`）
2. 打开 LSPosed 管理器 → 模块 → 启用 **ClipGuard**
3. 点“推荐作用域”一键勾选，或手动勾选所有应用
4. 重启目标应用（或重启系统）

### 构建

标准 Gradle 工程（AGP 8.13.2、compileSdk 35、minSdk 23、Java 17）：

```bash
./gradlew assembleDebug
```

无 Gradle 时的手工工具链：

```bash
javac -source 8 -target 8 -classpath android.jar:xposed-api-82.jar -d classes \
  app/src/main/java/com/example/clipguard/ClipGuardHook.java
d8 --lib android.jar --min-api 23 --output . $(find classes -name '*.class')
aapt package -f -M AndroidManifest.xml -S app/src/main/res \
  -I android.jar -A app/src/main/assets -F ClipGuard.apk \
  --min-sdk-version 23 --target-sdk-version 34
zip -j ClipGuard.apk classes.dex
zipalign -f -p 4 ClipGuard.apk aligned.apk
apksigner sign --ks debug.keystore --out ClipGuard-signed.apk aligned.apk
```

### 注意

- **输入法**（搜狗 / 讯飞 / 百度 / QQ 拼音）也在推荐作用域里，它们的**剪贴板历史功能会失效**；需要保留请在 `app/src/main/res/values/arrays.xml` 里删掉对应条目。
- APK 使用 debug 签名，后续升级请保持同一 keystore，或重签名后覆盖安装（需先卸载旧版）。
- 少数 App 若自带 Xposed / Frida 检测，本模块可能被识别；本仓库不含任何反检测代码。

### 免责声明

本项目仅用于**保护个人隐私与安全研究**。请在你自己拥有或获授权使用的设备上使用，遵守所在地法律法规。

---

## English

### What is this

ClipGuard is an LSPosed / Xposed module. Once enabled, **any app** on the device that tries to read the clipboard will only receive **forged data** instead of what you actually copied.

### Why

Many Chinese apps (WeChat, Xiaohongshu, Dewu, Taobao, Pinduoduo, Douyin and friends) read the clipboard silently to recognise shopping codes, share links and product tokens, then use them for **targeted recommendations, ad pushes and social-graph guessing**. Android limits clipboard access to foreground apps, but a foreground app can still read everything you copied.

ClipGuard shuts this down: apps always get a fake 5-digit number like `12345` (or an empty string).

### How it works

Hooks `android.content.ClipboardManager` inside the target app process:

| Method | Original | After hook |
| --- | --- | --- |
| `getPrimaryClip()` | returns the real `ClipData` | returns a forged `ClipData` (random 5 digits / empty) |
| `hasPrimaryClip()` | true / false | always `true` |
| `getPrimaryClipDescription()` | real description | forged `ClipDescription("clip", text/plain)` |

- Short-circuited in `beforeHookedMethod`, so no `SecurityException` on Android 10+
- Every hook is wrapped in `try/catch`; failures never crash the app
- **Read** side only: `setPrimaryClip()` still works, so copying normally keeps working
- Skips `android`, `com.android.systemui` and the module's own process

### Features

- No permissions, no UI, no network, no telemetry
- Switchable payload mode (source constant `MODE`): `random` (default, 5 digits), `empty`, `custom`
- Built-in **LSPosed recommended scope**: 124 Chinese app package names (social / e-commerce / travel / media / tools / input methods / AI / OEM services)

### Install

1. Install the APK (`ClipGuard-debug.apk` from the Releases page)
2. LSPosed manager → Modules → enable **ClipGuard**
3. Tap *recommended scope* (or select all apps)
4. Restart the target apps (or reboot)

### Build

Standard Gradle project (AGP 8.13.2, compileSdk 35, minSdk 23, Java 17):

```bash
./gradlew assembleDebug
```

Manual toolchain (no Gradle):

```bash
javac -source 8 -target 8 -classpath android.jar:xposed-api-82.jar -d classes \
  app/src/main/java/com/example/clipguard/ClipGuardHook.java
d8 --lib android.jar --min-api 23 --output . $(find classes -name '*.class')
aapt package -f -M AndroidManifest.xml -S app/src/main/res \
  -I android.jar -A app/src/main/assets -F ClipGuard.apk \
  --min-sdk-version 23 --target-sdk-version 34
zip -j ClipGuard.apk classes.dex
zipalign -f -p 4 ClipGuard.apk aligned.apk
apksigner sign --ks debug.keystore --out ClipGuard-signed.apk aligned.apk
```

### Notes

- **Input methods** (Sogou / iFlytek / Baidu / QQ Pinyin) are included in the recommended scope, which disables their clipboard-history features. Remove those entries from `app/src/main/res/values/arrays.xml` if you need them.
- The APK is debug-signed. Keep the same keystore for upgrades, or re-sign (uninstall the old build first).
- A few apps ship with Xposed / Frida detection; this module may be detected. This repo contains no anti-detection code.

### Disclaimer

This project is for **personal privacy protection and security research**. Use it only on devices you own or are authorised to test, and follow local laws.
