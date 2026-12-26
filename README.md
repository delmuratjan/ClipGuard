# ClipGuard

LSPosed module: intercept clipboard reads from apps on this device.

## Behaviour
- Hooks `android.content.ClipboardManager` in every app process (skips `android`, `com.android.systemui`, self).
- `getPrimaryClip(...)` -> returns a forged `ClipData` with payload from `MODE`:
  - `random` (default): 5 random digits
  - `empty`: empty string
  - `custom`: value of `CUSTOM_TEXT`
- `hasPrimaryClip()` -> `true`
- `getPrimaryClipDescription()` -> forged `ClipDescription("clip", MIMETYPE_TEXT_PLAIN)`
- All hooks are wrapped in try/catch so a failure never crashes the target app.

## Files
- `app/src/main/assets/xposed_init` -> entry class `com.example.clipguard.ClipGuardHook`
- `app/src/main/res/values/arrays.xml` -> `xposed_scope` recommended scope (124 Chinese apps)
- `app/src/main/java/com/example/clipguard/ClipGuardHook.java` -> hook logic

## Build
Standard Gradle project (AGP 8.13.2, compileSdk 35, minSdk 23, Java 17).

```bash
./gradlew assembleDebug
```

Or manual toolchain (no Gradle required):

```bash
javac -source 8 -target 8 -classpath android.jar:xposed-api-82.jar -d classes app/src/main/java/com/example/clipguard/ClipGuardHook.java
d8 --lib android.jar --min-api 23 --output . $(find classes -name '*.class')
aapt package -f -M AndroidManifest.xml -S app/src/main/res -I android.jar -A app/src/main/assets -F ClipGuard.apk --min-sdk-version 23 --target-sdk-version 34
zip -j ClipGuard.apk classes.dex
zipalign -f -p 4 ClipGuard.apk aligned.apk
apksigner sign --ks debug.keystore --out ClipGuard-signed.apk aligned.apk
```

## Install

1. Install the APK, enable **ClipGuard** in LSPosed manager.
2. Tap *recommended scope* (or select "all apps") and enable the module.
3. Restart the target apps.

## Notes
- Input method packages (Sogou/iFlytek/Baidu/QQ Pinyin) are included in the recommended scope, which disables their clipboard history features. Remove those entries from `xposed_scope` if you need IME clipboard history.
- Signature: debug keystore. Keep the same keystore for future upgrades, or re-sign and reinstall.
