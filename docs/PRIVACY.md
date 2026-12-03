# duit. Privacy Policy

**Effective date:** 3 December 2026  
**Applies to:** the public duit. Android app (`com.diniy.duit.beta`), version `12.0.0` and compatible public releases distributed through GitHub Releases (`erlingdiniy/duit-beta`). Personal builds built from source (`com.diniy.duit`) and local QA benchmark builds (`com.diniy.duit.bench`) declare no `INTERNET` permission and exclude online endpoints.

duit. is a local-first personal finance app made by an independent developer (GitHub: **erlingdiniy**). This policy explains what the app stores on your device, what limited network connections the public release makes, and the controls you have.

## 1. Summary

- Your financial records, business ledgers, smart card records, and attached receipts stay on your phone. There is no developer account and no developer cloud database storing your ledger.
- The public release (`com.diniy.duit.beta`) goes online for at most six limited purposes:
  1. Checking GitHub Releases (`erlingdiniy/duit-beta`) for app updates.
  2. Sending feedback **you choose** to submit.
  3. Browsing, submitting, or voting in **Settings -> Ideas & roadmap** when enabled on public builds.
  4. Receiving **Developer Broadcasts** (release announcements via Firebase Cloud Messaging topic, with advertising IDs disabled).
  5. Sending **anonymous crash and ANR reports** through Firebase Crashlytics **only if you explicitly turn on Crash reporting** in **Settings -> Privacy & Your Data** (off by default).
  6. Sending **privacy-first feature usage counts and coarse startup speed buckets** through Firebase Analytics **only if you explicitly turn on Usage Analytics** in **Settings -> Security & Privacy** or **Settings -> Privacy & Your Data** (off by default, separate from crash reporting).
- Your balances, wallet names, card numbers, transactions, budgets, goals, business invoices, tax notes, receipts, notification texts, and backups are never sent to the developer.
- The app contains no advertising, no ad personalization, and no Advertising ID (`AD_ID`) collection.

## 2. Data stored on your device

duit. stores your wallets, transactions, budgets, savings goals, savings challenges, bills, PayLater plans, debts, optional commission records, Smart Money Calendar reminders, My Tax Pocket relief records, Little Wins Club milestones, Wealth assets/valuations/cashflows, Smart Cards (last 4 digits only — never full card numbers, CVV, or PINs), isolated Business Spaces, Life & Family records, Smart Automation Inbox/rules, and app preferences in the app's private storage on your phone (a local Room SQLite database and DataStore/SharedPreferences files).

- **On-device OCR & statement imports:** Receipt scanning uses Tesseract (`eng` + `msa`) locally on your phone, and CSV/Excel/PDF statement imports parse files locally on your phone without uploading documents or receipt images.
- **Smart Automation (off by default):** When you explicitly grant Android Notification Access and turn on Smart Automation, duit. reads incoming payment notifications locally on your phone to queue draft entries in the Automation Inbox. Your Smart Automation mode preference stays local to this device and is excluded from backups.
- **Receipt Vault attachments:** When you attach a receipt photo, camera capture, or PDF document in Receipt Vault:
  - Images are compressed to JPEG and documents/images are copied into the app's private directory (`filesDir/receipts/`), up to **10 MB per file**.
  - Receipts are never written to your shared photo gallery or public `MediaStore` folders.
  - Temporary camera capture files stored in the app's private cache during import (and QR invite scanning in Shared Finance) are deleted immediately after processing.
- **On-device storage protection:** The local database and receipt files rely on Android's app-private sandbox rather than separate SQLCipher database encryption. Shared Finance spaces (`filesDir/spaces/`) and backup/sync passwords are sealed using keys stored in Android Keystore. On a standard (non-rooted) phone, Android keeps app-private storage isolated from other apps.
- **Android auto-backup is disabled:** `android:allowBackup="false"` is set in the manifest so Android does not automatically copy your database or receipts to Google Drive or device-to-device transfer.
- **Widgets and notifications** can show amounts on your home screen and lock screen. You can mask amounts using Privacy Mode, App Lock, or notification privacy settings.

## 3. Security features

