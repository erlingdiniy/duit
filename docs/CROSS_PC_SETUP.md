# duit. — Cross-PC Development & Recovery Guide

Move development, QA, signing, and official releases to any authorized Windows 10/11 PC while maintaining **RM0/month** infrastructure and reusing existing production keys, backend, and automation.

---

## 1. New Windows PC Bootstrap

1. Install **Git for Windows**, **JDK 17** (Eclipse Temurin), **Android Studio / Android SDK** (`platforms;android-35`, `platform-tools`, `build-tools;36.0.0`), and optionally **GitHub CLI (`gh`)** and **Node.js 22**.
2. Clone the repository to any directory without hardcoding usernames:
   ```powershell
   git clone https://github.com/erlingdiniy/duit.git
   cd duit
   ```
3. Run the automated setup script (detects JDK/SDK, creates/repairs `local.properties`, sets env vars; add `-PersistEnv` to save `JAVA_HOME`/`ANDROID_HOME`/`ANDROID_SDK_ROOT` for your Windows user):
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts\setup-dev-env.ps1 -PersistEnv -VerifyBuild
   ```
4. Sign in to GitHub CLI when preparing releases:
   ```powershell
   gh auth login
   ```
5. Optional AI tools on the new PC:
   - **Claude Code**: reads [`CLAUDE.md`](../CLAUDE.md), [`AGENTS.md`](../AGENTS.md), and `.claude/skills/`.
   - **Google Antigravity**: reads [`AGENTS.md`](../AGENTS.md) and `.agents/skills/`.

---

## 2. Production Signing & Firebase Config Recovery

Public source builds (`assembleDebug` / `assembleBeta`) compile and pass unit tests even **without** `google-services.json` or `duit-beta.p12`. For official `com.diniy.duit.beta` production signing and FCM messaging, restore the encrypted recovery package rather than regenerating keys.

- **Critical Rule:** **NEVER** regenerate `duit-beta.p12`. In-place updates require `CN=duit. Beta` certificate SHA-256 `e26f499ec2524650f5fbb7cf139e62f3de7dd001ad1afbbe1718034a2b785d14`.
- **Creating/Updating Recovery Vault (on original PC):**
  ```powershell
  powershell -NoProfile -ExecutionPolicy Bypass -File scripts\export-signing-recovery.ps1
  ```
  Saves `duit-signing-recovery.duitvault` (PBKDF2-HMAC-SHA256 x 600,000 + AES-256-CBC + HMAC-SHA256) outside Git under `%USERPROFILE%\Documents\duit-release-staging\recovery\`. Move it via encrypted/offline media or password manager attachment — never commit it to Git.
- **Restoring on a New Authorized PC:**
  ```powershell
  powershell -NoProfile -ExecutionPolicy Bypass -File scripts\restore-signing-recovery.ps1 -ArchivePath "D:\SecureBackup\duit-signing-recovery.duitvault"
  ```
  Restores `duit-beta.p12` to `%LOCALAPPDATA%\duit-beta-signing\duit-beta.p12` and `google-services.json` to `app\src\beta\google-services.json` after verifying HMAC & file SHA-256 checksums.
- **Optional Env Var Overrides:** set `$env:DUIT_BETA_KEYSTORE` or `$env:DUIT_RELEASE_STAGING` if storing assets outside default locations.

---

## 3. Building, Interactive Signing & Releasing

```powershell
# 1. Full regression + release isolation check
.\gradlew.bat :app:testDebugUnitTest :app:testBetaUnitTest :app:assembleDebug :app:assembleBeta :app:verifyBetaReleaseIsolation --no-daemon --max-workers=1

# 2. Interactive production signing (never stores/logs password)
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\sign-apk.ps1
# Or add -OpenWindow to launch a standalone CMD prompt window

