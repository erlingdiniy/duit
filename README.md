<p align="center">
  <img src="design/logo/duit-logo-approved.webp" alt="duit. logo" width="140">
</p>

<h1 align="center">duit.</h1>

<p align="center"><b>The Effortless Finance Experience. All your money. Made simple.</b></p>

<p align="center">
  <img alt="Version v12.0.0" src="https://img.shields.io/badge/version-v12.0.0-FF836B?style=for-the-badge">
  <img alt="License Apache 2.0" src="https://img.shields.io/badge/license-Apache_2.0-263B43?style=for-the-badge">
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B_(API_29)-79DCC6?style=for-the-badge">
  <img alt="Local first" src="https://img.shields.io/badge/storage-local--first-FFB84D?style=for-the-badge">
</p>

> **Official Stable Release (`v12.0.0` / `com.diniy.duit.beta`, `versionCode 12000000`)**  
> Signed APK downloads and in-app updates come from [`erlingdiniy/duit-beta`](https://github.com/erlingdiniy/duit-beta/releases); source code lives here in [`erlingdiniy/duit`](https://github.com/erlingdiniy/duit). v12.0.0 keeps the same package ID and signing certificate, so it installs in place over v11.1.1 and keeps your data. Make an encrypted backup under **Settings -> Backup & Restore** first.

`duit.` is a local-first personal finance app for Android. Track wallets and cards, see what is safe to spend until payday, plan bills, budgets and savings, and keep receipts, all without creating an account. Your financial records stay on your phone unless you export a backup.

---

## Features

- **Three themes, Light / Dark / Follow System:**
  - **Verde.** with Plus Jakarta Sans typography.
  - **Pure Liquid Glass** with LOW / MID / HIGH glass intensity (AGSL refraction on Android 13+, frosted blur on Android 12, clean translucent surfaces on Android 10-11).
  - **Candy Bubble 2.0** with Fredoka display and Nunito body type.
- **English and Bahasa Melayu**, switchable in Settings.
- **Guided onboarding:** a short welcome, feature introduction, permission setup and Getting Started tips.
- **Wallets & Cards:** cash, bank, e-wallet, savings, debit and credit cards in one place, with premium bank card designs and your own card artwork. Credit card balances are tracked as money owed.
- **Exact accounting:** every amount is stored and calculated in whole sen (`Long`), so there is no rounding drift.
- **Safe to Spend:** what is left for the current pay cycle after upcoming commitments and protected savings.
- **Personal, Business and Shared Finance:** separate spaces so business and shared money do not mix with your personal ledger.
- **Planning tools:** budgets (including a 50/30/20 starter), savings goals, bills, PayLater and debts, Smart Money Calendar, savings challenges and calculators.
- **Malaysian money tools:** salary, PCB, income tax, zakat and PTPTN estimators, plus My Tax Pocket.
- **Receipt Vault:** attach PDF, JPG or PNG receipts; files stay in private app storage and are included in encrypted backups.
- **Automatic Tracking (Beta):** optional, on-device reading of bank and e-wallet notifications into an Inbox for you to confirm.
- **Insights** and **Home screen widgets**.
- **Security:** 6-digit App Lock PIN (salted PBKDF2, Android Keystore), optional biometric unlock, screenshot blocking, and one-tap Privacy Mode amount masking.
- **Backups:** password-encrypted (AES-256-GCM) `.duitbackup` files with safe staged restore, plus CSV export.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/01-home-pure-light.png" alt="Home — Pure Liquid Glass (Light)" width="200">
  <img src="docs/screenshots/02-home-pure-dark.png" alt="Home — Pure Liquid Glass (Dark)" width="200">
  <img src="docs/screenshots/03-wallets-candy-light.png" alt="Wallets — Candy Bubble 2.0 (Light)" width="200">
  <img src="docs/screenshots/04-activity-candy-dark.png" alt="Activity — Candy Bubble 2.0 (Dark)" width="200">
</p>
<p align="center">
  <img src="docs/screenshots/05-planning-pure-light.png" alt="Planning — Pure Liquid Glass (Light)" width="200">
  <img src="docs/screenshots/06-insights-pure-dark.png" alt="Insights — Pure Liquid Glass (Dark)" width="200">
  <img src="docs/screenshots/07-receipt-vault-candy-light.png" alt="Receipt Vault — Candy Bubble 2.0 (Light)" width="200">
  <img src="docs/screenshots/08-receipt-preview-pure-dark.png" alt="Receipt PDF Preview — Pure Liquid Glass (Dark)" width="200">
</p>
<p align="center"><sub>Captured with synthetic demo data from an earlier version. No real financial data or personal receipts are included.</sub></p>

---

## Requirements

- **OS:** Android 10 (API 29) or higher
- **Target SDK:** Android 15 (API 35)

---

## Installation (Official Stable APK)

1. On your phone, open the [`erlingdiniy/duit-beta` Releases](https://github.com/erlingdiniy/duit-beta/releases) page for `v12.0.0` and download **`duit-12.0.0.apk`** under **Assets**.
2. *(Recommended)* Check the APK SHA-256 against the value on the release page:
   ```bash
   sha256sum duit-12.0.0.apk
   ```
   ```powershell
   Get-FileHash .\duit-12.0.0.apk -Algorithm SHA256
   ```
3. Tap the APK to install. If asked, allow your browser or file manager to install unknown apps.

**Upgrading:**
- Installing over v11.1.1 (manually or with the in-app updater) keeps your wallets, cards, transactions, budgets, savings, receipts and settings. Back up first as a precaution.
- The in-app updater checks the download's SHA-256 and signing certificate before Android installs it.
- Android cannot downgrade 12.0.0 to an older version without uninstalling.

---

## Building from Source

### Prerequisites
- **JDK 17**
- **Android SDK 35** (`compileSdk = 35`, `minSdk = 29`)

### Personal / Offline Builds (`com.diniy.duit`)
Personal builds remove the `INTERNET` permission and leave out Firebase completely:

```powershell
# Debug build
.\gradlew.bat :app:assembleDebug

# Unsigned release build (R8 enabled)
.\gradlew.bat :app:assembleRelease
```

### Public Release Build (`com.diniy.duit.beta`)
```powershell
.\gradlew.bat :app:assembleBeta
```

- Signing keystores (`.p12` / `.jks`), passwords and `app/src/beta/google-services.json` are kept out of version control. Source builds without them still compile and pass unit tests; FCM broadcasts simply stay off.
- Official signing reads `DUIT_BETA_KEYSTORE`, `DUIT_BETA_STORE_PASSWORD`, `DUIT_BETA_KEY_ALIAS` and `DUIT_BETA_KEY_PASSWORD` (see [`app/build.gradle.kts`](app/build.gradle.kts)).

### Running Tests
```powershell
.\gradlew.bat :app:testDebugUnitTest :app:testBetaUnitTest
```

---

## Local-First Architecture & Privacy

- **No account:** wallets, transactions, goals, budgets, commitments and receipts live in the app's private Room database and DataStore on your phone.
- **No Android auto-backup:** `android:allowBackup="false"` stops Android from uploading your records to Google Drive. Backups and Device Sync (Beta) only go where you choose, and are encrypted.
- **No ads:** no advertising SDKs; the advertising ID and AdServices permissions are removed.
- **Optional analytics and crash reports:** Firebase Analytics and Crashlytics are off until you turn them on in Settings, and never include balances or transactions.
- **Network use in public builds (`com.diniy.duit.beta`):**
  1. **Update checks:** GitHub Releases (`erlingdiniy/duit-beta`), with SHA-256 and signing certificate checks before install.
  2. **Help & Feedback, Ideas & Roadmap (opt-in):** only what you type, plus app version and a random install ID.
  3. **Developer Broadcasts (FCM):** release announcements on the stable topic, with no financial data sent.

See [`docs/PRIVACY.md`](docs/PRIVACY.md) for the privacy policy and [`docs/RELEASE_NOTES_v12.0.0.md`](docs/RELEASE_NOTES_v12.0.0.md) for the v12.0.0 release notes.

---

## Known Limitations (`v12.0.0`)

- **No bank connection:** duit. does not log in to your bank and does not show live bank balances.
- **Automatic Tracking (Beta):** tested with sample notification formats. Real bank and e-wallet formats can differ, so every item waits in the Inbox for your confirmation.
- **Beta features:** bank statement import, receipt OCR, Device Sync, and Shared Finance (QR / invite code) are Beta and have limited real-world testing.
- **Estimates, not official figures:** salary, PCB, tax, zakat and EPF results are estimates and are not a substitute for LHDN, KWSP or your employer's figures.
- **Database encryption scope:** the on-device database relies on Android's private app storage, not SQLCipher. Exported `.duitbackup` files are encrypted with your password, and a forgotten backup password cannot be recovered.
- **Size limits:** receipts are capped at `10 MB` each; restore payloads at `12 MB` receipts / `32 MB` encrypted file.

---

## Contributing & License

- Contributions and bug reports are welcome! Please read [`CONTRIBUTING.md`](CONTRIBUTING.md) first, and **never post personal financial balances, transactions, backups or PINs** on GitHub.
- **License:** Apache License, Version 2.0. See [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE) for third-party notices, including SIL Open Font License 1.1 for the bundled **Fredoka**, **Nunito** and **Plus Jakarta Sans** fonts.
