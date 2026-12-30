# TrudelSleep

**English** · [Deutsch](docs/README.de.md) · [Français](docs/README.fr.md)

**A minimalist, eye-friendly baby sleep tracker for Android — free, ad-free, 100% offline & Open Source (FOSS).**

[![License: MIT](https://img.shields.io/badge/License-MIT%20(FOSS)-46509A.svg)](LICENSE)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84.svg)](#installation)
[![No Ads or Tracking](https://img.shields.io/badge/Ads%20%26%20Tracking-None-2E7D32.svg)](#privacy--foss)
[![Languages](https://img.shields.io/badge/Languages-EN%20%7C%20DE%20%7C%20FR-6A7BE8.svg)](#features)
[![Latest Release](https://img.shields.io/badge/Release-v1.1.0-D98A36.svg)](https://github.com/RRothfeld/TrudelSleep/releases/latest)

---

> ### Download the Latest Android APK
>
> **[Download TrudelSleep-v1.1.0.apk (GitHub Release)](https://github.com/RRothfeld/TrudelSleep/releases/latest/download/TrudelSleep-v1.1.0.apk)**
>
> All releases: **[GitHub Releases](https://github.com/RRothfeld/TrudelSleep/releases/latest)** · Direct file in repo: [`apk/TrudelSleep-v1.1.0.apk`](apk/TrudelSleep-v1.1.0.apk)

---

## Privacy & FOSS

- **100% Free & Open Source:** Licensed under the [MIT License](LICENSE) — the entire source code is publicly auditable.
- **No Ads, No Subscriptions, No In-App Purchases.**
- **Zero Tracking & No Account:** No analytics SDKs, no cloud lock-in, no sign-up required.
- **100% Offline:** TrudelSleep does not even request the `INTERNET` permission in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml). All sleep logs remain strictly on your device and can be backed up anytime as open CSV files.

## Screenshots

| Today & Estimate | 7-Day Overview | Home Screen Widgets (`1×1`–`4×1`) | Settings & Languages |
| :---: | :---: | :---: | :---: |
| ![Today screen](docs/screenshots/en/01_today.png) | ![7-day overview](docs/screenshots/en/02_seven_days.png) | ![Home screen widgets](docs/screenshots/en/03_widgets.png) | ![Settings screen](docs/screenshots/en/04_settings.png) |

## Features

- **Multiple Children:** Switch quickly in the app and place dedicated home-screen widgets for each child.
- **One-Tap Sleep Logging:** Large *"Fell asleep now"* / *"Woke up now"* button with live timer, plus manual date/time entry and editing.
- **Quick Timestamp Adjustments:** `-15 min`, `-5 min`, and `+5 min` buttons shift the last recorded timestamp (sleep start while sleeping, last wake-up while awake) — tap repeatedly as needed.
- **Resizable Home Screen Widget:** Displays only the selected child's name and the sleep/awake toggle; adapts seamlessly from **`1×1`** to `2×2` and `4×1`, following the system light/dark theme.
- **7-Day Overview:** Visual 24-hour sleep timeline (day vs. night split cleanly across midnight) with daily averages and editable entries. Older history is preserved permanently in the local database.
- **Sleep Prediction:** 7-day wake-window estimate with automatic day/night separation and time-of-day buckets (with a subtle hint while data is still being collected).
- **Sleep Reminders:** Optional notification before the estimated next nap (default: `30 min` lead time), with a separate toggle to disable evening bedtime reminders.
- **CSV Export & Import:** Export all children together as UTF-8 CSV and import backups with automatic duplicate-free merging.
- **Multilingual & Night Mode:** Available in **English**, **Deutsch**, and **Français** (automatic system language or selectable directly in Settings), with Dark, Light, and System themes.

## Installation

Requires **Android 8.0 (API 26)** or newer.

1. Download the latest APK using the link above ([`TrudelSleep-v1.1.0.apk`](https://github.com/RRothfeld/TrudelSleep/releases/latest/download/TrudelSleep-v1.1.0.apk)).
2. Open the downloaded file on your Android phone (from your notification shade or *Downloads* app).
3. If prompted for the first time, allow **"Install unknown apps"** for your browser or file manager.
4. Tap **Install** — done!

> **Seamless Updates:** All official releases from `v1.0.2` onward are signed with the same release keystore. Newer APKs can be installed directly over your existing app without losing any recorded sleep data.

## Build from Source

Requirements: JDK 17+ (JDK 21 recommended) and Android SDK (API 35).

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

### Project Structure

- `app/src/main/java/de/trudelsleep/app/data/` – Room database, DataStore settings, repository
- `app/src/main/java/de/trudelsleep/app/domain/` – Sleep predictor (`SleepPredictor`), CSV codec (`SleepCsvCodec`), 7-day timeline
- `app/src/main/java/de/trudelsleep/app/notifications/` – Reminder scheduler (`ReminderScheduler`), broadcast & boot receivers
- `app/src/main/java/de/trudelsleep/app/widget/` – Resizable Jetpack Glance widget (`1×1`–`4×1`) & configuration activity
- `app/src/main/java/de/trudelsleep/app/ui/` – Material 3 Jetpack Compose UI (Today, 7 Days, Settings)

## License

This project is licensed under the [MIT License](LICENSE).

## AI Assistance Note

This app was developed with the assistance of **Google Antigravity (Gemini)**.
