package com.example.clipguard;

import android.content.ClipData;
import android.content.ClipDescription;

import java.lang.reflect.Method;
import java.util.Random;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class ClipGuardHook implements IXposedHookLoadPackage {

    private static final String TAG = "[ClipGuard]";

    /** 返回模式：empty | random | custom */
    private static final String MODE = "random";
    private static final String CUSTOM_TEXT = "";
    private static final int RANDOM_DIGITS = 5;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        final String pkg = lpparam.packageName;
        if ("android".equals(pkg) || "com.android.systemui".equals(pkg)
                || "com.example.clipguard".equals(pkg)) return;

        final Class<?> cmClass;
        try {
            cmClass = XposedHelpers.findClass(
                    "android.content.ClipboardManager", lpparam.classLoader);
        } catch (Throwable t) {
            return;
        }

        // 1) getPrimaryClip(...) —— 覆盖所有重载，按返回类型过滤避免误伤
        try {
            XposedBridge.hookAllMethods(cmClass, "getPrimaryClip", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.method instanceof Method
                            && ((Method) param.method).getReturnType() == ClipData.class) {
                        param.setResult(ClipData.newPlainText("clip", generateText()));
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + " getPrimaryClip hook fail: " + t);
        }

        // 2) hasPrimaryClip()
        try {
            XposedHelpers.findAndHookMethod(cmClass, "hasPrimaryClip", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    param.setResult(true);
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + " hasPrimaryClip hook fail: " + t);
        }

        // 3) getPrimaryClipDescription()
        try {
            XposedHelpers.findAndHookMethod(cmClass, "getPrimaryClipDescription",
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            param.setResult(new ClipDescription(
                                    "clip",
                                    new String[]{ClipDescription.MIMETYPE_TEXT_PLAIN}));
                        }
                    });
        } catch (Throwable t) {
            XposedBridge.log(TAG + " getPrimaryClipDescription hook fail: " + t);
        }

        XposedBridge.log(TAG + " hooked: " + pkg);
    }

    private static String generateText() {
        switch (MODE) {
            case "empty":   return "";
            case "custom":  return CUSTOM_TEXT;
            case "random":
            default:        return randomDigits(RANDOM_DIGITS);
        }
    }

    private static String randomDigits(int n) {
        Random r = new Random();
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) sb.append(r.nextInt(10));
        return sb.toString();
    }
}
