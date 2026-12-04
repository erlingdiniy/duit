# duit. v12.0.0 — Feature Completion Matrix

Status: **Verified** = code + automated tests + checked on emulator · **Implemented (unverified)** = code + compile, not yet exercised on device or by tests · **Partial** = works with the stated limits · **Blocked** = needs an owner decision or external authorisation · **Not started**.
A screen existing is not "verified". Update this file at every checkpoint. Branch: `feat/v12-dev` (not merged, not published).

## Checkpoint log
- **CP30 2026-12-04** Physical device 120 Hz performance checkpoint (Xiaomi `2602DPT53G`, Android 17 / API 37, `1268x2756`, `120.00 Hz`, Skia Vulkan, `com.diniy.duit.bench` only): added non-destructive `benchmark`-only QA full onboarding preview (`BuildConfig.QA_ONBOARDING_PREVIEW` + `duit_qa_onboarding_preview` + Feature Guide card, +2 EN/BM strings); moved `BankCardCarousel` `pageOffset` + `PrismaticFloatingNav` slide/lens/swell + `LiquidGlassBackdrop` `animatedRefract` into draw phase (`graphicsLayer`/`drawBehind`); added `rememberSaveable` `hasFinishedEntrance` fast-path to `DuitStaggeredEntrance`; removed per-scroll-frame `glassScrollPulse++` recomposition storm and gated `GraphicsLayer` allocations to `LIQUID_GLASS`; skipped `drawContent()` on hidden keep-alive tabs; moved `QuickEntryShortcuts.publish` & `RemoteAppConfig.initialize` to `Dispatchers.IO`. Verified **201 ms** settled cold start (vs `243 ms` baseline, **-17.3%**), `FG T+1.5s` PSS `111,191 KB` (-11.2%) / `FG T+5.0s` PSS `128,234 KB` (-8.2%, `GrVkTextureRenderTarget` `28 → 14`), **0.14%–0.76%** modern `FrameTimeline` jank across all 4 themes Light & Dark + core flows, full `:app:testDebugUnitTest` (`412/412`, 87 suites) and `:app:testBetaUnitTest` (`438/442` w/ 4 `@Ignore` skipped, 95 suites), builds/isolation (`:app:verifyBetaReleaseIsolation` PASS), `core.test.cjs` (`3/3`), and updated staged `duit-12.0.0-qa-bench.apk`.
- **CP29 2026-12-03** `96a388f` Final overhaul verification, documentation & staged QA APKs: restored `ThemeMotion.Verde.pressDampingRatio = Spring.DampingRatioNoBouncy`, added `app/src/test/resources/robolectric.properties` (`application=android.app.Application`) + `DuitApplication.shouldInitializeBackgroundServices()` test isolation hook (zero production change), passed full `:app:testDebugUnitTest` (`412/412`, 87 suites), `:app:testBetaUnitTest` (`438` passed / `4` pre-existing `@Ignore` skipped / `0` fail, 95 suites), builds/isolation, and Node suites, staged updated QA APKs, and closed `docs/v12/OVERHAUL_AUDIT.md`.
- **CP28 2026-12-03** `24baa85` Static perf pass (`@Immutable` UI states, `contentType` keys, `DuitStaggeredEntrance` fast-path), modal `.verticalScroll` crash fix, Bento/320dp/2.0x layout fixes, 24 emulator QA screenshots + 2 MP4 clips (`docs/v12/screenshots/`, `docs/v12/recordings/`), and `-gpu host` benchmarks (`345 ms` settled cold start vs `426 ms`, `45,268 KB` PSS, `7.01%` jank).
- **CP27 2026-12-03** `8618f02` First-time onboarding & setup overhaul (+18 EN/BM strings, shape-safe `.candyPressable`, inline `AppLanguage` picker, optional collapsed starter Bank Card, opt-in Crashlytics/Analytics toggles default OFF, `DevCenterUiShared` Tab role, 0 Kotlin deprecation warnings).
- **CP26 2026-12-03** `59006ad` Rapid `<10s` tactile keypad `TransactionEditorSheet`, per-type smart defaults, optional Smart Card picker, collapsible More details accordion, Activity filter chips & conditional pending Auto Tracking card.
- **CP25 2026-12-03** `45ca19b` Signature `BankCardCarousel` (`HorizontalPager` peek + parallax, detail & preset editor sheets), 11 `DashboardSectionKey` entries + card order backup/DataStore persistence, 8-tier Home hierarchy.
- **CP24 2026-12-03** `79cdc05` Primary 4-tab IA (`Home | Wallets | Activity | Explore`) + preserved trailing Quick Action `+`, unified `WalletsAndCardsScreen`, 6-group `FinancialHubScreen` with Favorites & Financial Spaces, 9-group `SettingsHubScreen` with Motion Intensity UI.
- **CP23 2026-12-03** `f9e7f96` Experience audit (`docs/v12/OVERHAUL_AUDIT.md`), `core/ui/motion/DuitMotion.kt` (all 4 themes + `AnimationIntensity` + `reduceMotion` live wiring), spring `DuitPressIndication`.
- **CP22 2026-12-03** `1b1aa0e`..`85012da` Schema **v20** (`MIGRATION_19_20`, `challenge_skipped_slots` `AUTOINCREMENT id`, `MAX_SCHEMA=20`); Shared Finance optional `"Add my share to my wallet"`; v12 `docs/PRIVACY.md`, Privacy & Your Data, `AppPermissionsScreen` Smart Automation row & `PrivacyDataScreenTest`; complete EN/BM localisation (`2,149` EN / `2,148` MS keys, incl. Hub & Dev Center 4.0) + ProGuard `-keep` for `ModelText` `R$string.m_*` under R8; `PlanningScreen` 2.0x font-scale layout polish & `PrismaticNavigationRail` tablet contrast fix; full emulator QA (`Life & Family`, Smart Cards, Shared Finance, 4 themes, `<360dp`, tablet, 2.0x font, TalkBack tree, profiling) and staged v12.0.0 QA APKs.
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
1. Remaining low-priority copy outside UI: PDF/XLSX export document tables and minor dynamic string builders inside calculator/insight helpers still use English; all core screens, `HomeScreen`, Hub tools (`ModelText` R8-safe), `Life & Family`, Settings/Privacy, onboarding/setup, and Dev Center 4.0 have EN/BM parity (**2,252** EN / **2,251** MS keys, `StringsParityTest`).
2. Merge follow-ups: `challenge_skipped_slots` `AUTOINCREMENT id` completed in schema v20 (`1b1aa0e`); natural-key clashes (same category/rule/milestone created on both devices) are still skipped and listed rather than auto-unified; `submissionId` strings embedding local ids copy as-is; real two-phone Google Drive sync requires signed-in Drive accounts on physical devices.
3. Shared Finance follow-ups: optional `"Add my share to my wallet"` completed (`d38952b`, unit + emulator verified); remaining physical-device blockers: real camera QR scan (`ACTION_IMAGE_CAPTURE` works on emulator up to photo return), live Google Drive shared folder across two accounts (verified by ADB folder copy between emulators only); space keys are intentionally excluded from `.duitbackup` (lost phone rejoins with a new invite); old-key Drive file version history caveat documented.
4. Developer Center 4.0 (spec: `docs/v12/DEV_CENTER_4_SPEC.md`): app side (with EN/BM strings) is on `feat/v12-dev`, backend is on `duit-developer-console` `feat/dev-center-4` (`a3e15d7` + `b0a350a`). Not yet deployed: awaits owner approval to run D1 `0002_dev_center_4.sql` + `wrangler deploy` (`duit-developer-console/docs/DEV_CENTER_4_DEPLOY.md`). Owner Dev Center screens are compiled (`compileDebugKotlin` / `DevCenter4Test`), not live-exercised on emulator (`bench` sets `DEVELOPER_CENTER_ENABLED=false` and omits `INTERNET`). Any ClaudeWaves-inspired redesign awaits owner spec decision (GPL-3.0 code never copied).
5. Remaining real-world/hardware QA (Complete Experience Overhaul + CP30 Xiaomi 120 Hz optimization finished on `feat/v12-dev`): LHDN e-PCB cross-check + bonus/BIK scope, real thermal-receipt OCR, real Malaysian bank PDF/notification formats (all providers remain labeled `Beta`, statutory math labeled estimates), live Google Drive sync / Shared Finance folder + physical camera QR scan, physical Wear OS pairing with signed-in companion app, and physical TalkBack swipe pass (plus live Reduce Motion / Subtle intensity toggle benchmark on device — covered in CP30 by unit suites while screen was locked).