- **App Lock (PIN and biometric):** You can set a 6-digit PIN and optionally enable your device's fingerprint/biometric unlock. Your PIN is never stored in plain text: duit. derives a salted hash (PBKDF2-HMAC-SHA256) protected by a key in the Android Keystore (`AES/GCM/NoPadding`). Repeated failed attempts trigger a cooldown delay.
- While App Lock is enabled, duit. blocks screenshots (`FLAG_SECURE`), hides app content in the recents overview, and hides amounts in widgets, notifications, and the Wear OS companion.
- **Privacy Mode** masks monetary amounts on screen across the app and home screen widgets.

These safeguards reduce casual access on a lost or shared phone; they do not guarantee protection on a rooted or compromised device.

## 4. Backups, Sync & Companions

- **Encrypted backups (`.duitbackup`):** Created manually in **Settings -> Backup & Restore** or automatically via **Automatic Backup** to any folder you pick through Android's system document picker (including your own Google Drive folder).
  - Encrypted with **AES-256-GCM** using a key derived via **PBKDF2-HMAC-SHA256** from the password you enter (auto-backup passwords are sealed locally in Android Keystore).
  - Includes financial records plus Receipt Vault attachment files (up to **12 MB** of raw receipt files per archive, with an overall **32 MB** encrypted backup file cap).
  - The developer never receives your backups or passwords, and **a forgotten backup password cannot be recovered**.
- **Atomic restore:** Restoring verifies the password, archive integrity, and receipt staging before replacing your live database or receipt files. If decryption, validation, or file staging fails, your existing records and receipts remain untouched. Restoring does not overwrite your App Lock PIN.
- **Device Sync (Beta):** Syncs your own devices through an encrypted `.duitsync` file (AES-256-GCM) placed in a folder you choose via Android's document picker, with generation checks, three-way record merge, and automatic local safety backups before replacing records. duit. runs no sync server.
- **Shared Finance (Beta):** Keeps shared household/trip expenses separate from your personal ledger in `filesDir/spaces/`. Syncs through a folder you choose using per-member logs encrypted with AES-256-GCM and signed with ECDSA P-256, verified in person via QR or short invite code and a matching 6-digit safety code. Removing a member rotates the space key for remaining members. No duit. server receives your shared space data.
- **Offline Web & Desktop companions:** Open `.duitbackup` archives locally in your browser using WebCrypto with `Content-Security-Policy: connect-src 'none'` (zero network requests and zero external storage).
- **Wear OS companion (QA / debug builds):** Exchanges Safe to Spend and quick-add expense messages strictly with a paired device carrying the matching app ID and signature. Safe to Spend respects widget masking, and watch quick expenses land in the Automation Inbox for review rather than auto-posting to your ledger.
- **CSV / PDF / Excel exports:** Plain exported files intended for external spreadsheet or document tools. Anyone who can access an exported file can read it.

## 5. Feedback & Public Ideas / Roadmap

- **Feedback (`Settings -> Help & Feedback`):** If you choose to submit feedback, duit. sends only:

| Data | Purpose |
| --- | --- |
| Category (`Bug Report`, `Feature Request`, or `General Feedback`) | Categorize feedback |
| Your message (10–2,000 characters) | Feedback content |
| Your email address (**only if you choose to provide it**) | Allows the developer to reply |
| App version | Identify affected release |
| Random per-install UUID | Rate limiting / spam prevention only |

  - Public builds send feedback over HTTPS to the duit. Mission Control Cloudflare Worker & D1 database (or the legacy Google Apps Script bridge when no Worker endpoint is configured). Nothing else is attached: no wallet names, balances, transactions, receipts, backups, or device logs.
- **Public Ideas & Roadmap (`Settings -> Ideas & roadmap`):** Available only on public builds that declare `INTERNET` and a configured Worker URL.
  - Lets you view the published roadmap, browse approved feature requests, submit a new idea (up to 120-character title + 1,000-character description), or toggle a vote.
  - Uses a random per-install UUID (hashed server-side) solely for duplicate-vote prevention and rate limiting — no account is required and it is never linked to financial records.
  - New feature requests stay private (`pending_review`) until moderated by the developer; private owner notes are never exposed publicly.
