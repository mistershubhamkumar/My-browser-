# Shubham Browser — APK Installation Guide

## Included File
- **`app-debug.apk`** — Version **1.2** (`versionCode 3`), **~63 MB** (ARM64 + ARMv7, fits directly inside GitHub's 100 MB limit!).
- Includes all latest **video playback fixes** and the **single-line bottom subtitle strip** fix.

## How to Install on Android
1. Copy `APK/app-debug.apk` to your Android device (Android 8.0 / API 26 or newer).
2. Open your phone's **Files** app and tap `app-debug.apk`.
3. If prompted, enable **Install unknown apps** for your file manager.
4. Tap **Install** / **Update** and then **Open**.

## Building Updated APKs
- **Phone / GitHub APK (~63 MB, ARM64 + ARMv7):**
  ```bash
  ./gradlew assembleDebug -PphoneOnly=true
  ```
- **Universal APK (includes x86 / x86_64 for emulators):**
  ```bash
  ./gradlew assembleDebug
  ```
- GitHub Actions (`.github/workflows/android-build.yml`) automatically generates `debug.keystore` if missing and uploads the freshly built APK artifact.