## QA build (isolated, never touches production)
```powershell
.\gradlew.bat :app:assembleBenchmark "-PduitPersonalVersionName=12.0.0" "-PduitPersonalVersionCode=12000000" --no-daemon --max-workers=1
.\gradlew.bat :wear:assembleBenchmark --no-daemon --max-workers=1
```
Quote `-P...` in PowerShell so `.` does not split `12.0.0`. `com.diniy.duit.bench`, debug-signed, isolated app data (`BuildConfig.QA_ONBOARDING_PREVIEW = true` only in `benchmark`). Staged copies (outside Git):
- `C:\Users\SV\Documents\duit-release-staging\v12.0.0-qa\duit-12.0.0-qa-bench.apk` (`29,176,208` bytes, `27.82 MiB`, SHA-256 `a929d49bd95e85e6c9c81ff036fc0e8108dcffb4c06781bdea85b15ddef49035`)
- `C:\Users\SV\Documents\duit-release-staging\v12.0.0-qa\duit-12.0.0-qa-wear-bench.apk` (`21,640,671` bytes, `20.64 MiB`, SHA-256 `f35f0f22eedda85fd1eb8ebab66bcb0597568f34b6f83b32a21a4d020862a3df`)

Production `com.diniy.duit.beta` v11.1.1 is untouched. A future public v12.0.0 beta build uses `duitBetaVersionName=12.0.0`, `duitBetaVersionCode=12000000`.