- Please never enter PINs, passwords, or private financial details in feedback or feature requests. Standard HTTPS request metadata (such as IP address) is handled under Cloudflare's or Google's infrastructure privacy terms.

## 6. Update checks

Public releases (`com.diniy.duit.beta`) query `api.github.com` for releases under `erlingdiniy/duit-beta` and download verified APK files from GitHub when you choose **Update Now**. Update requests contain no financial or account data, though GitHub receives standard HTTP request metadata (such as your IP address) under GitHub's privacy statement. Downloaded APKs are verified against both their published SHA-256 digest and signing certificate before Android prompts you to install.

## 7. Developer Broadcasts (Public Edition)

Public releases (`com.diniy.duit.beta`) include Firebase Cloud Messaging (FCM) strictly to deliver optional announcement notifications from the developer (for example, critical release notices):

- **Topic subscription only:** The app subscribes only to its active release-channel topic (`duit_beta_broadcasts` for beta builds; `duit_announcements` for stable builds), and automatically unsubscribes from the inactive topic when switching between channels.
- **Advertising IDs disabled:** `google_analytics_adid_collection_enabled` is explicitly disabled (`false`), and `com.google.android.gms.permission.AD_ID` is stripped from [`app/src/beta/AndroidManifest.xml`](../app/src/beta/AndroidManifest.xml).
- **Zero financial or token uploads:** duit. never uploads FCM registration tokens, balances, transactions, or receipts to any developer server. Deep links inside broadcast notifications are restricted to an allowlisted internal screen list (`DeveloperBroadcastSpec`) and never open arbitrary URLs.
- **Controls:** Broadcasts appear on the dedicated **Developer Broadcasts** Android notification channel (`VISIBILITY_PRIVATE` on the lock screen) and can be muted or turned off anytime in Android's system notification settings for duit.
- Google Play Services / Firebase handles push delivery under Google's Firebase privacy terms. Offline personal/source builds (`com.diniy.duit`) omit the Firebase SDK completely.

## 8. Optional Crash Reporting (Firebase Crashlytics)

Public builds (`com.diniy.duit.beta`) include optional Firebase Crashlytics diagnostics strictly to identify fatal crashes, supported Android ANRs, and sanitized technical failure categories:

- **Off by default (explicit opt-in):** Automatic crash reporting is disabled in the manifest (`firebase_crashlytics_collection_enabled = false`) and in app settings until you turn on **Crash reporting** under **Settings -> Privacy & Your Data**.
- **Separate consent & backups isolated:** Turning on Crash reporting never turns on Usage Analytics, and your crash reporting preference stays on your device (it is not included in encrypted financial backups).
- **What is sent when you opt in:** Crash and ANR stack traces, OS version and device model, app version (`versionName` / `versionCode`), and release channel (`stable`, `beta`, or `private_dev`).
- **What is never included:** Wallet balances, transactions, salaries, commissions, debts, savings goals, smart card digits, business documents, Receipt Vault attachments or paths, SQLite database records, usernames, emails, phone numbers, GitHub PATs, OAuth tokens, PINs, or backup passwords.
- **Turning it off:** Toggling **Crash reporting** off in **Settings -> Privacy & Your Data** immediately deletes unsent cached reports and disables crash collection (a full app restart completes teardown).

## 9. Optional Usage Analytics (Firebase Analytics)

Public builds (`com.diniy.duit.beta`) include optional privacy-first Firebase Analytics strictly to measure aggregated app adoption, release channels, coarse startup speed, and generic feature usage:

