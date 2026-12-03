# duit. v12.0.0 — Feature Completion Matrix

Status: **Verified** = code + automated tests + checked on emulator · **Implemented (unverified)** = code + compile, not yet exercised on device or by tests · **Partial** = works with the stated limits · **Blocked** = needs an owner decision or external authorisation · **Not started**.
A screen existing is not "verified". Update this file at every checkpoint. Branch: `feat/v12-dev` (not merged, not published).

## Checkpoint log
- **CP21** `b8c7a8b`..`960fb4b` Shared Finance signed history checkpoints; BM for ~1,000 more strings; Web/Desktop companions; Wear OS companion; Glance widget string crash fix.
- **CP1 2026-12-02** `31d2460` Financial Hub + 9 calculators.
- **CP2** `25ce701` Room v15 (assets, valuations, automation inbox, rules) + backup + engines.
- **CP3** `d58920d` Net Worth, Smart Automation, Financial Health screens; Home "Financial overview".
- **CP4** `09d3272` Mono. theme + `isMatte` / `LocalMatteTokens`.
- **CP5** `c9e5717` Monthly Replay + heatmap, Bill Split, QS tile, launcher shortcuts.
- **CP6** `643ded9` CSV statement import. **CP7** Life goal planner, docs.
- **CP8** `faccb83` LHDN MTD formula, road tax, PTPTN, Play-verified provider IDs, parser kinds, schema v16.
- **CP9** `12c04b6`/`46402e2` Business accounting + Business Mode UI, PDF/XLSX writers, FileProvider in main.
- **CP10** `59a29cb` Assistant, Replay week/month/year + reports, Debt Dashboard, Life & Family.
- **CP20** Shared Finance hardening: kept-history cache (rollback/rewrite/duplicate copies), interrupted-write repair, invite/join cleanup, one-time key rotation for spaces from key-carrying invites, revoke covers members still syncing, title-loss fix, two-tap delete/leave. Mono./Verde. widgets drop Candy art. BM: Home, Transaction editor, Insights, Budgets.
- **CP19** Shared Finance invites hold no key: 12-character typed code (hash of the signed invite in the folder) or QR; join request encrypted to the admin; keys only after approval.
- **CP18** `0c10ea0` Shared Finance (Beta): in-person QR/code invites, safety-code approval, revocable access with key rotation, shared expenses and settle-up. No server.
- **CP17** Record-level three-way merge in Device Sync ("Merge both" with preview), merge base kept per device.
- **CP16** Schema v19: stable sync ids (`sync_records` + SQLite triggers), backups carry them.
- **CP15** `eb35e18`+ Onboarding 3.0 module step, BM/EN app language, Device Sync (Beta), Mono. widget skin, Settings "Connected devices".
- **CP14** `175d4b1` Dividends + XIRR (schema v18 asset_cashflows), masked backup passwords.
- **CP13** `7995c46`..`7f83af3` Smart Cards (schema v17, engine, UI, automation matching), automatic encrypted backup to a chosen folder (Google Drive via system picker).
- **CP12** `bab98a8`+ Tesseract OCR receipt scan, PDF statement import (text + OCR fallback), APK size work, Mono/Verde dark switch fix, asset value history chart.
- **CP11** XLSX import + receipt text parser; Settings 3.0 "Money tools" (Financial Hub, Financial Spaces, Smart Automation, Intelligence); Widget Studio entry enabled; tablet width cap; test heap 1.5 GB.

## Next tasks (resume here)
1. BM localisation, rest of the app: ~700 hard-coded `Text("…")` sites remain (Hub tools, Activity, Planning, sub-settings, dynamic/template strings). Done in CP20: Home, Transaction editor, Insights, Budget sheets (68 keys). `StringsParityTest` keeps keys in sync.
2. Merge follow-ups: `challenge_skipped_slots` needs its own AUTOINCREMENT id (row-id reuse can revive an old sync id); natural-key clashes (same category/rule/milestone created on both devices) are skipped and listed, not unified; `submissionId` strings that embed local ids are copied as-is. Real Google Drive between two physical phones not tested.
3. Shared Finance follow-ups: camera QR scan on a physical phone; a real shared Google Drive folder between two accounts (sync was only simulated by copying files between emulators); optional "add my share to my wallet"; space keys aren't in backups (a lost phone rejoins with a new invite); a member who joins after a revocation can't tell if the revoked member rewrote their own pre-revocation entries (phones that saw them first keep the original); copies of old-key files in Drive version history stay readable to old-key holders. Desktop/Web/Wear companions not started.
4. Developer Center 4.0 (spec: `docs/v12/DEV_CENTER_4_SPEC.md`): built on branches, not deployed. Backend on `duit-developer-console` branch `feat/dev-center-4` needs owner approval to run the D1 migration + Worker deploy (`docs/DEV_CENTER_4_DEPLOY.md` there). Remaining: owner Dev Center UI is English only; screens not emulator-tested (bench has no Dev Center or INTERNET).
5. Settings 3.0: Data Management already has three groups (storage summary, safe resets, delete-all); no further sub-grouping defined. Widget Studio placement verified CP20.
6. QA still open: TalkBack pass, Pure/Candy/Verde screenshots of new screens, small-screen (<360dp), LHDN e-PCB cross-check, real thermal-receipt OCR, real bank PDF layouts, real card notification formats.