## Database
- Schema **v20** (`MIGRATION_19_20`): rebuilds `challenge_skipped_slots` with `@PrimaryKey(autoGenerate = true) val id: Long = 0L` preserving `rowid -> id` and unique index `(challengeId, slotIndex)`, drops/reinstalls `SyncRecords` triggers (`SyncRecords.AUTO_ID = ORDER.toSet()`), preventing tombstone revival from rowid reuse. Backup `dbSchemaVersion` 20 serializes `id` and restores v11–v19 backups via `optLong("id", 0L)`. `companions/web/duit-core.js` `MAX_SCHEMA = 20`. Tested across all 16 Room migration test chains and verified on emulator upgrade over existing v19 (`QaV19`) data.
- Schema **v19** (`MIGRATION_18_19`: `sync_records` table, unique `syncId`, backfill of every existing row). Triggers `sync_v1_{ins,upd,del}_<table>` on 39 ledger tables (not notification_history) are created on every open (`SYNC_TRIGGERS_CALLBACK`): insert gives a random 128-bit id, Room REPLACE upserts keep it, update bumps `updatedAtMs`, delete leaves a tombstone. Backup `dbSchemaVersion` 19 carries `syncRecords` (validated: known tables, 32-hex ids, unique); older backups get fresh ids on restore; erase-all clears them. Ledger fingerprint ignores them.
- Schema **v18** (`MIGRATION_17_18`: asset_cashflows). Schema v17 (`MIGRATION_16_17`: cards, card_entries, automation_inbox.cardId; additive; tested). Schema v16: `MIGRATION_14_15` (assets, valuations, automation inbox/rules) and `MIGRATION_15_16` (8 business/life tables + `automation_inbox.kind` default PAYMENT) are additive. Tested 14→15, 15→16 and all older chains.
- Encrypted backup `dbSchemaVersion` 16 carries all new tables with FK validation; older backups restore them as empty. Automation mode is device-only (SharedPreferences), not backed up.

