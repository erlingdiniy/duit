# duit. v12.0.0 — Full Application Bug Hunt Register & QA Coverage Matrix

- **Branch**: `feat/v12-dev`
- **Baseline**: CP43 (`8c891b8`)
- **Quality Target**: Zero known P0/P1/P2/P3 bugs on `com.diniy.duit.bench` (`versionCode = 12000000`, `versionName = 12.0.0`)
- **Production Safety**: `com.diniy.duit.beta` v11.1.1 (`11001001`) untouched; all device testing restricted to isolated emulator `emulator-5554` (`duit_test`) and explicit serials only.

---

## 1. Screen & Module QA Coverage Matrix

Status legend: `AUDIT_OPEN` (audited, fixes queued), `STATIC_OK` (code audited cleanly), `FIXED_UNIT` (code fixed & unit tested), `EMULATOR_PASS` (verified live on emulator), `DEVICE_PASS` (verified on physical Xiaomi), `BLOCKED_EXTERNAL` (requires external hardware/live account/owner backend deploy).

| # | Module / Screen | Bug IDs | Unit Test Status | Live QA Status | Notes |
|---|---|---|---|---|---|
| 1 | Splash Screen | — | Pending | Pending | Cold/warm launch into onboarding or Home |
| 2 | Welcome | BH-027, BH-028, BH-044 | Pending | Pending | Language switch `EN/BM`, restore entry, layout scaling |
| 3 | Feature Introduction (8-category) | BH-027, BH-028 | Pending | Pending | Navigation, Back, Reduce Motion |
| 4 | Personalized Onboarding | BH-026, BH-027, BH-028 | Pending | Pending | `OnboardingGate` PIN ordering, goal state survival, skip/back race |
| 5 | Guided Permissions | BH-035 | Pending | Pending | Notification/NLS denial, skip, return-from-Settings refresh |
| 6 | Privacy Consent | BH-003 | FIXED_UNIT | Pending | Consent defaults, `FLAG_SECURE` under privacy mask, Firebase isolation |
| 7 | PIN & Biometric Setup / App Lock | BH-001, BH-003, BH-026 | FIXED_UNIT (BH-001/003) | Pending | Factory reset wipes companion prefs/files/keys; `FLAG_SECURE` includes `isAnyMaskActive` |
| 8 | Home Dashboard | BH-010, BH-015, BH-022, BH-037 | Pending | Pending | Archived wallet totals, backup CTA Back, Reduce Motion, Privacy Mask |
| 9 | Getting Started Checklist | BH-022 | Pending | Pending | Completion state & navigation links |
| 10 | Wallets | BH-010, BH-029, BH-030 | FIXED_UNIT (BH-010) | Pending | Archived filtering, Sample Preview leak, orphan wallet guard |
| 11 | Bank Cards (Smart Cards) | BH-004, BH-005, BH-014, BH-021, BH-029, BH-030, BH-039 | FIXED_UNIT (BH-004/005/014/021) | Pending | `last4In` match, unkeyed `CardForm`, cashback/refund category & `submissionId`, card delete reconciliation |
| 12 | Custom Card Artwork | BH-001 | FIXED_UNIT | Pending | Factory reset wipe in `DuitApplication`, EXIF-stripped local storage |
| 13 | Quick Action Sheet | BH-040 | Pending | Pending | Trailing `+` behavior, Reduce Motion, touch feedback |
| 14 | Transactions & Keypad Sheet | BH-014, BH-015, BH-021, BH-040 | FIXED_UNIT (BH-014/015/021) | Pending | Delete/edit reconciliation (`CardEntry`, commission, commitment), keypad cap, balance mask |
| 15 | Categories | BH-015, BH-043 | FIXED_UNIT (BH-015) | Pending | EN/BM strings, color contrast |
| 16 | Commission & Company Commission | BH-014, BH-016, BH-021 | FIXED_UNIT | Pending | Payment delete/edit reconciliation, Long overflow, privacy mask |
| 17 | Activity Screen | BH-014, BH-021 | FIXED_UNIT | Pending | Filter/search, edit/delete links, privacy mask |
| 18 | Explore (4-Group Hub) | BH-022, BH-038, BH-043 | Pending | Pending | Keep-alive BackHandler hijack, Verde Light contrast, BM parity |
| 19 | Universal / Explore Search | BH-038, BH-043 | Pending | Pending | EN/BM keyword parity, result routing |
| 20 | Budgets & 50/30/20 Starter | BH-016, BH-021, BH-029, BH-040 | FIXED_UNIT (BH-016/021) | Pending | Long sen math, overflow guards, save guard, privacy mask |
| 21 | Savings Goals & Protected Savings | BH-016, BH-021, BH-029, BH-044 | FIXED_UNIT (BH-016/021) | Pending | Overflow guards, render test un-skip, privacy mask |
| 22 | Bills & Monthly Commitments | BH-014, BH-016, BH-021 | FIXED_UNIT | Pending | Legacy `commitmentId` reconciliation, overflow, privacy mask |
| 23 | Debts | BH-011, BH-021 | FIXED_UNIT | Pending | Settled unarchived debt filtering in Money Health, privacy mask |
| 24 | PayLater & Installments | BH-016, BH-021 | FIXED_UNIT | Pending | Split/installment overflow, privacy mask |
| 25 | Subscriptions | BH-021 | FIXED_UNIT | Pending | Recurring schedule & privacy mask |
| 26 | Automatic Tracking | BH-002, BH-004, BH-005, BH-006 | FIXED_UNIT | Pending | `formatValidated` auto-record gate, debit/prepaid card ledger sync, error feedback, OTP/failed filters |
| 27 | Receipt OCR | BH-008, BH-009, BH-019, BH-034 | Pending | Pending | `ExifInterface`/OOM guards, retry `submissionId` idempotency, camera `rememberSaveable` |
| 28 | Receipt Vault | BH-001, BH-025 | Pending | Pending | Overlay closing on deep link, wipe completeness |
| 29 | Statement Import (CSV / XLSX / PDF) | BH-007, BH-008, BH-009, BH-021 | FIXED_UNIT | Pending | Zip/col caps, newest-first sign inversion, PDF IO dispatcher bug, failure reporting |
| 30 | Financial Health / Quick Answers | BH-011, BH-012, BH-040 | FIXED_UNIT (BH-011/012) | Pending | Money Health balance/debt filter, `healthScore` Int overflow, donut scaling |
| 31 | Financial Assistant & Playbooks | BH-016 | FIXED_UNIT | Pending | Calculation helpers & localization |
| 32 | Forecast | BH-016 | FIXED_UNIT | Pending | Horizon overflow guards & charts |
| 33 | Financial Replay | BH-017 | FIXED_UNIT | Pending | Integer overflow & edge bounds |
| 34 | Net Worth | BH-010, BH-013 | FIXED_UNIT | Pending | Same-day XIRR `-99.99%` collapse & future dividends filter |
| 35 | Investments & Dividends | BH-013, BH-020, BH-021 | FIXED_UNIT | Pending | `pct(bps)` negative formatting, future dividends, privacy mask |
| 36 | Malaysian Finance (EPF / SOCSO / PCB / PTPTN / Zakat / Hibah) | BH-017, BH-021, BH-043 | FIXED_UNIT (BH-017/021) | Pending | PTPTN month-0 ujrah & overflow guards, privacy mask, `ModelText` keys |
| 37 | Financial Calculators (Loans / Compare / Life) | BH-016, BH-018, BH-021 | FIXED_UNIT | Pending | Loan/settlement overflow guards, privacy mask |
| 38 | Business Mode (Overview / Hub) | BH-018, BH-021, BH-037 | FIXED_UNIT (BH-018/021) | Pending | Accounting math, full privacy mask, Verde contrast |
| 39 | Invoices | BH-018, BH-021 | FIXED_UNIT | Pending | Payment recording overflow, privacy mask |
| 40 | Quotations | BH-018, BH-021 | FIXED_UNIT | Pending | `convertQuotation` atomic safety & overflow |
| 41 | Inventory | BH-018, BH-021 | FIXED_UNIT | Pending | Stock/cost math & privacy mask |
| 42 | Shared Finance (Shared Spaces) | BH-001, BH-020, BH-031, BH-034, BH-043 | FIXED_UNIT (BH-001/020) | Pending | Wipe Keystore/files on reset, `BackHandler`, camera saveable, mixed EN/BM |
| 43 | Family Finance | BH-021 | FIXED_UNIT | Pending | Member allocation masking & validation |
| 44 | Money Calendar | BH-025 | Pending | Pending | Deep-link overlay clearing, date grid |
| 45 | Reports & Exports | BH-021 | FIXED_UNIT | Pending | CSV/PDF/share respects privacy mask |
| 46 | Notifications & Reminders | BH-006, BH-025, BH-035 | Pending | Pending | Deep link overlay handling, notification preference state |
| 47 | Settings Hub | BH-023, BH-024, BH-030, BH-043 | Pending | Pending | Recreated NavHost crash, dead callback, mixed EN/BM strings |
| 48 | Dashboard Studio | BH-038, BH-039 | Pending | Pending | Card toggle persistence & theme consistency |
| 49 | Widget Studio | BH-038, BH-039 | Pending | Pending | Theme preview & Switch theming |
| 50 | Backup, Restore & Auto-Backup | BH-001, BH-008, BH-009, BH-033 | FIXED_UNIT (BH-001/008/009) | Pending | Full wipe of Keystore/prefs/WorkManager, bounded read, SHA-256 normalization, dirty edit discard prompt |
| 51 | Connected Devices (Device Sync) | BH-001 | FIXED_UNIT | Pending | Wipe `duit_device_sync`, Keystore key, base/tmp files on factory reset |
| 52 | Help Centre & Feedback | BH-028, BH-044 | Pending | Pending | Reset `SentContent`, `navigationBarsPadding()`, offline unit test verification |
| 53 | About & OTA Updates | BH-024, BH-037 | Pending | Pending | Dead/navigation callbacks, `QA_ONBOARDING_PREVIEW` |
| 54 | Developer Center & Dev Enrollment | BH-031, BH-032 | Pending | Pending | Enrollment `BackHandler` & dead callback, `DeveloperCenterShell` `isMoreHubRoot` & `imePadding()` |
| 55 | Planning & Insights Keep-Alive Hosts | BH-022, BH-038, BH-040 | Pending | Pending | `BackHandler` enabled while off-tab, Pure `isClean` chart leak, Reduce Motion |
| 56 | Global Motion, Theme, Typography & A11y | BH-037..BH-042 | Pending | Pending | Verde Light coral contrast, Rail/Switch theme, `tnum`, `>=48dp` targets, Reduce Motion, font scaling |
| 57 | Global Localization (EN / BM) & Plurals | BH-043 | Pending | Pending | Missing `ModelText` `m_*` keys, hardcoded EN UI strings, pluralization |
| 58 | Beta Compose Render Test Gate | BH-044 | Pending | Pending | Un-skip 3 Beta UI render tests while keeping optional artifact export |