## QA build (isolated, never touches production)
```powershell
.\gradlew.bat :app:assembleBenchmark -PduitPersonalVersionName=12.0.0 -PduitPersonalVersionCode=12000000
```
`com.diniy.duit.bench`, debug-signed, its own data. Staged copy: `Documents\duit-release-staging\v12.0.0-qa\duit-12.0.0-qa-bench.apk` (outside Git). Production `com.diniy.duit.beta` v11.1.1 is untouched. A public v12.0.0 later uses `duitBetaVersionName=12.0.0`, `duitBetaVersionCode=12000000`.

## Database
- Schema **v19** (`MIGRATION_18_19`: `sync_records` table, unique `syncId`, backfill of every existing row). Triggers `sync_v1_{ins,upd,del}_<table>` on 39 ledger tables (not notification_history) are created on every open (`SYNC_TRIGGERS_CALLBACK`): insert gives a random 128-bit id, Room REPLACE upserts keep it, update bumps `updatedAtMs`, delete leaves a tombstone. Backup `dbSchemaVersion` 19 carries `syncRecords` (validated: known tables, 32-hex ids, unique); older backups get fresh ids on restore; erase-all clears them. Ledger fingerprint ignores them.
- Schema **v18** (`MIGRATION_17_18`: asset_cashflows). Schema v17 (`MIGRATION_16_17`: cards, card_entries, automation_inbox.cardId; additive; tested). Schema v16: `MIGRATION_14_15` (assets, valuations, automation inbox/rules) and `MIGRATION_15_16` (8 business/life tables + `automation_inbox.kind` default PAYMENT) are additive. Tested 14→15, 15→16 and all older chains.
- Encrypted backup `dbSchemaVersion` 16 carries all new tables with FK validation; older backups restore them as empty. Automation mode is device-only (SharedPreferences), not backed up.