# 3. Publish approved release (erlingdiniy/duit-beta only; keep notes user-facing)
gh release create vX.Y.Z "<staging>\duit-X.Y.Z.apk#duit-X.Y.Z.apk" --repo erlingdiniy/duit-beta --title "duit. vX.Y.Z" --notes-file docs\RELEASE_NOTES_vX.Y.Z.md
```

Verify OTA endpoint (`https://api.github.com/repos/erlingdiniy/duit-beta/releases/latest`) and confirm a single **Automated Release Notifications** run completes on `erlingdiniy/duit-beta`.

---

## 4. Wireless ADB & Device Safety

Android Studio / ADB keys (`%USERPROFILE%\.android\adbkey`) are per-PC, so a new PC must pair once with the phone's **Wireless Debugging** menu (`Pair device with pairing code`):

```powershell
# 1. Pair once from a new PC (prompts interactively for 6-digit pairing code)
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\connect-wireless-adb.ps1 -Pair 192.168.x.x:xxxxx

# 2. Connect or discover mDNS service on future sessions
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\connect-wireless-adb.ps1

# 3. Read-only version & backup check (always pass -Serial explicitly)
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\connect-wireless-adb.ps1 -Serial <device-serial> -CheckApp
```

Never run untargeted `gradlew install*` or `connected*AndroidTest` while your phone is attached.

---

## 5. Backend & Infrastructure Portability (RM0 Existing Stack)

Do **not** provision duplicate Workers, D1 databases, or Firebase projects from a new PC:

| Component | Repo / Endpoint | Recovery / Reauthorization on a New PC |
|---|---|---|
| **Public App Source** | `erlingdiniy/duit` (`main`) | `git clone` + `gh auth login` |
| **Public OTA & Releases** | `erlingdiniy/duit-beta` | Automated via `gh release create`; public `/releases/latest` verified by SHA-256 + cert pin |
| **Release Notifications (FCM)** | `erlingdiniy/duit-beta/.github/workflows/release-notifications.yml` | Runs keyless on GitHub Actions via Google Cloud WIF (`ENABLE_LIVE_FCM_DISPATCH=true`) |
| **Mission Control Backend** | Private repo `erlingdiniy/duit-developer-console` + Cloudflare Worker `duit-mission-control.erlingdiniy.workers.dev` & D1 | `git clone https://github.com/erlingdiniy/duit-developer-console.git` when backend edits are needed; run `npx wrangler login` only if redeploying Worker |
| **Firebase & GA4** | Firebase project `duit-beta` | Package config restored via `restore-signing-recovery.ps1` (`app/src/beta/google-services.json`); console access uses Google account sign-in |
| **Owner Mode Device Key** | Android Keystore ECDSA key on owner's phone + D1 enrollment | Lives on phone hardware across app upgrades; if moving to a **new phone**, run `scripts\enroll-device.mjs` in `duit-developer-console` and revoke the old device via `scripts\revoke-device.mjs` or Dev Center Settings |
| **Feedback (`Code.gs`)** | Google Apps Script & Cloudflare Worker `/v1/feedback` | Already wired via `gradle.properties` (`duitDevBackendUrl`) + Mission Control Worker |
| **Crashlytics, Remote Config, GA4** | Same Firebase project `duit-beta` (Spark, free) | Nothing to install for builds; dashboards via Google sign-in. Collection stays opt-in in the app (consent). Never enable billing. |
| **Keyless WIF (GitHub → Google Cloud)** | Workload Identity pool bound to `erlingdiniy/duit-beta` Actions; service account with `roles/cloudconfig.admin` + FCM sender role | No keys to copy. Only for admin changes: `gcloud auth login` with the owner Google account. Release dispatch needs nothing from the new PC. |
| **Local Developer Console** | `duit-developer-console` (`npm start` → `node server/index.mjs`) | `git clone`, `npm install`, `gh auth login`; FCM single-device tests use a short-lived `gcloud auth print-access-token` (never a stored key). |

**Signing & secrets are never in Git.** `duit-beta.p12` and `google-services.json` travel only inside the encrypted `.duitvault` (moved by USB/password manager), restored with `scripts\restore-signing-recovery.ps1`.