---

## 2. Confirmed Bug Register (`BH-001` .. `BH-044`)

### CP44 — Security, Wipe, Automation, Cards, Importer & Backup

| ID | Severity | Area | Location(s) | Summary | Status |
|---|---|---|---|---|---|
| BH-001 | P0 | Security / Factory Reset Wipe | `DuitApplication.kt`, `BackupRestoreCoordinator.kt`, `SecurityCrypto.kt`, `DeviceSync.kt`, `AutoBackup.kt`, `SpaceStore.kt`, `V12Repositories.kt` | Factory reset & delete-all financial data leave DeviceSync, AutoBackup WorkManager/prefs, SpaceStore files/Keystore aliases, Automation prefs, and `CardArtworkStorage` (in `DuitApplication`) intact | FIXED_UNIT |
| BH-002 | P0 | Automation Auto-Record | `data/repository/V12Repositories.kt` (`AutomationRepository.ingest`) | Unvalidated `formatValidated = false` Beta provider notifications reach score `80` (`>= AUTO_MIN_CONFIDENCE`) and auto-record transactions | FIXED_UNIT |
| BH-003 | P1 | Privacy / Screen Capture | `MainActivity.kt` | `FLAG_SECURE` checks `appLockState.isAppLockEnabled` only, omitting `appLockState.privacySettings.isAnyMaskActive` | FIXED_UNIT |
| BH-004 | P1 | Smart Cards Matching | `domain/cards/CardLedger.kt` (`last4In`) | `last4In` falsely matches RM amounts (`RM 1234.00`) or years (`2026`) instead of requiring card-hint context | FIXED_UNIT |
| BH-005 | P1 | Automation -> Card Sync | `data/repository/V12Repositories.kt`, `feature/hub/V12HubScreens.kt` | `AutomationRepository.accept` skips `CardEntryEntity` for `DEBIT`/`PREPAID` + `card.walletId`, skips merchant learning on `CREDIT`, and UI silently drops errors & blocks credit accept when `wallet == null` | FIXED_UNIT |
| BH-006 | P2 | Notification Security / Failures | `domain/automation/NotificationParser.kt` | `sensitive` misses `msos`, `3ds`, `passcode`, `cvv`, `cvc`, `authorise/authorize`, `approval`, `sahkan`; `failedRx` misses `batal`, `unauthorised/unauthorized`, `expired`, `pending`, `void` | FIXED_UNIT |
| BH-007 | P1 | Statement / XLSX Importer | `domain/importer/XlsxReader.kt`, `feature/hub/V12HubScreens.kt` | Unbounded `zip.readBytes()`, unbounded XLSX column allocation (OOM on extreme refs), inverted Income/Expense signs on newest-first `StatementTextParser` statements, IO-thread Compose state mutation, silent dropped failed expenses | FIXED_UNIT |
| BH-008 | P1 | OCR / PDF Safety | `core/ocr/LocalOcr.kt` | Missing `runCatching` around `ExifInterface`/`PdfRenderer` and missing `>0`/`.coerceAtLeast(1)` bounds on PDF page dimensions | FIXED_UNIT |
| BH-009 | P1 | AutoBackup / Crypto Format | `backup/AutoBackup.kt`, `backup/BackupCryptoEngine.kt` | `AutoBackup.read` calls unbounded `readBytes()`; `BackupCryptoEngine` hashes pre-normalized JSON in `encrypt` vs normalized `JSONObject.toString()` in `decrypt` | FIXED_UNIT |