## Matrix
| Phase | Feature | Status | Notes |
|---|---|---|---|
| 1 | Schema v15, migration, backup | verified | Spaces (personal/business separation) not started |
| 2 | Financial Hub (search, groups, 25 tools) | Verified | Settings → Tools, and Home card |
| 2 | Home 3.0 "Financial overview" module | verified | Reorder/hide via existing Home layout; hidden in sample preview |
| 2 | Settings 3.0 "Money tools" group with direct entries | Verified | Emulator checked; remaining sections listed in Next tasks |
| 2 | Onboarding 3.0 (module choice: Home financial overview, commission tracking) | Verified | New users only (setup stage); emulator: overview off → hidden on Home, commission on in Settings. Business tools stay in the Hub (no flag exists) |
| 3 | Notification parser, dedupe, OTP filter, Inbox, rules, learning, 3 modes | partial | Logic unit-tested; listener registers on device. **No provider format validated with real notifications; package IDs need confirmation** |
| 3 | Recurring / subscription detection | verified | In Financial Health |
| 4 | CSV import (preview, mapping, duplicates, idempotent) | verified | |
| 4 | Excel (.xlsx) import | Verified | Dependency-free reader, XXE-safe, same preview/duplicate checks |
| 4 | Receipt OCR (Tesseract, eng+msa, on-device) + review form + Receipt Vault | Verified | Emulator, 10 synthetic receipt photos: totals 10/10, merchants 10/10, dates 10/10, ~0.96 s avg, native heap peak ~80-92 MB. Real thermal receipts will score lower; never auto-saved |
| 4 | PDF statement import (embedded text; OCR for scanned pages) | Partial | Text and scanned synthetic PDFs import with duplicate detection on emulator; no Malaysian bank layout validated yet, every row reviewed |
| 5 | Health score, 30-day projection, anomalies | verified | Rule-based, explained per factor |
| 6 | Net worth, assets with gain, asset value history chart | Verified | Chart uses manual valuations; wallets have no history |
| 6 | Financial freedom projection | verified | |
| 6 | Dividends, contributions/withdrawals, total return, XIRR, 12-month yield | Verified | Unit-tested; emulator CP15: RM10,000 in (2025-12-02), RM500 dividend (2026-06-01), value RM11,000 → gain RM1,500, total 15.00%, XIRR 15.37%, yield 4.54% (hand-checked) |
| 12 | Masked backup / sync passwords | Verified | Emulator CP15: typed text not exposed in the UI tree (bullets only) |
| 6 | Live prices | Not started | Manual values only (no paid data feeds) |
| 7 | Salary, EPF, SOCSO, EIS, PCB | partial | Estimates (EPF bands approximated, PERKESO band midpoint, PCB = yearly tax ÷ 12) |
| 7 | Income tax YA2025, zakat, Raya/Wedding/Haji planner | verified | Re-check tax table with HASiL before public release |
| 7 | EPF/ASB/TH/SSPN tracking | partial | As manual assets in Net Worth; no dedicated trackers |
| 8 | Housing/personal/car loan, affordability, snowball vs avalanche | verified | Debt planner uses manual entry, not saved debts yet |
| 9 | Monthly Replay, heatmap, month-on-month, private share text | verified | Share text has percentages only |
| 11 | Bill split (service + SST) | verified | Offline, not saved |
| 11 | Couple/family sync, shared wallets, wishlist, journal | not started / blocked | Real multi-user sync needs authenticated encrypted backend (owner decision) |
| 12 | Quick Settings tile, launcher shortcuts | verified | |
| 12 | Device Sync (Beta): one AES-256-GCM sync file in a user-chosen folder (Drive via picker), generation-based optimistic concurrency, fast-forward / conflict choice / rollback refusal, safety backup before replacing local data, wrong-password detection | Verified | Unit tests (planner, envelope, round trip, restore fingerprint). Emulator, one device simulating two: push, up to date, wrong password, rollback refused, first-join conflict → pull with safety backup, no false conflict after pull. **Whole-ledger handoff, not record merge, not real-time, not multi-user.** Two real devices + Drive not tested |
| 12 | Stable sync ids for every ledger row (schema v19) | Verified | Unit: migration 18→19 backfill, REPLACE keeps id, tombstones, backup round trip, legacy backups, damaged records rejected, all v1→19 migration chains. Emulator: upgrade with existing data, new wallet, sync push v4 + up to date |
| 12 | Record-level merge ("Merge both"): three-way per column against the last synced file, running totals (wallet balance, paidSen, allocatedSen, stockMilli) add both deltas, timestamps take the later value, other double edits last-writer-wins and listed, delete-vs-edit keeps the row, references re-linked through sync ids (incl. obligation payments and late links), preview before apply, safety backup, one transaction | Verified | 7 unit tests (balances add up, FK relink with clashing local ids, symmetry, no double count with the new base, LWW conflict, delete propagation, polymorphic + second-pass links, reference map vs schema). Two emulators (file copied between them as the shared folder): join, independent wallets on each, merge preview "+1 new", merge → v6, other device pulls, both up to date with 5 wallets |
| 11 | Shared Finance (Beta): spaces apart from the personal ledger; one encrypted log per member in a shared folder (AES-256-GCM, ECDSA P-256 signatures); invite by QR or 12-character code shown in person (24 h; carries no key: the code is a 60-bit hash of the admin-signed invite placed in the folder, so a swapped admin key is detected); join request sealed to the admin (ECDH) and signed by the joiner; space keys granted only on approval; admin approves only after both phones show the same 6-digit safety code; revoke = new space key wrapped (ECDH + HKDF) for remaining members, later entries from the revoked member ignored; shared expenses, equal split in sen, balances, fewest-steps settle-up, record payment, delete own entries | Partial (logic verified; real Drive + physical camera blocked) | Unit tests: invite typo/expiry, pending until approved, forged member/admin/tampered file ignored, admin-signed key grants only, revoke cuts off and re-keys, balances sum to zero, QR round trip. Two emulators with files copied between them (CP19 rerun): typed code in lower case with O for 0, join request, admin sees pending with matching safety code, approve → "approved, waiting for their phone", joiner approved on first refresh, RM40 expense → RM20 each way. CP18 run: create, invite, join, matching safety code, approve, RM30 expense → RM15 each way on both phones, revoke → revoked phone can't read new data and is told so, history kept. CP20 (two emulators, folder copied by ADB = simulated sync, not real Drive): upgrade from CP18/CP19 rotated the key once on all 3 admin spaces, approved members picked up the new key and re-sealed their files, revoked member stays locked out; expired invite files removed after the clock passed 24 h, handled join files removed; revoked phone removed the space, rejoined with the typed code, safety codes matched, approved; concurrent entries on both phones converged to the same balances; delete propagated; half-written own file repaired on refresh; RM 12.33 split 617/616 sen. Unit: kept-history vs rollback/rewrite/duplicates, replayed entries, concurrent entries in any order, 200 random ledgers (exact split, balances zero, settle-up clears in ≤ n-1 steps). Camera: system camera opens from Join, photo returns, "no QR found" shown; scanning the QR itself not done (emulator camera can't aim at the poster) — needs a physical phone |
| 12 | Web + Desktop companions (offline, read-only view of an encrypted `.duitbackup`: overview, transactions, wallets, monthly reports) | Verified | `companions/`. Node tests decrypt a fixture made by the real `BackupCryptoEngine` (checksum verified, wrong password and header tampering refused); localhost page in browser pane 412 px and 1440 px; `file://` load checked in headless Edge. CSP `connect-src 'none'`. No sync, no native installer (signing costs money) |
| 12 | Wear OS companion: Safe to Spend glance (hidden until tap; no amounts sent when phone masks widgets), quick expense to the Automation Inbox | Implemented (unverified on device) | Protocol + phone receiver unit tests (inbox insert, replay, bad input), `:wear:assembleBenchmark`. Not run on a watch: no Wear OS image installed, and emulator pairing needs the Wear OS app with a Google sign-in. QA ids only; no production watch build (needs the production key) |
| 12 | Voice entry, interactive notifications, tablet layouts | not started | Deferred to the UI/IA overhaul (tablet layout is part of it) |
| 13 | Mono. theme (light/dark) | Verified | AA contrast test; dark switch fixed (CP12) |
| 13 | Mono. widget skin (flat white/black cards, ink bars, Widget Studio "Mono." style) | Verified | CP20 emulator: Wallets + Safe to Spend pinned from Widget Studio, Mono light/dark and Candy checked. Fixed: Candy header art, sparkle and coral bar were still drawn on Mono./Verde. widgets |
| 13 | Widget Studio entry + placement | Verified | CP20: "Add to Home screen" pins through the launcher; style switch updates placed widgets |
| 13 | BM localisation: app-language setting (Android 13+ per-app locale, older via attachBaseContext), `values-ms` | Partial | CP21: 1,310 EN / 1,309 MS strings (only `app_name` untranslated), placeholders checked by `StringsParityTest`; templates use positional `%1$s`; lock-screen notifications, shortcuts, QS tile, biometric prompt and model text (onboarding, tax categories, stickers, notification categories, settings sections) via `ModelText.tr()`. Emulator: Home mostly BM at font scale 1.3. Still English: values computed outside Compose (e.g. "5 wallets", "Protected"), wallet type names, PDF/XLSX report content, Insights/LittleWins calculator text, Dev Center (owner-only) |
| 13 | Custom accents, app icons, Lite mode | Not started | |
| 14 | Developer Center 4.0 | Partial (built, not deployed) | Backend (console `feat/dev-center-4`, a3e15d7 + b0a350a): D1 0002 (feedback archive/duplicate/history, 3.0 statuses mapped), public feature requests (review before publish, hashed install id, dedupe, redaction, rate limits) + idempotent votes + owner merge, public roadmap + owner CRUD, Mission Control block (freshness, unavailable ≠ 0), `/v1/admin/performance`, infra D1 latency/last dispatch/quota warnings, GA4 sync fixes (DAU/WAU/MAU from active1/7/28DayUsers, cohort retention, language, new vs returning, feature adoption users, crash-free null when unknown). Tests: worker 6/6, console 16/16; app debug 405/405, beta 435 (4 skipped), verifyBetaReleaseIsolation, assembleBenchmark; bench emulator smoke (cold start, Settings, Financial Health) with no crash. App: Inbox statuses New/Reviewing/Planned/In Progress/Resolved/Rejected + archive view + server duplicates + private owner notes; More → Community (requests + roadmap moderation), Performance (startup buckets, GA4 stability, Firebase Console link), Security Center (read-only); Analytics shows dash when GA4 did not report, week-1 retention, feature adoption, languages; Overview stale/pending badges. Public Settings → Ideas & roadmap (EN+BM, beta builds only). Analytics: 12 v12 module keys, verde theme, consent-gated `perf_start_fast/ok/slow`. Limits: Crashlytics/Performance have no read API (console links), no Android vitals (not on Play), FCM dispatch ≠ delivery, owner UI English only |
| 7 | PCB/MTD (LHDN computerised formula, YTD, cat 1/2/3, children, 5-sen rounding, RM10 minimum) | Partial | Formula unit-tested against hand calculation; not yet cross-checked with LHDN e-PCB; bonus/BIK not covered |
| 7 | Road tax (Peninsular private saloon), PTPTN payoff | Verified | Other regions/EV not covered (labelled) |
| 3 | Provider package IDs | Verified | Checked on Google Play listings 2 Dec 2026 |
| 3 | Parser kinds (payment, income, refund, transfer in/out), failed/promo ignored, notification.when dedupe | Verified | 15 synthetic fixtures; real-sample format validation still pending, all providers Beta |
| 10 | Business Spaces (multi-space), customers/suppliers, invoices/quotations/bills/claims, payments, void, quote→invoice, stock with exact milli-units, cash sales/expenses, P&L (accrual), cash flow (cash), AR/AP, PDF/Excel | Verified | Tested lifecycle + isolation from personal ledger; emulator: invoice, payment, P&L, PDF share. Not MyInvois e-invoicing |
| 5 | Financial Assistant (rule-based, EN/BM keywords) | Verified | Supported question list only |
| 9 | Weekly / Yearly replay, PDF + Excel reports | Verified | Business reports too |
| 8 | Debt Dashboard from saved debts + PayLater, debt-free date | Verified | Rates entered per session (not stored) |
| 11 | Wishlist, event/travel budgets, group expenses + settle-up, no-spend challenge, journal | Implemented (unverified) | Settle-up and no-spend unit-tested; UI not yet exercised on emulator |
| 14 | Smart Cards: debit/credit/prepaid, last 4 only, bank/network, colours, digital card face, linked wallet, card history | Verified | Emulator: card created, purchase + repayment; unit tests for maths, isolation, dedupe |
| 14 | Credit: limit, available credit, statement cycle/balance, minimum due (bps + RM50 floor), due date, repayments, fees/interest, refunds, cashback, points, expiry reminders | Verified | Minimum-payment default 5% / RM50 is configurable per card; not bank-verified |
| 14 | Card liabilities in net worth (no double count with linked debt record) | Verified | |
| 14 | Card matching from notifications ("card ending 1234", single exact match only) | Verified | Synthetic text; real bank formats unvalidated |
| 14 | Tracking monthly limit per card, card spending comparison | Verified | Tracking only, not bank-enforced |
| 2 | Settings 3.0 "Connected devices" group (Device Sync, Automatic Backup) | Verified | Emulator, BM |
| 12 | Automatic encrypted backup to chosen folder incl. Google Drive (system picker), schedule, history, restore | Verified | Emulator: local folder; Google Drive provider not tested on emulator (needs a signed-in Drive app) |
| 15 | Full suite green, isolation check | Verified | See below |