## Matrix
| Phase | Feature | Status | Notes |
|---|---|---|---|
| 1 | Schema v15, migration, backup | verified | Spaces (personal/business separation) not started |
| 2 | Explore (Financial Hub, 6 groups, Favorites, Space switcher, search) | Verified | Primary Tab 4; consolidated from 9 legacy groups & Settings `Money tools` |
| 2 | Home 4.0 8-tier hierarchy & Dashboard Studio | Verified | Total Balance + Safe to Spend → Bank Cards carousel → Income/Expenses → Auto Review → Budgets → Commitments → Recent Activity; Calendar + Settings header only |
| 2 | Settings 4.0 9-group hub (Appearance Motion/Theme/Language) | Verified | Removed `Money tools` bloat; exposes `Motion Intensity` (`Minimal`..`Maximum`) & `Reduce Motion` live in `MainActivity` |
| 2 | Onboarding 4.0 (Welcome, Theme & Language inline, optional Bank Card, module choice, Privacy toggles) | Verified | New users only (setup stage); optional starter Bank Card (`MalaysianBankPresets`), zero demo DB records, Crashlytics/Analytics default OFF |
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
| 11 | Shared Finance (Beta): spaces apart from the personal ledger; one encrypted log per member in a shared folder (AES-256-GCM, ECDSA P-256 signatures); invite by QR or 12-character code shown in person (24 h; carries no key: the code is a 60-bit hash of the admin-signed invite placed in the folder, so a swapped admin key is detected); join request sealed to the admin (ECDH) and signed by the joiner; space keys granted only on approval; admin approves only after both phones show the same 6-digit safety code; revoke = new space key wrapped (ECDH + HKDF) for remaining members, later entries from the revoked member ignored; shared expenses, equal split in sen, balances, fewest-steps settle-up, record payment, delete own entries, optional add-my-share to personal wallet | Partial (logic verified; real Drive + physical camera blocked) | Unit tests: invite typo/expiry, pending until approved, forged member/admin/tampered file ignored, admin-signed key grants only, revoke cuts off and re-keys, balances sum to zero, QR round trip, `shareFor` odd-sen split + idempotent `personalShareSubmissionId`. CP22 emulator (`QaRumah`): `"Add my share to my wallet"` button + wallet chooser AlertDialog verified. Two emulators with files copied between them (CP19 rerun): typed code in lower case with O for 0, join request, admin sees pending with matching safety code, approve → "approved, waiting for their phone", joiner approved on first refresh, RM40 expense → RM20 each way. CP18 run: create, invite, join, matching safety code, approve, RM30 expense → RM15 each way on both phones, revoke → revoked phone can't read new data and is told so, history kept. CP20 (two emulators, folder copied by ADB = simulated sync, not real Drive): upgrade from CP18/CP19 rotated the key once on all 3 admin spaces, approved members picked up the new key and re-sealed their files, revoked member stays locked out; expired invite files removed after the clock passed 24 h, handled join files removed; revoked phone removed the space, rejoined with the typed code, safety codes matched, approved; concurrent entries on both phones converged to the same balances; delete propagated; half-written own file repaired on refresh; RM 12.33 split 617/616 sen. Camera: system camera opens from Join, photo returns, "no QR found" shown; scanning the QR itself not done (emulator camera can't aim at the poster) — needs a physical phone |
| 12 | Web + Desktop companions (offline, read-only view of an encrypted `.duitbackup`: overview, transactions, wallets, monthly reports) | Verified | `companions/`. Node tests (`MAX_SCHEMA = 20`) decrypt a fixture made by the real `BackupCryptoEngine` (checksum verified, wrong password and header tampering refused); localhost page in browser pane 412 px and 1440 px; `file://` load checked in headless Edge. CSP `connect-src 'none'`. No sync, no native installer (signing costs money) |
| 12 | Wear OS companion: Safe to Spend glance (hidden until tap; no amounts sent when phone masks widgets), quick expense to the Automation Inbox | Implemented (unverified on device) | Protocol + phone receiver unit tests (inbox insert, replay, bad input), `:wear:assembleBenchmark`. Not run on a watch: no Wear OS image installed, and emulator pairing needs the Wear OS app with a Google sign-in. QA ids only; no production watch build (needs the production key) |
| 12 | Tablet navigation rail; voice entry, interactive notifications | Partial (tablet rail verified; voice/notif not started) | Tablet left NavigationRail (`maxWidth >= 600.dp`) verified at `1600x2560 @ 320dpi` (`tablet-planning.png`), active pill contrast fixed in `85012da` across all 4 themes; full tablet IA/UI overhaul awaits post-v12 phase; voice entry and interactive notifications deferred |
| 13 | Mono. theme (light/dark) | Verified | AA contrast test; dark switch fixed (CP12) |
| 13 | Mono. widget skin (flat white/black cards, ink bars, Widget Studio "Mono." style) | Verified | CP20 emulator: Wallets + Safe to Spend pinned from Widget Studio, Mono light/dark and Candy checked. Fixed: Candy header art, sparkle and coral bar were still drawn on Mono./Verde. widgets |
| 13 | Widget Studio entry + placement | Verified | CP20: "Add to Home screen" pins through the launcher; style switch updates placed widgets |
| 13 | BM localisation: app-language setting (Android 13+ per-app locale, older via attachBaseContext), `values-ms` | Verified (UI) / Partial (exports) | CP30: **2,252** EN / **2,251** MS strings (only `app_name` untranslated), checked by `StringsParityTest`; `ModelText` preserved under R8 minification (`proguard-rules.pro` `-keep class com.diniy.duit.R$string { public static int m_*; }`); `HomeScreen`, `WalletsAndCardsScreen`, `FinancialHubScreen` (Explore), `TransactionEditorSheet`, Onboarding, Settings/Privacy, and Dev Center 4.0 localized. Verified in BM on `emulator-5554` (`09_home_bm_r8.png`, `09b_explore_bm_r8.png`, `Utama | Dompet | Aktiviti | Teroka`). Export PDF/XLSX files remain EN |
| 13 | Custom accents, app icons, Lite mode | Not started | |
| 14 | Developer Center 4.0 | Partial (built, not deployed) | Backend (`duit-developer-console` `feat/dev-center-4`, `a3e15d7` + `b0a350a`): D1 0002 (feedback archive/duplicate/history, 3.0 statuses mapped), public feature requests (review before publish, hashed install id, dedupe, redaction, rate limits) + idempotent votes + owner merge, public roadmap + owner CRUD, Mission Control block (freshness, unavailable ≠ 0), `/v1/admin/performance`, infra D1 latency/last dispatch/quota warnings, GA4 sync fixes. Tests: worker 6/6, console 16/16; app Debug 407/407, Beta 433 (4 skipped), `verifyBetaReleaseIsolation`, `assembleBenchmark`. App: EN/BM strings completed in CP22 (`dc_*`), Inbox statuses + archive/duplicates/notes, Community moderation, Performance, Security Center, Analytics updates, Public `Settings → Ideas & roadmap` (hidden cleanly on offline `bench` builds, verified on emulator). Limits: Crashlytics/Perf read APIs unavailable (console links), no Android vitals (not on Play), backend awaiting owner deployment approval (`0002_dev_center_4.sql` + `wrangler deploy`), Dev Center screens not live-exercised on emulator (`bench` sets `DEVELOPER_CENTER_ENABLED=false` and omits `INTERNET`) |
| 7 | PCB/MTD (LHDN computerised formula, YTD, cat 1/2/3, children, 5-sen rounding, RM10 minimum) | Partial | Formula unit-tested against hand calculation; not yet cross-checked with LHDN e-PCB; bonus/BIK not covered |
| 7 | Road tax (Peninsular private saloon), PTPTN payoff | Verified | Other regions/EV not covered (labelled) |
| 3 | Provider package IDs | Verified | Checked on Google Play listings 2 Dec 2026 |
| 3 | Parser kinds (payment, income, refund, transfer in/out), failed/promo ignored, notification.when dedupe | Verified | 15 synthetic fixtures; real-sample format validation still pending, all providers Beta |
| 10 | Business Spaces (multi-space), customers/suppliers, invoices/quotations/bills/claims, payments, void, quote→invoice, stock with exact milli-units, cash sales/expenses, P&L (accrual), cash flow (cash), AR/AP, PDF/Excel | Verified | Tested lifecycle + isolation from personal ledger; emulator: invoice, payment, P&L, PDF share. Not MyInvois e-invoicing |
| 5 | Financial Assistant (rule-based, EN/BM keywords) | Verified | Supported question list only |
| 9 | Weekly / Yearly replay, PDF + Excel reports | Verified | Business reports too |
| 8 | Debt Dashboard from saved debts + PayLater, debt-free date | Verified | Rates entered per session (not stored) |
| 11 | Wishlist, event/travel budgets, group expenses + settle-up, no-spend challenge, journal | Verified | Settle-up and no-spend unit-tested; CP22 emulator (`Life & Family`): all 5 tabs exercised, synthetic wishlist item persisted across tab switch and deleted cleanly (`life-family.png`) |
| 14 | Smart Cards: debit/credit/prepaid, last 4 only, bank/network, colours, digital card face, linked wallet, card history | Verified | Emulator: card created, purchase + repayment; unit tests for maths, isolation, dedupe |
| 14 | Credit: limit, available credit, statement cycle/balance, minimum due (bps + RM50 floor), due date, repayments, fees/interest, refunds, cashback, points, expiry reminders | Verified | Minimum-payment default 5% / RM50 is configurable per card; not bank-verified |
| 14 | Card liabilities in net worth (no double count with linked debt record) | Verified | |
| 14 | Card matching from notifications ("card ending 1234", single exact match only) | Verified | Synthetic text; real bank formats unvalidated |
| 14 | Tracking monthly limit per card, card spending comparison | Verified | Tracking only, not bank-enforced |
| 2 | Settings 3.0 "Connected devices" group (Device Sync, Automatic Backup) | Verified | Emulator, BM |
| 12 | Automatic encrypted backup to chosen folder incl. Google Drive (system picker), schedule, history, restore | Verified | Emulator: local folder; Google Drive provider not tested on emulator (needs a signed-in Drive app) |
| 15 | Full suite green, isolation check | Verified | See CP30 below |