- **Off by default (explicit opt-in):** `firebase_analytics_collection_enabled = false` is set in the manifest until you explicitly turn on **Usage Analytics** in **Settings -> Security & Privacy** or **Settings -> Privacy & Your Data**.
- **Separate consent & backups isolated:** Usage Analytics is independent from Crash reporting, and your analytics consent choice is never included in encrypted `.duitbackup` archives.
- **Advertising & cross-app tracking permanently disabled:** Android Advertising ID (`AD_ID`), ad services permissions, `ad_storage`, `ad_user_data`, `ad_personalization`, and user ID assignment (`setUserId`) are permanently disabled or stripped, even when Usage Analytics is turned on.
- **Strict allowlisted events only:** When enabled, duit. only sends generic non-financial events (`feature_used` with an allowlisted module key such as `smart_cards`, `wealth`, `business_mode`, or `shared_finance`; `onboarding_completed`; `app_updated`; `update_prompt_action`; `theme_selected`; and coarse startup speed buckets `perf_start_fast`, `perf_start_ok`, or `perf_start_slow`). Internal developer/QA builds tag `traffic_type = internal` and `edition_type = private_dev` so they stay excluded from public metrics.
- **Zero financial or personal data:** Balances, wallet names, card numbers, transactions, categories, salaries, commissions, debts, savings amounts, notification text, receipts, business records, emails, phone numbers, PATs, OAuth tokens, PINs, and passwords are never included.
- **Instant withdrawal & data reset:** Turning **Usage Analytics** off at any time immediately disables analytics collection, sets Analytics consent to denied, and calls `resetAnalyticsData()` to clear local instance state and any queued unsent events.

## 10. Supporting the developer

Voluntary donations under **Settings -> Support duit.** are temporarily unavailable. New public releases do not bundle any payment QR code, recipient name, or payment processor. `duit.` stays 100% free and performs no payment tracking.

## 11. Permissions (`com.diniy.duit.beta`)

| Permission | Used for |
| --- | --- |
| `INTERNET` | GitHub update checks, opt-in feedback submission, Public Ideas & Roadmap, FCM broadcasts, and opt-in crash reports / usage analytics (omitted in personal/offline and QA bench builds) |
| `REQUEST_INSTALL_PACKAGES` | Prompting Android's package installer for in-app updates after verification |
| `com.google.android.c2dm.permission.RECEIVE` | Receiving FCM Developer Broadcasts (public edition only) |
| `USE_BIOMETRIC` / `USE_FINGERPRINT` | Optional App Lock fingerprint/biometric unlock |
| `POST_NOTIFICATIONS` | Local money reminders (bills, budgets, savings) and Developer Broadcasts |
| `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `FOREGROUND_SERVICE` | Re-scheduling local WorkManager reminders after device restart |
| `BIND_NOTIFICATION_LISTENER_SERVICE` (optional, user-enabled in Android settings) | Local-only Smart Automation parsing of incoming bank/e-wallet payment notifications into the Inbox (off by default) |

Attaching receipts, scanning QR invites, and saving/syncing files use Android's system `TakePicture` camera intent and Storage Access Framework document picker without requesting broad `CAMERA`, gallery, or external storage permissions. Advertising ID (`com.google.android.gms.permission.AD_ID`) and Android AdServices permissions are explicitly removed (`tools:node="remove"`). duit. never accesses your contacts, location, or microphone.

## 12. Deleting your data

- **Delete all financial data:** **Settings -> Data Management -> Delete All Financial Data** wipes local wallets, smart cards, business spaces, wealth records, transactions, budgets, goals, obligations, tax records, challenges, and Receipt Vault files after confirmation (your PIN, Shared Finance spaces stored separately, and UI settings are managed individually).
- **Shared Finance spaces:** Can be forgotten per space via **Remove this space from my phone** inside the Shared Finance tool.
- **Uninstall duit.:** Removes the app database, preferences, keystore material, Shared Finance local files, and private `filesDir/receipts/` folder from your device.
- **External files you saved** (`.duitbackup` archives, `.duitsync` files, Shared Finance folder logs, and CSV/PDF/Excel exports) remain wherever you stored them until you delete them.
- **Feedback & feature requests:** To request deletion of previously submitted feedback or feature requests, submit a deletion request via **Settings -> Help & Feedback** referencing the approximate date and optional email address used.

## 13. Changes & contact

Updates to this policy are published alongside releases in `erlingdiniy/duit` and `erlingdiniy/duit-beta`.  
For support or privacy requests, please use **Settings -> Help & Feedback** inside the app and avoid posting personal financial data on public GitHub issues.