## Last verification (CP21)
- `:app:testDebugUnitTest` 400/400, `:app:testBetaUnitTest` 433 (4 skipped; the test JVM died twice with two emulators running, passed after closing one), `:app:assembleBeta`, `:app:verifyBetaReleaseIsolation`, `:app:assembleBenchmark`, `:wear:assembleBenchmark`; `node --test companions/web/core.test.cjs` 3/3; Dev console 15/15, worker 3/3.
- QA APK `duit-12.0.0-qa-bench.apk` SHA-256 `9fa0e2d00b8df0b36278719da17404e2fd535faca95d1adb2dcd8c2fbaa21a57`; watch `duit-12.0.0-qa-wear-bench.apk` `bc71d21676550acf237e56c44ad1aa4a6a45780cbb172e472f53b80cd4ae8486`.
- Shared Finance (emulators, file copy only, not real Drive): admin refresh writes checkpoints, members accept them with no warning; truncated file repaired; "Shared expense" fallback title.

## Previous verification (CP20)
- `:app:testDebugUnitTest` 394/394, `:app:testBetaUnitTest` 427 (4 skipped), `assembleBeta`, `verifyBetaReleaseIsolation`, `assembleBenchmark` (one task per run).
- Emulators `emulator-5554` (admin) + `emulator-5556` (member), `com.diniy.duit.bench` only; shared folder copied with ADB (simulated sync, not Google Drive). No physical device connected.
- After the device run: own-file warning hidden once the file is rewritten (unit/compile only), blank-title fallback label (compile only).
- QA APK SHA-256 `a415749c991cf44a5b559199f0f77effc3ad47b9bb05c00a17fb6c95674d8a85` (27.7 MB).

