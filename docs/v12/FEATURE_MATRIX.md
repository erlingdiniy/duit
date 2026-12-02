# duit. v12.0.0 — Feature Completion Matrix

Status: **verified** = code + unit tests + checked on emulator · **partial** = works with stated limits · **blocked** = needs something outside the repo · **not started**.
A screen existing is not "verified". Update this file at every checkpoint.

## Checkpoint log
- **2026-12-02 · CP1** — Financial Hub + 9 calculators (Long sen, BigDecimal maths), Settings → Tools → Financial Hub. No DB change (still v14). 314 unit tests pass. Isolated QA APK `com.diniy.duit.bench` 12.0.0 (12000000) checked on `emulator-5554`.

## Isolated QA build (never touches production)
```powershell
.\gradlew.bat :app:assembleBenchmark -PduitPersonalVersionName=12.0.0 -PduitPersonalVersionCode=12000000
```
App ID `com.diniy.duit.bench`, debug-signed, own data. Production `com.diniy.duit.beta` (v11.1.1, `11001001`) is untouched. Public v12.0.0 must use `duitBetaVersionCode=12000000`.

## Matrix
| Phase | Feature | Status | Notes |
|---|---|---|---|
| 1 | DB foundation (spaces, assets, liabilities, automation tables) | not started | Next: Room v15 + migration test |
| 2 | Financial Hub (search, groups) | verified | Entry in Settings → Tools; Home entry pending (header stays Calendar + Settings) |
| 2 | Home Dashboard 3.0, onboarding 3.0, Settings regroup | not started | Existing dashboard reorder/hide kept |
| 3 | Notification parsers, Automation Inbox, rules | not started | No provider marked supported until formats validated |
| 4 | OCR, CSV/Excel/PDF import | not started | Receipt Vault (v11) exists |
| 5 | Health score, forecast, anomalies, assistant | not started | Money Personality, Insights (v11) exist |
| 5 | Emergency Fund Planner | verified | `PlanningCalculators.emergencyFund` |
| 6 | Net worth, assets, portfolio | not started | Needs Phase 1 tables |
| 6 | Financial Freedom / retirement projection | verified | Labelled as projection |
| 7 | Salary, EPF, SOCSO, EIS, PCB | partial | Estimates: EPF band approximation, PERKESO RM100-band midpoint (ceiling RM6,000 from Oct 2024), PCB = yearly tax ÷ 12 (not LHDN MTD formula) |
| 7 | Income Tax Estimator (YA 2025) | partial | Resident bands 0–30%, RM9,000 relief, EPF relief cap RM4,000, RM400 rebate ≤ RM35,000. Re-check against HASiL table before public release |
| 7 | Zakat Calculator | verified | 2.5%, nisab = 85 g × user gold price |
| 7 | Tax Relief Tracker | verified (v11) | Existing |
| 7 | EPF/ASB/TH/SSPN/PTPTN trackers, Raya/Wedding/Haji planners | not started | |
| 8 | Housing / personal loan, schedule | verified | Reducing balance |
| 8 | Car loan (flat-rate HP) | verified | |
| 8 | Affordability (DSR) | verified | |
| 8 | Snowball vs Avalanche | verified | Manual entry (3 debts); not yet linked to saved debts |
| 8 | Unified debt dashboard, credit card manager | not started | PayLater/debts (v11) exist |
| 9 | Replay, Wrapped, PDF/Excel reports | not started | |
| 10 | Business Spaces | not started | Needs Phase 1 spaces |
| 11 | Shared finance, bill split, wishlist | not started | Savings Challenges (v11) exist |
| 12 | Drive backup, sync, Wear, desktop, web | blocked | Needs owner decision on OAuth/infrastructure (RM0) |
| 12 | QS tile, shortcuts, voice entry | not started | |
| 13 | Mono. theme, Widget Studio entry | not started | Widget Studio screen exists, entry hidden |
| 14 | Developer Center 4.0 | not started | Existing 3.0 untouched |
| 15 | Perf, security, migration QA | partial | Unit suite green; no DB migration yet |
