---
name: android-device-qa
description: Use when connecting, installing, testing, or screenshotting an Android device or emulator over ADB, especially when a physical phone with production user data is connected.
---

# Android Device & Emulator QA Rules

## Device Targeting Safety
- Run `adb devices -l` (or `.\scripts\connect-wireless-adb.ps1 -ListOnly`) before any ADB operation.
- **Always pass `-s <serial>` explicitly** (or pin `$env:ANDROID_SERIAL`) on every ADB command.
- **Never** run `.\gradlew.bat installDebug`, `installBeta`, or `connected*AndroidTest` while a physical device is attached — Gradle installs to every connected device. Build with `:app:assembleDebug` / `:app:assembleBeta` and install explicitly with `adb -s <emulator-serial> install -r <apk>`.
- **Physical phone rules**: read-only diagnostics only unless the owner gives explicit permission after creating a fresh encrypted `.duitbackup`. Never uninstall `com.diniy.duit.beta`, never run `pm clear`, and never extract private databases or financial records.

## Wireless Debugging Quick Flow
- Pair (first time on a new PC): `.\scripts\connect-wireless-adb.ps1 -Pair <ip:pairing-port>`
- Connect / discover mDNS: `.\scripts\connect-wireless-adb.ps1`
- Read-only installed version & backup timestamp check: `.\scripts\connect-wireless-adb.ps1 -Serial <device-serial> -CheckApp`

## Emulator UI & Verification Tips
- Check foreground window before trusting a screenshot: `adb -s <serial> shell dumpsys window | Select-String mCurrentFocus`.
- Locate UI bounds deterministically with `adb -s <serial> shell uiautomator dump /sdcard/ui.xml` and parse coordinates instead of guessing taps.
- Capture lossless PNGs with `adb -s <serial> shell screencap -p /sdcard/shot.png` followed by `adb -s <serial> pull /sdcard/shot.png <local.png>` (avoid PowerShell `>` redirection on binary `exec-out`).
- Font scale test: `adb -s <serial> shell settings put system font_scale 1.3`, verify layout, then restore `1.0`.
- Production signer cert verification: confirm `apksigner verify --print-certs <apk>` reports `CN=duit. Beta` and SHA-256 `e26f499ec2524650f5fbb7cf139e62f3de7dd001ad1afbbe1718034a2b785d14`.