## Last verification (CP30 — 2026-12-04, Physical Device 120 Hz Performance Checkpoint)
- **Automated unit & node tests** (post-final-optimization, `--no-daemon --max-workers=1`):
  - `:app:testDebugUnitTest`: **412 / 412** pass across **87 suites** (`0` fail, `0` errors, `0` skipped; includes all 16 Room migration chains, `RecordMergeTest`, `SharedSpaceTest`, `Phase5ASecurityAndPrivacyTest`, `Phase5DSettingsBackupRestoreTest`, `LiquidGlassArchitectureTest`, `Phase6ASpatialDesignSystemTest`, `Phase6BScreenRedesignTest`, `StringsParityTest`, `ModelTextTest`, `VerdeThemeTest`, `DevCenter4Test`).
  - `:app:testBetaUnitTest`: **438 pass / 4 pre-existing `@Ignore` skipped / 0 fail / 0 errors** across **95 suites**.
  - Builds & isolation: `:app:assembleDebug` PASS, `:app:assembleBenchmark` PASS (`12.0.0` / `12000000`, `QA_ONBOARDING_PREVIEW=true`), `:app:assembleBeta` PASS, `:app:verifyBetaReleaseIsolation` PASS (`app-beta-unsigned.apk`, 1 manifest, clean DEX/resources/permissions — `QA_ONBOARDING_PREVIEW=false`).
  - Companions: `node --test companions/web/core.test.cjs` **3/3** pass.