### CP45 — Financial Math, Overflow Guards, Reconciliation & Privacy Masking

| ID | Severity | Area | Location(s) | Summary | Status |
|---|---|---|---|---|---|
| BH-010 | P1 | Wallets / Home Summary | `domain/calculator/FinanceSummaryCalculator.kt` | Missing `!it.isArchived` filter breaks `total == liquid + protected` and diverges from `NetWorthCalculator` | FIXED_UNIT |
| BH-011 | P1 | Money Health | `feature/hub/V12HubScreens.kt` | Overstates everyday money (ignores `!isArchived`, `WalletType.SAVINGS`, goal allocations) and includes settled unarchived debts | FIXED_UNIT |
| BH-012 | P1 | Financial Intelligence | `domain/intelligence/FinancialIntelligence.kt` (`healthScore`) | `Long` bps cast to `Int` overflows and wraps negative to award full points to extreme debt ratios | FIXED_UNIT |
| BH-013 | P1 | Net Worth / Dividends | `domain/wealth/NetWorth.kt` | Same-day XIRR cashflows collapse bisection to `-9999` bps (`-99.99%`); future dividends (`> todayEpochDay`) leak into `d12` | FIXED_UNIT |
| BH-014 | P1 | Transaction Reconciliation | `data/repository/DuitRepositories.kt` | Transaction delete/edit misses linked `CardEntryEntity`, `CommissionPaymentEntity`/`CommissionRecord`, and legacy `commitmentId` `paidSen` decrement | FIXED_UNIT |
| BH-015 | P1 | Input Overflow Guards | `core/ui/components/PrismaticTextField.kt` | `sanitizeDecimalInput` lacks integer digit cap, enabling huge text -> `Long` overflow | FIXED_UNIT |
| BH-016 | P1 | Core Calculators Overflow | `BudgetCalculator`, `ChallengeCalculator`, `CommissionCalculator`, `CompanyCommissionEngine`, `ObligationCalculator`, `SavingsCalculator`, `LoanAndPlanningCalculators` | Unchecked arithmetic overflows on large principal/term/target inputs (including PTPTN month-0 ujrah calculation) | FIXED_UNIT |
| BH-017 | P1 | Statutory / Replay / Parser | `MalaysiaStatutory`, `ReplayAndSplit`, `MyrFormatter.parsePercentToBps` | Overflow and percent parser edge-case bugs | FIXED_UNIT |
| BH-018 | P1 | Business / Accounting / Calculators | `BusinessRepository` (`recordPayment`, `convertQuotation`), `BusinessAccounting`, `LifeCalculators.settleUp`, `BusinessHubTool` | Arithmetic overflow, missing validation/atomic state guards on quotation conversion and invoice payments | FIXED_UNIT |
| BH-019 | P1 | Receipt & SmartCards Recording | `SmartCardsTool`, `ReceiptScanTool` | `SmartCardsTool` refund/cashback lacks `submissionId` idempotency & uses wrong category kind; `ReceiptScanTool` retry misses `submissionId` idempotency; `SpaceStore` vs `SpaceModel` mismatch | FIXED_UNIT |
| BH-020 | P1 | Percent Formatting | `FinancialHubScreen.kt` (`pct(bps)`) | Negative basis points format awkwardly (`-1.-50%` or `0.-50%`) | FIXED_UNIT |
| BH-021 | P1 | Privacy Masking Gaps | `BusinessHubTool`, `SharedFinanceTool`, `TransactionEditorSheet`, `BudgetSheets`, `ObligationSheets`, `SavingsActionSheet`, `Commission*`, `MoreHubTools`, `V12HubScreens`, `FinancialHubScreen.rm()`, `MalaysiaHubTools` | Monetary amounts bypass `LocalPrivacySettings` / masking when privacy mode or hide-balances is active | FIXED_UNIT |

