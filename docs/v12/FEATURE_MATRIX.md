# duit. v12.0.0 — Feature Completion Matrix

Status: **Verified** = code + automated tests + checked on emulator · **Implemented (unverified)** = code + compile, not yet exercised on device or by tests · **Partial** = works with the stated limits · **Blocked** = needs an owner decision or external authorisation · **Not started**.
A screen existing is not "verified". Update this file at every checkpoint. Branch: `feat/v12-dev` (not merged, not published).

## Checkpoint log
- **CP1 2026-12-02** `31d2460` Financial Hub + 9 calculators.
- **CP2** `25ce701` Room v15 (assets, valuations, automation inbox, rules) + backup + engines.
- **CP3** `d58920d` Net Worth, Smart Automation, Financial Health screens; Home "Financial overview".
- **CP4** `09d3272` Mono. theme + `isMatte` / `LocalMatteTokens`.
- **CP5** `c9e5717` Monthly Replay + heatmap, Bill Split, QS tile, launcher shortcuts.
- **CP6** `643ded9` CSV statement import. **CP7** Life goal planner, docs.
- **CP8** `faccb83` LHDN MTD formula, road tax, PTPTN, Play-verified provider IDs, parser kinds, schema v16.
- **CP9** `12c04b6`/`46402e2` Business accounting + Business Mode UI, PDF/XLSX writers, FileProvider in main.
- **CP10** `59a29cb` Assistant, Replay week/month/year + reports, Debt Dashboard, Life & Family.
- **CP14** `175d4b1` Dividends + XIRR (schema v18 asset_cashflows), masked backup passwords.
- **CP13** `7995c46`..`7f83af3` Smart Cards (schema v17, engine, UI, automation matching), automatic encrypted backup to a chosen folder (Google Drive via system picker).
- **CP12** `bab98a8`+ Tesseract OCR receipt scan, PDF statement import (text + OCR fallback), APK size work, Mono/Verde dark switch fix, asset value history chart.
- **CP11** XLSX import + receipt text parser; Settings 3.0 "Money tools" (Financial Hub, Financial Spaces, Smart Automation, Intelligence); Widget Studio entry enabled; tablet width cap; test heap 1.5 GB.

## Next tasks (resume here)
1. Onboarding 3.0 for new users only: add a module-choice step in `feature/onboarding/FirstTimeSetupScreen.kt` (Home FINANCIAL_OVERVIEW, commission, business) writing existing AppSettings; never shown to existing users.
2. Bahasa Melayu: app-language setting (AppCompatDelegate per-app locale) + `values-ms/strings.xml`; move v12 Hub strings to resources first, then legacy screens. Currently English only.
3. Encrypted sync, file-based first: reuse the AutoBackup folder for encrypted change sets with last-writer-wins per record id and a merge preview; then shared-finance invites (exported encrypted space file); desktop/web/Wear companions as separate Gradle modules reading the same encrypted format.
4. Developer Center 4.0 (private Worker repo `duit-developer-console`).
5. Mono. widget skin; remaining Settings sections (Connected Devices, Data Management grouping).
6. QA still open: TalkBack pass, Pure/Candy/Verde screenshots of new screens, small-screen (<360dp), LHDN e-PCB cross-check, real thermal-receipt OCR, real bank PDF layouts, real card notification formats.

## QA build (isolated, never touches production)
```powershell
.\gradlew.bat :app:assembleBenchmark -PduitPersonalVersionName=12.0.0 -PduitPersonalVersionCode=12000000
```
`com.diniy.duit.bench`, debug-signed, its own data. Staged copy: `Documents\duit-release-staging\v12.0.0-qa\duit-12.0.0-qa-bench.apk` (outside Git). Production `com.diniy.duit.beta` v11.1.1 is untouched. A public v12.0.0 later uses `duitBetaVersionName=12.0.0`, `duitBetaVersionCode=12000000`.

## Database
- Schema **v18** (`MIGRATION_17_18`: asset_cashflows). Schema v17 (`MIGRATION_16_17`: cards, card_entries, automation_inbox.cardId; additive; tested). Schema v16: `MIGRATION_14_15` (assets, valuations, automation inbox/rules) and `MIGRATION_15_16` (8 business/life tables + `automation_inbox.kind` default PAYMENT) are additive. Tested 14→15, 15→16 and all older chains.
- Encrypted backup `dbSchemaVersion` 16 carries all new tables with FK validation; older backups restore them as empty. Automation mode is device-only (SharedPreferences), not backed up.

