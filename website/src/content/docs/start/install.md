---
title: Install the alpha
description: Install the signed FireEscape alpha APK on an Android TV or Google TV device and set it as home.
---

**Status: alpha.** The launcher is usable as a home screen, but it has not yet completed
its week-on-device validation (roadmap M1.5). Expect rough edges; keep your stock
launcher available.

## Get the APK

Each run of the **Alpha release** workflow on
[GitHub Actions](https://github.com/JaysenDraney/FireEscape/actions/workflows/release.yml)
builds and signs `launcher-release.apk` and uploads it as the `fireescape-alpha`
artifact. The signing key lives in repository secrets, never in the repository.

## Install

1. Enable developer options on the TV (Settings → Device Preferences → About → click
   Build number seven times), then enable USB debugging or network debugging.
2. From a computer on the same network:
   ```
   adb connect <tv-ip>:5555
   adb install -r launcher-release.apk
   ```
   Or copy the APK to a USB stick and sideload it with a file manager on the TV.

## Set it as home

- On Android TV / Google TV: Settings → Apps → see all apps → FireEscape → set as home
  where the device offers it, or press HOME and choose FireEscape when prompted.
- If the device keeps its stock launcher on HOME (some Google TV builds do), launch
  FireEscape from the apps row instead; the M1.5 device-week will document per-device
  behavior.

## What works in the alpha

- Installed apps on the home screen, opened with the D-pad; Back returns home.
- Launch-source and wallpaper plugins (see the reference plugins in the repository),
  theme packs, permission screens, and a signed plugin index.
- Everything is tested on a Google TV API 36 emulator in CI, including the release
  build itself.

## What is not done yet

- The week-on-real-device validation (M1.5).
- Row schedules and editing UI (Phase 2).