## CP19 verification
- `:app:testDebugUnitTest` 390/390, `:app:testBetaUnitTest` 423 (4 skipped), `assembleBenchmark`, `assembleBeta`, `verifyBetaReleaseIsolation`.
- QA APK SHA-256 `e3b1c299263f870aad2fe135fe519aca3de9e7514c74bdcc5bc1eae82fb3e710`.

## CP18 verification
- `:app:testDebugUnitTest` 389/389, `:app:testBetaUnitTest` 422 (4 skipped), `assembleBenchmark`, `assembleBeta`, `verifyBetaReleaseIsolation`. New dependency `com.google.zxing:core:3.5.3` (Apache-2.0, listed in licences); APK +~145 KB.
- QA APK SHA-256 `b80a054cce154b0bf2fd1d3b0c27f4b3b3a609a21f0ec7650723b7ce49e4a713`.

## CP17 verification
- `:app:testDebugUnitTest` 384/384 (twice in a row), `:app:testBetaUnitTest` 417 (4 skipped), `assembleBenchmark`, `assembleBeta`, `verifyBetaReleaseIsolation`.
- Fixed a test leak: CalendarViewModelTest now runs on a plain Application (DuitApplication start-up IO work outlived the test); its DB test and the new sync tests use inline Room executors.
- `onOpen` now checks the trigger count with one query and only recreates triggers when some are missing.
- QA APK SHA-256 `645c9fde9cfadfc08323c6d37fb8aa3904b648bd14f101e3642f05705a8a964d`.