## Matrix
| Phase | Feature | Status | Notes |
|---|---|---|---|
| 1 | Schema v15, migration, backup | verified | Spaces (personal/business separation) not started |
| 2 | Financial Hub (search, groups, 25 tools) | Verified | Settings → Tools, and Home card |
| 2 | Home 3.0 "Financial overview" module | verified | Reorder/hide via existing Home layout; hidden in sample preview |
| 2 | Settings 3.0 "Money tools" group with direct entries | Verified | Emulator checked; remaining sections listed in Next tasks |
| 2 | Onboarding 3.0 | Not started | Mono. already offered in the theme step |
| 3 | Notification parser, dedupe, OTP filter, Inbox, rules, learning, 3 modes | partial | Logic unit-tested; listener registers on device. **No provider format validated with real notifications; package IDs need confirmation** |
| 3 | Recurring / subscription detection | verified | In Financial Health |
| 4 | CSV import (preview, mapping, duplicates, idempotent) | verified | |
| 4 | Excel (.xlsx) import | Verified | Dependency-free reader, XXE-safe, same preview/duplicate checks |
| 4 | Receipt OCR (Tesseract, eng+msa, on-device) + review form + Receipt Vault | Verified | Emulator, 10 synthetic receipt photos: totals 10/10, merchants 10/10, dates 10/10, ~0.96 s avg, native heap peak ~80-92 MB. Real thermal receipts will score lower; never auto-saved |
| 4 | PDF statement import (embedded text; OCR for scanned pages) | Partial | Text and scanned synthetic PDFs import with duplicate detection on emulator; no Malaysian bank layout validated yet, every row reviewed |
| 5 | Health score, 30-day projection, anomalies | verified | Rule-based, explained per factor |
| 5 | Assistant, personality v2, budget recommendations, simulator | not started | Money Personality (v11) exists |
| 6 | Net worth, assets with gain, asset value history chart | Verified | Chart uses manual valuations; wallets have no history |
| 6 | Financial freedom projection | verified | |
| 6 | Dividends, contributions/withdrawals, total return, XIRR, 12-month yield | Verified | Unit-tested (XIRR 10% case, yield, migration 17->18, backup); UI compiled, not yet exercised on emulator |
| 6 | Live prices | Not started | Manual values only (no paid data feeds) |
| 7 | Salary, EPF, SOCSO, EIS, PCB | partial | Estimates (EPF bands approximated, PERKESO band midpoint, PCB = yearly tax ÷ 12) |
| 7 | Income tax YA2025, zakat, Raya/Wedding/Haji planner | verified | Re-check tax table with HASiL before public release |
| 7 | EPF/ASB/TH/SSPN tracking | partial | As manual assets in Net Worth; no dedicated trackers |
| 7 | PTPTN tracker, road tax planner | not started | |
| 8 | Housing/personal/car loan, affordability, snowball vs avalanche | verified | Debt planner uses manual entry, not saved debts yet |
| 8 | Unified debt dashboard, credit card manager | not started | |
| 9 | Monthly Replay, heatmap, month-on-month, private share text | verified | Share text has percentages only |
| 9 | Weekly replay, Yearly Wrapped, PDF/Excel reports | not started | CSV export (v11) exists |
| 10 | Business Mode | not started | Needs Spaces first |
| 11 | Bill split (service + SST) | verified | Offline, not saved |
| 11 | Couple/family sync, shared wallets, wishlist, journal | not started / blocked | Real multi-user sync needs authenticated encrypted backend (owner decision) |
| 12 | Quick Settings tile, launcher shortcuts | verified | |
| 12 | Drive backup, multi-device sync, Wear OS, desktop, web | blocked | Needs OAuth client + owner approval of infrastructure (RM0 rule) |
| 12 | Voice entry, interactive notifications, tablet layouts | not started | |
| 13 | Mono. theme (light/dark) | Verified | AA contrast test; dark switch fixed (CP12). Widgets still use the Pure/Candy skin under Mono |
| 13 | Widget Studio entry | Implemented (unverified) | Entry enabled and opens; widget placement not re-tested |
| 13 | Custom accents, app icons, Lite mode, BM localisation | Not started | |
| 14 | Developer Center 4.0 | not started | 3.0 untouched; Mono maps to Verde tokens there |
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
| 12 | Automatic encrypted backup to chosen folder incl. Google Drive (system picker), schedule, history, restore | Verified | Emulator: local folder; Google Drive provider not tested on emulator (needs a signed-in Drive app) |
| 15 | Full suite green, isolation check | Verified | See below |

## Last verification (CP14)
- `:app:testDebugUnitTest` 357/357, `:app:testBetaUnitTest` 390/390, `connectedDebugAndroidTest` OcrAccuracyTest on emulator-5554, `:app:assembleDebug`, `:app:assembleBeta`, `:app:verifyBetaReleaseIsolation`, `:app:assembleBenchmark` all pass.
- APK size: QA (benchmark) 27.3 MB, beta unsigned 29.5 MB (was ~8 MB before OCR/PDF; 48 MB before size work). Cold start 429-755 ms (3.4 s first run after install), PSS 48 MB.
- Emulator: font scale 2.0 reflows Hub tools without clipping; 1600x2560 @320dpi renders Settings and Hub correctly.
- Emulator `emulator-5554` (API 35 x86_64), QA app: cold start 430 ms / 286 ms (first run after install 2.8 s incl. dexopt), PSS 38 MB, scroll 110 frames, 50th 17 ms, 90th 30 ms, 11.8% janky. No v11 baseline taken on the same run, so no comparison claimed.
- Not tested yet: physical device, TalkBack, Pure/Candy/Verde screenshots of every new screen.