### CP46 — Navigation, Keep-Alive Lifecycle, Onboarding & Forms

| ID | Severity | Area | Location(s) | Summary | Status |
|---|---|---|---|---|---|
| BH-022 | P1 | Keep-Alive `BackHandler` | `DuitNavHost.kt`, `PlanningScreen.kt`, `InsightsScreen.kt`, `SettingsHubScreen.kt` | Off-tab keep-alive destinations kept `BackHandler` enabled after first visit (`LocalIsTabActive` gates them now) | FIXED_UNIT |
| BH-023 | P1 | Recreated Settings Nav | `DuitNavHost.kt` | Queues `pendingPostSettingsRoute` until `NavHost` re-composes instead of calling `navigateToRoute` while uncomposed | FIXED_UNIT |
| BH-024 | P2 | Dead Callbacks | `WalletsAndCardsScreen.kt`, `SettingsHubScreen.kt`, `DevEnrollmentScreen.kt` | Wired `onExitPreview`, `viewModel::clearFeedback`, and `onDismissError = viewModel::clearBanners` | FIXED_UNIT |
| BH-025 | P1 | Deep Links & Overlays | `DuitNavHost.kt` | Resets `showCalendar` / `showReceiptVault` alongside other overlays on deep link | FIXED_UNIT |
| BH-026 | P1 | Onboarding PIN Ordering | `OnboardingGate.kt`, `OnboardingGateTest.kt` | Resumes interrupted onboarding when `completedFlag == false && financialRecordCount == 0` even after Stage 4 PIN setup | FIXED_UNIT |
| BH-027 | P1 | Onboarding Goals & Skip Race | `DuitNavHost.kt`, `FirstTimeSetupScreen.kt` | Saved `onboardingGoals`/`qaGoals` via `listSaver`; shared `setupSaving` guard across Complete/Skip/Back | FIXED_UNIT |
| BH-028 | P2 | Help & Onboarding Polish | `HelpFeedbackScreen.kt`, `FirstTimeSetupScreen.kt`, `CandyDialog.kt`, `OnboardingScreen.kt`, `DuitNavHost.kt` | Added `FeedbackModel.reset()` + `navigationBarsPadding()`; `CandyDialog` respects `dismissible` on Back; `settingsHubDirectReturn` for Home Backup CTA; `FirstTimeSetupScreen` error above CTA + `minHeight` pills | FIXED_UNIT |
| BH-029 | P1 | Form Double-Tap & State Key | `BankCardCarousel.kt`, `AddWalletSheet.kt`, `EditWalletSheet.kt`, `HomeViewModel.kt`, `SmartCardsTool.kt` | Keyed `CardForm` on `editing`/`existing?.id`; added `isSaving`/`isRecording` guards + pre-validation & orphan wallet rollback | FIXED_UNIT |
| BH-030 | P2 | Sample Card & Wallets | `WalletsAndCardsScreen.kt` | Suppresses real Room card/entry data when `uiState.isSamplePreview` is active and wires `onExitPreview` | FIXED_UNIT |
| BH-031 | P2 | Missing BackHandlers | `SharedFinanceTool.kt`, `DevEnrollmentScreen.kt` | Added `BackHandler` inside `SharedFinanceTool` open space/mode and `DevEnrollmentScreen` | FIXED_UNIT |
| BH-032 | P2 | Developer Center Shell | `DeveloperCenterShell.kt`, `DevEnrollmentScreen.kt` | Fixed `isMoreHubRoot` reset using `lastObservedSection` and added `imePadding()` / IME bottom-bar hiding | FIXED_UNIT |
| BH-033 | P2 | AutoBackup Dirty Edits | `AutoBackup.kt`, `AutoBackupTool.kt` | Added `AutoBackup.updateSchedule` + inline `"Save schedule"` CTA when schedule values differ while enabled | FIXED_UNIT |
| BH-034 | P2 | Camera Path Persistence | `ReceiptScanTool.kt`, `SharedFinanceTool.kt` | Stored camera/source paths via `rememberSaveable` across activity recreation | FIXED_UNIT |
| BH-035 | P2 | Permissions Refresh | `AppPermissionsScreen.kt` | Added `resumeRefreshTick` driven by `ObservePermissionRefreshOnResume` to re-read notification listener access | FIXED_UNIT |

