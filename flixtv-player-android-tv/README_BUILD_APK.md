# FlixTV Player — Android TV APK Build Guide

This project is configured for **Android TV (Leanback Launcher)** with an integrated ad-blocking `WebView` targeting `https://myflixbd.net`.

## Option 1: Build APK in the Cloud (No Android Studio Needed)
1. Push this extracted folder to a GitHub repository.
2. Open the **Actions** tab and run **Build Android TV APK** (included at `.github/workflows/build-apk.yml`).
3. Download the compiled `app-debug.apk` artifact directly from the finished workflow run.

## Option 2: Build Locally in Android Studio
1. Unzip this folder and open it in **Android Studio** (or run `gradle assembleDebug` if Gradle 8.7+ & JDK 17 are installed).
2. Connect your Android TV over ADB:
   ```bash
   adb connect <YOUR_TV_IP>:5555
   ```
3. Install the APK directly onto your Android TV:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