## CP16 verification
- `:app:testDebugUnitTest` 377/377, `:app:testBetaUnitTest` 410 (4 skipped render tests), `:app:assembleBenchmark`. Beta test executor exited mid-run twice with ~1.5 GB free RAM (emulator running); passed on retry after `forkEvery = 50`.
- Emulator: v18→v19 upgrade kept wallets, assets and sync state; per-app locale `ms` survives reinstall (one earlier unexplained reset to `en` was seen once, not reproduced).

## CP15 verification
- `:app:testDebugUnitTest` 373/373 (after updating the Settings route-count guard to 20), `:app:testBetaUnitTest` 390/390, `:app:assembleDebug`, `:app:assembleBeta`, `:app:verifyBetaReleaseIsolation`, `:app:assembleBenchmark` pass (built one at a time: running all four in one long-lived daemon hit a D8/lint OutOfMemory).
- Emulator `emulator-5554`, `com.diniy.duit.bench` only (bench data cleared for the new-user flow): onboarding module step, BM switch, Connected devices, Device Sync scenarios, XIRR/dividends, password masking. Upgrade install kept data.
- QA APK: `Documents\duit-release-staging12.0.0-qa\duit-12.0.0-qa-bench.apk`, SHA-256 `7791fc7d9c01c6d7c8483a77b06db8df86eb26fcae25539f0a5da09765479b7a`.

## Previous verification (CP14)
- `:app:testDebugUnitTest` 357/357, `:app:testBetaUnitTest` 390/390, `connectedDebugAndroidTest` OcrAccuracyTest on emulator-5554, `:app:assembleDebug`, `:app:assembleBeta`, `:app:verifyBetaReleaseIsolation`, `:app:assembleBenchmark` all pass.
- APK size: QA (benchmark) 27.3 MB, beta unsigned 29.5 MB (was ~8 MB before OCR/PDF; 48 MB before size work). Cold start 429-755 ms (3.4 s first run after install), PSS 48 MB.
- Emulator: font scale 2.0 reflows Hub tools without clipping; 1600x2560 @320dpi renders Settings and Hub correctly.
- Emulator `emulator-5554` (API 35 x86_64), QA app: cold start 430 ms / 286 ms (first run after install 2.8 s incl. dexopt), PSS 38 MB, scroll 110 frames, 50th 17 ms, 90th 30 ms, 11.8% janky. No v11 baseline taken on the same run, so no comparison claimed.
- Not tested yet: physical device, TalkBack, Pure/Candy/Verde screenshots of every new screen.