- **Physical Device Verification (`192.168.100.5:41761`, Xiaomi `2602DPT53G`, Android 17 / API 37, `1268x2756`, `120.00 Hz` `modeId 3`, Skia Vulkan, `com.diniy.duit.bench` only; `com.diniy.duit.beta` v`11.1.1` / `11001001` untouched)**:
  - **Root-cause verification**: ART dexopt `arm64 [status=speed-profile] [reason=baseline]`. Controlled same-PID `meminfo` + `gfxinfo` GPU cache confirmed `104 -> 144 -> 63.9/78.2 MB` memory variance is transient foreground `Graphics` (`55.1 MB` 4x `1268x2756` BLAST swapchain + `GrVkTextureRenderTarget` scratch targets dropping to `0 MB` when backgrounded), not a Java heap leak. Asynchronous `QuickEntryShortcuts.publish` & `RemoteAppConfig.initialize` verified on `Dispatchers.IO`: all 3 dynamic shortcuts (`add_income`, `add_expense`, `add_transfer`) present in `dumpsys shortcut` across cold starts with zero crashes or app errors in `logcat`.
  - **Controlled Startup & Memory Comparison (Before vs After CP30 optimizations)**:
    | Metric (`Pure` / Default, 120 Hz) | Pre-CP30 (CP29+Preview) | CP30 Optimized | Delta |
    |---|---|---|---|
    | 5x Settled Cold Start (`TotalTime`) | `243, 243, 248, 239, 243 ms` (med **243 ms**; `WaitTime` med `245 ms`) | `184, 201, 205, 199, 215 ms` (med **201 ms**; `WaitTime` med `206 ms`) | **-42 ms (-17.3%)** |
    | Memory FG `T+1.5s` (`TOTAL PSS` / `Graphics`) | `125,216 KB` / `57,470 KB` (`27` `GrVkTextureRenderTarget`) | `111,191 KB` / `46,730 KB` (`13` `GrVkTextureRenderTarget`) | **-11.2% PSS / -18.7% Gfx** |
    | Memory FG `T+5.0s` (`TOTAL PSS` / `Graphics`) | `139,757 KB` / `70,162 KB` (`28` `GrVkTextureRenderTarget`) | `128,234 KB` / `59,598 KB` (`14` `GrVkTextureRenderTarget`) | **-8.2% PSS / -50% targets** |
    | Memory BG `T+3.0s` (`TOTAL PSS` / `Graphics`) | `80,512 KB` / `12,412 KB` (`GPU Cache 2.61 MB`) | `78,175 KB` / `12,164 KB` (`GPU Cache 2.59 MB`) | **-2.9% PSS** |
    | Shared-session `Verde.` Light tour (`TOTAL PSS` / `Graphics`) | `213,252 KB` / `120,738 KB` (before isolation) | `163,700 KB` / `85,038 KB` (isolated) | **-23.2% PSS / -29.6% Gfx** |
    | Quick Action `+` & Tactile Keypad (`gfxinfo`) | `715` frames, **1.26%** modern / `6.57%` legacy, `p99=44 ms` | `785` frames, **0.76%** modern / `16.69%` legacy, `p99=31 ms` | **-0.50 pp modern / p99 -29.5%** |
  - **Isolated 4-Theme Light & Dark 120 Hz Benchmark (`Home` scroll + `BankCardCarousel` swipe + `Wallets -> Activity -> Explore -> Home` tab cycle, CP30)**:
    | Theme & Mode | Frames | Modern `FrameTimeline` Jank | Legacy Jank (>8.33/16ms) | Frame `p50 / p90 / p95 / p99` | GPU `p50 / p99` | `Graphics` PSS / `TOTAL PSS` |
    |---|---|---|---|---|---|---|
    | `Verde.` Light | `1422` | **0.14%** (`2`) | `15.61%` (`222`) | `7 / 10 / 11 / 20 ms` | `2 / 7 ms` | `85,038 KB` / `163,700 KB` |
    | `Verde.` Dark | `1386` | **0.22%** (`3`) | `15.73%` (`218`) | `9 / 10 / 11 / 23 ms` | `3 / 8 ms` | `84,870 KB` / `163,533 KB` |
    | `Mono.` Light | `1426` | **0.21%** (`3`) | `28.61%` (`408`) | `9 / 17 / 18 / 19 ms` | `3 / 11 ms` | `88,226 KB` / `167,031 KB` |
    | `Mono.` Dark | `1370` | **0.51%** (`7`) | `21.31%` (`292`) | `9 / 10 / 11 / 26 ms` | `2 / 7 ms` | `85,030 KB` / `164,341 KB` |
    | `Pure` Light (`LIQUID_GLASS`) | `1946` | **0.15%** (`3`) | `53.13%` (`1034`) | `12 / 18 / 19 / 21 ms` | `5 / 12 ms` | `120,022 KB` / `209,727 KB` |
    | `Pure` Dark (`LIQUID_GLASS`) | `2030` | **0.15%** (`3`) | `53.20%` (`1080`) | `12 / 18 / 19 / 24 ms` | `5 / 11 ms` | `119,562 KB` / `209,853 KB` |
    | `Candy Bubble` Light | `1698` | **0.18%** (`3`) | `25.80%` (`438`) | `10 / 11 / 12 / 16 ms` | `4 / 8 ms` | `120,054 KB` / `203,048 KB` |
    | `Candy Bubble` Dark | `1694` | **0.18%** (`3`) | `40.02%` (`678`) | `10 / 17 / 18 / 23 ms` | `4 / 14 ms` | `134,054 KB` / `216,787 KB` |
  - **Core Flows Exercised on Xiaomi (Pre-CP30 final edit, zero crashes)**: Onboarding QA Preview (`0.73%` modern / `8.62%` legacy, `p50=8 ms`), Home + Carousel (`0.49%` modern / `33.06%` legacy), Explore + Tools (`Budgets`, `Savings Goals`, `Bills & Commitments`, `Debt Dashboard`, `Smart Automation`, `Financial Health`, `Net Worth`, `Zakat`, `Life & Family`, space switch + search: `0.32%–0.87%` modern / `37.75%–39.70%` legacy), Settings 9 groups + `Dashboard Studio` + `Feature Guide` (`Preview full onboarding (QA)` card verified: `2.09%` modern / `28.07%` legacy).
  - **Reduced Motion & Adaptive Low-Spec Fallback**: Verified via `Phase6ASpatialDesignSystemTest` (`SnapSpec` + `0 ms` duration + `1f` press scale under `reduceMotion = true`) and `LiquidGlassArchitectureTest` (`OpticalFallback` on API 29/30 & low-RAM, `FALLBACK` on `GlassIntensity.SUBTLE`, scroll refraction governor); device screen locked (`mDreamingLockscreen=true`) prevented live Appearance Reduce Motion/Subtle toggle capture during final check.
