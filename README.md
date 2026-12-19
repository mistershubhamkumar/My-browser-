# Shubham Browser

**Browse Smarter. Understand Everything.**

A modern, privacy-focused, Liquid Glass Android web browser built with Kotlin, Jetpack Compose, Material Design 3, Android WebView, Room, DataStore, CameraX, Android DownloadManager, SpeechRecognizer, TextToSpeech, and Google ML Kit On-Device Translation.

## Key Features

- **Liquid Glass UI**: Custom translucent surfaces, ambient aurora/frost/ocean wallpapers, zero-permission custom wallpaper picker, 5 accent presets, Light/Dark/System themes, font scaling, and Top/Bottom address bar toggle.
- **Full WebView Browser Engine**: URL/search detection, Google/DuckDuckGo/Brave/Bing/Wikipedia selector, back/forward/reload/stop/home, progress indicator, desktop/mobile mode, fullscreen HTML5 video, Picture-in-Picture, safe browsing, strict SSL error blocking (invalid certs are never bypassed), tracker blocker, pop-up blocking, copy/share/QR code generation.
- **Multi-Tab Manager**: Memory-managed `WebViewPool`, live tab thumbnails, tab groups, duplicate, close, restore recently closed tabs, Private/Incognito tabs, and tab persistence across app restarts.
- **AI Video Translator (On-Device, No Paid API)**:
  - **Mode A — Original**: Normal audio, no subtitles.
  - **Mode B — Live Hindi Subtitles**: Reads accessible HTML5 `<video>` `textTracks` & DOM captions (or continuous `SpeechRecognizer` microphone fallback) and translates on-device via **Google ML Kit Translation** with latency indicator (`ms`), subtitle customization, and persistent history.
  - **Mode C — Hindi Voice Dubbing**: Speaks translated Hindi sentences using **Android TextToSpeech** (auto-selecting installed female Hindi voices when available), speed presets (`0.75x`, `1.0x`, `1.25x`, `1.5x`), and optional video volume lowering.
  - **Offline Model Manager**: Download, detect, and delete ML Kit translation models directly in the app.
- **Download Manager**: Real Android `DownloadManager` integration with progress sync, active/completed filters, open, share, cancel, delete, and manual URL download.
- **Bookmarks & History**: Room-backed bookmarks with folders, search, edit, JSON import/export via SAF; date-grouped browsing history with search and delete/clear controls.
- **Smart & Extra Tools**: CameraX + ML Kit QR Code Scanner, ZXing QR Generator, Reader Mode with offline extractive summary, Selected Text Assistant (translate/explain/read aloud), Find in Page, Screenshot capture, Save Offline Archive (`.mht`).
- **Privacy & Permissions**: Incognito tabs, site permission manager, camera/mic/location/notification toggles, and one-tap clear history/cookies/cache/WebStorage.

## Known Platform Limitations

- Android restricts internal audio capture via `MediaProjection` consent policies, and DRM-protected streams cannot be captured. When a website blocks audio capture or does not expose captions/text tracks, Shubham Browser clearly informs the user and offers microphone listening via `SpeechRecognizer`.
- Initial ML Kit translation model downloads require internet access once (~30 MB per language); afterwards translation runs offline.

## Build Instructions

```bash
./gradlew assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
