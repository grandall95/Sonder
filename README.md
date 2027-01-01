<p align="center">
  <img src="repo_assets/app_icon_512x512.png" width="120" alt="Sonder app icon">
</p>

<h1 align="center">Sonder</h1>

<p align="center"><em>Your space to feel, reflect, and grow.</em></p>

<p align="center">
  <a href="https://github.com/grandall95/Sonder/releases"><img src="https://img.shields.io/github/v/release/grandall95/Sonder?include_prereleases&label=latest%20release" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPLv3-blue" alt="License: GPLv3"></a>
</p>

<p align="center">
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/grandall95/Sonder"><img src="repo_assets/badge_obtainium.png" height="48" alt="Add to Obtainium"></a>
</p>

<p align="center">
  <img src="repo_assets/feature_graphic_1024x500.png" alt="Sonder feature graphic">
</p>

Sonder is a clean, minimalist, **offline-first mood tracker and reflection journal** for Android. Human emotions are rarely just one word. You can feel grateful and exhausted, hopeful and restless, or calm yet unsettled all in the same afternoon. Sonder is designed to honor that complexity without clutter, accounts, or distractions.

> **Status:** Beta. Current release: **v0.1.3**. Sonder is a solo project, built for one user first and shared as-is.

## Features

- **Temperature check-ins** — Log how you feel in seconds, with the feelings and factors that shaped the moment.
- **850+ feelings catalog** — A deep built-in catalog of feelings and factors, plus fully editable custom feelings and factors of your own.
- **Journaling** — Freeform entries and guided end-of-day reflections, all stored on your device.
- **Insights** — Charts and trends that show how your mood shifts over days, weeks, and seasons, and which factors tend to show up alongside it.
- **Reminders, your way** — Dynamic schedules, custom notification sounds (built-ins plus your own imported sounds), and a passcode lock.
- **Make it yours** — Four interface styles (Material 3, One UI, Frosted Glass, Liquid Glass), seasonal holiday themes, and a true black AMOLED mode.
- **Exports** — Clean PDF and Markdown reports of your journal and check-ins.
- **Backups you control** — Manual and automatic backups in an encrypted `.sonderbackup` format, restorable on any Sonder build.
- **Optional AI reflections** — Bring your own API key (Gemini, OpenAI, Grok, Groq, OpenRouter) or use on-device Gemini Nano. AI is always opt-in, off by default, with per-provider tuning controls and in-app content reporting.
- **Screenings (GitHub build only)** — Optional bi-weekly PHQ-9 and GAD-7 self-checks with trend tracking. These are screening tools, not a diagnosis. See [Two channels](#two-channels) below.

## Screenshots

<p align="center">
  <img src="repo_assets/Screenshot_20270101_082752_Sonder.png" width="180" alt="Sonder screenshot">
  <img src="repo_assets/Screenshot_20270101_082835_Sonder.png" width="180" alt="Sonder screenshot">
  <img src="repo_assets/Screenshot_20270101_082850_Sonder.png" width="180" alt="Sonder screenshot">
  <img src="repo_assets/Screenshot_20270101_082855_Sonder.png" width="180" alt="Sonder screenshot">
</p>

More in the [`repo_assets/`](repo_assets/) folder.

## Download

Grab the latest APK from [**GitHub Releases**](https://github.com/grandall95/Sonder/releases), or tap the **Add to Obtainium** button above to install and auto-update through [Obtainium](https://github.com/ImranR98/Obtainium). Release files are named:

```
Sonder-v[VERSION]-[BUILD]-[CHANNEL].apk
```

- Requires **Android 8.0 (API 26)** or newer.
- All releases are currently marked pre-release.
- Sonder's GitHub build updates itself in-app from GitHub Releases, with SHA-256 verification of every download. It also works well with [Obtainium](https://github.com/ImranR98/Obtainium).

## Two channels

Sonder ships in two flavors from one codebase, sharing the same `applicationId` (`com.aistudio.sonder.kvnqmr`) and fully cross-compatible backups:

| | `github` | `play` |
|---|---|---|
| Distribution | GitHub Releases | Google Play |
| Updates | Built-in GitHub Releases updater | Google Play |
| PHQ-9 / GAD-7 screenings | ✅ Included | ❌ Not included |
| `REQUEST_INSTALL_PACKAGES` | Declared (for the updater) | Not declared |

The Play build is a wellness journal only. Everything else (journaling, insights, themes, exports, backups, optional AI) is identical across both.

## Privacy

- **No account. No ads. No analytics. No data collection.**
- Your journal lives on your device. Nothing leaves it unless you export or back it up yourself.
- AI features are opt-in and use your own provider key; on-device Gemini Nano keeps everything local.
- Sonder is not a medical device, does not diagnose or treat any condition, and is not a substitute for professional care.

## Building

Sonder is a native Kotlin app: Jetpack Compose UI, Room database, OkHttp networking. Built against compileSdk / targetSdk 37, minSdk 26.

```bash
# GitHub flavor (full version)
./gradlew assembleGithubRelease

# Play flavor (wellness only)
./gradlew assemblePlayRelease
```

Release signing is read from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, alias `upload`). GitHub Actions builds and signs both flavors automatically whenever a GitHub Release is published.

See [BUILDING.md](BUILDING.md) for the full build guide, including the flavor guardrails.

## License

Sonder is free software, licensed under the [GNU General Public License v3.0](LICENSE). You may use, study, share, and modify it under the terms of that license; distributed derivatives must remain open source under the GPL.

Copyright © 2026 Gage Randall.