- **Staged QA APK**: `C:\Users\SV\Documents\duit-release-staging\v12.0.0-qa\duit-12.0.0-qa-bench.apk` (`29,176,208` bytes, `27.82 MiB`, SHA-256 `a929d49bd95e85e6c9c81ff036fc0e8108dcffb4c06781bdea85b15ddef49035`).

## Previous verification (CP29 — 2026-12-03, Complete Experience Overhaul)
- **Automated unit & node tests** (all emulators closed, `--no-daemon --max-workers=1`):
  - `:app:testDebugUnitTest`: **412 / 412** pass across **87 suites** (0 fail, 0 errors, 0 skipped; covers `BankCardCarouselTest`, `TransactionKeypadTest`, `Phase6ASpatialDesignSystemTest`, `Phase6BScreenRedesignTest`, `VerdeThemeTest`, `StringsParityTest`, `ModelTextTest`, `RecordMergeTest`, `SharedSpaceTest`, all 16 Room migration chains, `DevCenter4Test`).
  - `:app:testBetaUnitTest`: **438 pass / 4 pre-existing `@Ignore` skipped** (`SavingsGoalFormRenderTest.renderLightAndDark`, `LiveFeedbackSmokeTest.allThreeCategories_andOptionalEmail_reachTheSheet`, `CandySwitchRenderTest.renderSwitches`, `CandyButtonRenderTest.renderButtons`), **0 failures**, **0 errors** across **95 suites** (stabilized via `app/src/test/resources/robolectric.properties` `application=android.app.Application` + `DuitApplication.shouldInitializeBackgroundServices()` test hook on `TestDuitApplication` in `Phase5BSmartNotificationsTest`).
  - `:wear:testDebugUnitTest`: `NO-SOURCE` (Wear OS module compiles cleanly; zero unit test files).
  - Builds & isolation: `:app:assembleDebug` PASS, `:app:assembleBeta` PASS, `:app:verifyBetaReleaseIsolation` PASS (`app-beta-unsigned.apk`, 1 manifest, clean DEX/resources/permissions), `:app:assembleBenchmark` PASS (`12.0.0` / `12000000`), `:wear:assembleBenchmark` PASS (`12.0.0` / `12000000`).
  - Companions & backend: `companions/web/core.test.cjs` **3/3** pass; `duit-developer-console/test/*.test.mjs` **16/16** pass; `duit-developer-console/worker/test/*.test.mjs` **6/6** pass.
- **Overhaul Emulator QA (`emulator-5554`, `duit_test` API 35 x86_64, `com.diniy.duit.bench` v12.0.0 / `12000000`, `-gpu host`, zero physical devices connected)**:
  - Verified permissions isolation via `dumpsys package`: zero `INTERNET`, `AD_ID`, `CAMERA`, or `READ_SMS` permissions (`POST_NOTIFICATIONS: granted=false`). Room v20 data persisted across upgrade.
  - Verified **Home / Wallets / Activity / Explore** navigation + trailing Quick Action `+`, swipeable `BankCardCarousel` (Maybank Debit `4812` + CIMB Credit `9021` `RM 5,000` limit), rapid `<10s` keypad `RM 10,012.50` Income + `RM 35.00` Credit Expense (`Total balance RM 10,012.50`, `Credit owed RM 35.00`, `Available credit RM 4,965.00`, zero double-counting), Explore Favorites/Spaces/search (`zakat`), and 9-group Settings (`Motion Intensity` & `Reduce Motion`).
  - Visual inspection across all 4 themes Light & Dark (`Verde.`, `Mono.`, `Pure`, `Candy Bubble`), Bahasa Melayu under R8 (`Utama | Dompet | Aktiviti | Teroka`, zero R8 crash), `font_scale 2.0`, compact `320dp` (`720x1280 @ 360dpi`), and `800dp` tablet (`1600x2560 @ 320dpi` rail), archived as 24 screenshots (`docs/v12/screenshots/`) and 2 MP4 clips (`docs/v12/recordings/`). Zero crashes in `logcat -b crash`.