### CP47 — Visual Contrast, Theme Integrity, Motion, Accessibility & Localization

| ID | Severity | Area | Location(s) | Summary | Status |
|---|---|---|---|---|---|
| BH-037 | P2 | Verde Light Contrast | `HomeScreen.kt`, `ActivityScreen.kt`, `V12HubScreens.kt`, `MyTaxPocketUi.kt`, `ReceiptVaultUi.kt` | Replaced illegible `colors.coral` lime text/icon sites on light Verde surfaces with `primaryAction` / `error` / matte ink pill pairs | FIXED_UNIT |
| BH-038 | P2 | Theme / Pure Surface Leaks | `InsightsChartsAndSections.kt`, `PrismaticFloatingNav.kt`, `OnboardingPermissionsPage.kt`, `FirstTimeSetupScreen.kt`, `WidgetStudioScreen.kt`, `PremiumBankCardFace.kt` | Changed `isMatte` to `isClean` on trend bars; wired `LocalMatteTokens` in NavigationRail & `PremiumBankCardFace`; applied `candySwitchColors()` to all 3 remaining unthemed Switches | FIXED_UNIT |
| BH-039 | P2 | Motion & Entrance Keys | `DuitMotion.kt`, `DuitPressIndication.kt`, `Theme.kt`, `PrismaticFloatingNav.kt`, `BudgetSectionCards.kt`, `InsightsChartsAndSections.kt`, `InsightsScreen.kt` | Preserved caller `modifier` & keys in `DuitStaggeredEntrance`; propagated `reducedMotion` across `DuitPressIndication`, FAB/rail/tab/tile, budget pills, and `AnimatedVisibility` | FIXED_UNIT |
| BH-040 | P2 | Typography Scaling (`font_scale`) | `InsightsChartsAndSections.kt`, `Type.kt`, `VerdeTheme.kt` | Donut summary reflows below ring at `fontScale >= 1.35f`; added `"tnum"` to `supportingInfo` and `bodyMedium` | FIXED_UNIT |
| BH-041 | P2 | Accessibility Touch Targets | `SmartCardsTool.kt`, `BankCardCarousel.kt`, `CardAppearanceEditorSheet.kt` | Wrapped card color swatches in `48.dp` minimum touch targets | FIXED_UNIT |
| BH-042 | P2 | Dynamic BM Settings Strings | `SettingsHubScreen.kt`, `strings.xml`, `values-ms/strings.xml` | Replaced dynamic English-only preference/security/backup summaries with localized EN/BM string resources | FIXED_UNIT |
| BH-043 | P2 | Localization & Plurals | `strings.xml`, `values-ms/strings.xml`, `MoreHubTools.kt`, `BusinessHubTool.kt`, `FinancialHubScreen.kt`, `DailySalesSheet.kt`, `SettingsHubScreen.kt`, `ModelTextTest.kt` | Added 72 missing `m_*` enum translations & 23 localized/plural keys; localized `LifeTab`, `BizTab`, Replay comparisons, and singular/plural counts | FIXED_UNIT |

### CP48 — Skipped Beta Render Tests & Live Verification

| ID | Severity | Area | Location(s) | Summary | Status |
|---|---|---|---|---|---|
| BH-044 | P1 | Test Coverage / Skipped Suites | `SavingsGoalFormRenderTest.kt`, `CandySwitchRenderTest.kt`, `CandyButtonRenderTest.kt`, `LiveFeedbackSmokeTest.kt` | 3 Beta Compose render tests skipped without `DUIT_RENDER=1` env var; review `LiveFeedbackSmokeTest` offline test coverage | OPEN |
