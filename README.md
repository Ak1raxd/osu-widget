<p align="center">
  <img src="docs/icon.png" width="110" alt="osu! Widget icon" />
</p>

<h1 align="center">osu! Widget</h1>

<p align="center">
  <b>Your osu! stats on your Android home screen.</b><br/>
  Unofficial, open source and lightweight.
</p>

<p align="center">
  <a href="https://github.com/Ak1raxd/osu-widget/releases/latest">
    <img alt="Download APK" src="https://img.shields.io/badge/Download-APK-FF66AA?style=for-the-badge&logo=android&logoColor=white">
  </a>
  <img alt="Android 7.0+" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-1.9-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
  <img alt="MIT License" src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge">
</p>

<p align="center">
  <img src="docs/screenshots/widgets.png" alt="osu! Widget — 4x2 widgets in dark and light looks" width="100%">
</p>

## Features

- **Two widget sizes** — 4×2 and 2×2, each with its own layout, font size and look.
- **Choose your stats** — PP, top play PP, global/country rank, accuracy, play count, level, time played, total/ranked score, total hits, max combo, replays watched, SS/SSH/S/A counts and **avatar**.
- **Avatar in the top-right corner** (4×2).
- **8 gradient looks** — four dark and four light presets, available in both app themes.
- **Light & dark app theme** and **English / Russian** UI.
- **Font size slider** with live preview. Smaller text on 4×2 fits a third row (up to 9 stats).
- **Live preview** while you set up the widget.
- **Auto-refresh** every ~30 minutes, a manual refresh button, and a one-tap refresh on the widget.
- **No osu! password needed** — only your public nickname.

## Screenshots

| Appearance | Profile |
|:---:|:---:|
| <img src="docs/screenshots/appearance.jpg" width="320" alt="Appearance settings"> | <img src="docs/screenshots/profile.jpg" width="320" alt="Profile settings"> |

## Install

1. Download the latest APK from [Releases](https://github.com/Ak1raxd/osu-widget/releases/latest).
2. Allow installing apps from unknown sources when prompted.
3. Open the app, enter your osu! nickname and press **Save**.
4. Long-press your home screen → **Widgets** → **osu! Widget** → place it.

> Requires **Android 7.0+ (API 24)**.

## How it works

- Reads **public profile statistics** through the osu!api v2.
- The app never asks for your osu! password and never logs into your account.
- Stats are cached for ~5 minutes; the avatar is cached locally.
- No analytics, no ads, no tracking.

> **Unofficial project.** Not affiliated with, endorsed by or supported by osu! / ppy Pty Ltd.

## Build from source

Requirements: **JDK 17**, **Android SDK 34**, Gradle 8.7+.

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

The app talks to a small Cloudflare Worker (`worker/`) that keeps the osu! OAuth client credentials server-side and caches API responses. See [`worker/README.md`](worker/README.md) to self-host it, then set `osuApiBase` in `gradle.properties`.

## Credits

Made by **Akira**.

## License

[MIT](LICENSE)