- **Performance Comparison (`1080x2400 @ 420dpi`, EN, `font_scale 1.0`, `-gpu host` AMD Radeon RX 6500 XT)**:
| Metric | CP22 Baseline | CP28 Overhaul (`-gpu host`) | Delta |
|---|---|---|---|
| Settled Cold Start (3x) | `473 / 426 / 420 ms` (med **426 ms**) | `345 / 326 / 392 ms` (med **345 ms**) | **-19.0%** |
| Memory (`dumpsys meminfo`) | `TOTAL PSS 47,545 KB` / `RSS 153,764 KB` | `TOTAL PSS 45,268 KB` / `RSS 157,340 KB` | **-4.8% PSS** |
| Frame Janks (`dumpsys gfxinfo`) | `88` frames, `9` janky (**10.23%**) | `157` frames, `11` janky (**7.01%**) | **-3.22 pp** |
| Frame Latency (p50 / p90 / p95 / p99) | `17 / 18 / 19 / 65 ms` | `17 / 25 / 32 / 48 ms` | **p99 -26.2%** |
- **Staged QA APKs** (`C:\Users\SV\Documents\duit-release-staging\v12.0.0-qa\`):
  - `duit-12.0.0-qa-bench.apk`: `29,169,672` bytes (`27.82 MiB`), SHA-256 `e0eb98a9eb4ccd69009d1a09cfd857cae1108955643b9e75bade2b12503f1885`
  - `duit-12.0.0-qa-wear-bench.apk`: `21,640,671` bytes (`20.64 MiB`), SHA-256 `f35f0f22eedda85fd1eb8ebab66bcb0597568f34b6f83b32a21a4d020862a3df`

## Previous verification (CP22 — 2026-12-03, Antigravity takeover)
- **Automated unit & node tests** (emulators closed, `--no-daemon --max-workers=1`):
  - `:app:testDebugUnitTest`: **407 / 407** pass across 85 suites (0 fail, 0 skipped; covers all 16 Room migration chains incl. v19→v20 tombstone test, `RecordMergeTest`, `SharedSpaceTest`, `StringsParityTest`, `ModelTextTest`, `DevCenter4Test`).
  - `:app:testBetaUnitTest` (`-Dorg.gradle.jvmargs=-Xmx1280m` on 8 GB Windows host; after updating `PrivacyDataScreenTest` for v12 section headings): **433 pass / 4 pre-existing `@Ignore` skipped** (`SavingsGoalFormRenderTest`, `LiveFeedbackSmokeTest`, `CandySwitchRenderTest`, `CandyButtonRenderTest`), **0 failures**, **0 errors** across 93 suites.
  - `:wear` module has no `src/test` unit suite; `:wear:assembleBenchmark` verified cleanly.
  - Builds & isolation: `:app:assembleDebug` PASS, `:app:assembleBeta` PASS, `:app:verifyBetaReleaseIsolation` PASS (`1 manifest, clean DEX/resources/permissions`), `:app:assembleBenchmark` PASS (`12.0.0` / `12000000`), `:wear:assembleBenchmark` PASS (`12.0.0` / `12000000`).
  - Companions & backend: `companions/web/core.test.cjs` **3/3** pass; `duit-developer-console/test/*.test.mjs` **16/16** pass; `duit-developer-console/worker/test/*.test.mjs` **6/6** pass.
- **Emulator QA (`emulator-5554`, `duit_test` API 35 x86_64, `com.diniy.duit.bench` v12.0.0 / `12000000`, zero physical devices connected)**:
  - Verified manifest permissions via `dumpsys package`: zero `INTERNET`, `CAMERA`, `AD_ID`, or `READ_SMS` permissions requested on `bench`.
  - Upgrade launch over existing `QaV19` DB survived `MIGRATION_19_20` with zero Room/SQLite logcat errors.
  - Settings & Privacy: `Ideas & roadmap` hidden on offline `bench` build; `Privacy & Your Data`, `Privacy & Security` summary, and `App Permissions` (incl. `Smart Automation (Notification Access)`) verified with zero accessibility issues (`privacy-v12.png`).
  - Features exercised: `Life & Family` all 5 tabs (`life-family.png`, synthetic wishlist persistence + deletion), `Wallets & Cards` (Smart Cards), and `Shared Finance` (`QaRumah` `"Add my share to my wallet"` button + wallet chooser dialog).
  - Themes, font scaling, layouts, UI tree accessibility: checked `Verde.`, `Candy Bubble`, `Pure`, and `Mono.` (`home-verde-light.png`, `home-candy-light.png`, `home-pure-dark.png`); verified `font_scale 2.0` (`font2-planning.png`), `320dp` `<360dp` small screen (`small-screen-hub.png`), `800dp` tablet (`1600x2560 @ 320dpi`, `tablet-planning.png`), and `uiautomator` clickable label/48dp target checks (physical TalkBack gesture pass still open).
  - Performance (`1080x2400 @ 420dpi`, `font_scale 1.0`, EN): 3x cold start `TotalTime` **473 ms / 426 ms / 420 ms** (median **426 ms**; `WaitTime` 476 / 429 / 425 ms); `dumpsys meminfo` **TOTAL PSS 47,545 KB** (~46.4 MiB), **TOTAL RSS 153,764 KB**; `dumpsys gfxinfo` (Home + Hub scroll): **88 frames**, **9 janky (10.23%)** (`legacy: 3 / 3.41%`), **50th 17 ms**, **90th 18 ms**, **95th 19 ms**, **99th 65 ms**.
- **Staged QA APKs** (`C:\Users\SV\Documents\duit-release-staging\v12.0.0-qa\`):
  - `duit-12.0.0-qa-bench.apk`: `28,992,775` bytes (27.65 MiB), SHA-256 `c105f3f80a81cabf9cce26624c54bd8d188f2dd87c6d6d9fb708e6a7bcb375a1`
  - `duit-12.0.0-qa-wear-bench.apk`: `21,640,671` bytes (20.64 MiB), SHA-256 `59f4fb54a183a92727c80736ae07e8fb0c894b98821cca4fce77d145a977f136`
- **Backend deployment prerequisites (`duit-developer-console`, NOT deployed yet)**: D1 migration `0002_dev_center_4.sql` must run before `wrangler deploy` on `feat/dev-center-4` (`b0a350a`); Firebase Console metrics/config sync and live Worker tests require explicit owner approval.

## Previous verification (CP21)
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
