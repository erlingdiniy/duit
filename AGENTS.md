# duit. — Agent & Cross-PC Engineering Guide

Applies to **Claude Code**, **Google Antigravity**, and any contributor on `erlingdiniy/duit`. Read this before touching code, signing keys, devices, or release workflows.

## 1. Current State & Checkpoint
- **Active Release**: **`v11.1.1 — The Refinement Update`** (`versionCode = 11001001`, `versionName = 11.1.1`, published 2026-11-30 on `erlingdiniy/duit-beta`, source tag `v11.1.1` / commit `b4b9706` on `main`). APK SHA-256 `c1f82a53505597dc8184880238b387d395b05015d40135eb7ce247eaa9f5d818`. Previous: v11.1.0 (`11001000`). New PC? Read `START-HERE.md`.
- **Edition Architecture**: **Unified Public Edition** (`v11.0.0+`). One public APK (`com.diniy.duit.beta`, signed with `CN=duit. Beta` cert SHA-256 `e26f499ec2524650f5fbb7cf139e62f3de7dd001ad1afbbe1718034a2b785d14`). Never recreate a separate Private Developer APK.
- **Hidden Owner Mode**: Lives in `app/src/personal/java/com/diniy/duit/devcenter/`, protected by Android Keystore ECDSA PoP enrollment, PIN/biometric gate, server-side Worker authorization, and `FLAG_SECURE` (`WindowManager.LayoutParams.FLAG_SECURE` on sensitive screens). Never weaken or expose in public release notes.
- **UI/UX Checkpoint**:
  - Three themes: `CandyBubble` (`CANDY_BUBBLE`), `Pure Liquid Glass` (`LIQUID_GLASS`), and **`Verde.`** (`VERDE`, added in v11.1.0).
  - **v11.1.1 (published)**: `versionCode = 11001001`. All themes use the original `PrismaticFloatingBottomBar` (4 labelled tabs plus a separate Quick Action button on the right; no centre +). App-wide `DuitPressIndication` (shape-safe scale/dim press feedback plus a focus ring) replaces Material's rectangular `clickable` ripple via `LocalIndication` in `DuitTheme`. Verde has its own matte material: `LiquidGlassPanelBox` is flattened for VERDE (no sheen, rim, bloom or shadow), editorial type scale in `VerdeSpatialTypography`, and bento tiles on Home. Handoff: `docs/v11.1.1-RC-HANDOFF.md`.
  - Widget Studio screen exists (`WidgetStudioScreen.kt`); `WIDGET_STUDIO_ENTRY_ENABLED = false` on v11.1.1 `main`, enabled (`true`) on `feat/v12-dev`. Existing launcher widgets keep following app theme/mode.
- **v12.0.0 in development** (branch `feat/v12-dev`, not published): **CP42 Effortless Finance Experience** finished on `feat/v12-dev` (unpublished, unmerged, production `com.diniy.duit.beta` untouched; builds on CP30–CP41); audit log in `docs/v12/OVERHAUL_AUDIT.md`, Belanje./bajet.lah parity matrix, verified tests, and staged QA APK (`duit-12.0.0-qa-bench.apk`, SHA-256 `bb0b770f...271d2`) in `docs/v12/FEATURE_MATRIX.md`. DB schema **v21** (`MIGRATION_20_21` adding `cards.appearanceJson`, exported `21.json`, backup schema 21, `companions/web/duit-core.js` `MAX_SCHEMA = 21`). Primary IA uses **Home | Wallets | Activity | Explore** + preserved trailing Quick Action `+` (never centered, including Scan Receipt), unified `PremiumBankCardFace` + `BankCardCarousel` (peek + draw-phase parallax, EXIF-stripped local `CardArtworkStorage`, pinch/pan crop editor `CardAppearanceEditorSheet`), single-screen `<10s` keypad `TransactionEditorSheet`, grouped `WalletsAndCardsScreen` (with `WalletType`/`CardKind` hints + inline bank-account creation), `BudgetEditorSheet` with exact `Long` sen **50/30/20 Starter Guide**, 4-step plain-language `automationTool()` with inline `"Add a transaction rule"`, **4 primary Explore groups** (`Manage`, `Understand`, `Automate`, `More Tools` w/ 3 sub-groups) + bilingual EN/BM `ExploreSearchIndex` (`Personal`/`Business`/`Shared` spaces + `Payments to Review` shortcut), `FeatureFirstTimeGuideCard` across core modules, `Quick Money Answers` (`Insights`) & 30-day Q&A (`Money Health`), 12-topic `FeatureGuide` & `HelpCentre`, 7-group `SettingsHubScreen` (`Motion Intensity` + `Reduce Motion` + `QA_ONBOARDING_PREVIEW` in About), Home `GettingStartedCard`, and 6-stage onboarding (`Welcome` w/ `EN/BM` quick toggle & `.duitbackup` restore -> `8-Category Intro` -> `Personalized Goals` -> `Guided Permissions` -> `Wallet Setup` -> `You're ready`). Active themes (`VisualTheme.activeEntries`): **3** (`Candy Bubble 2.0`, `Pure Liquid Glass`, `Verde.`); `Mono.` (`MONO`) was deprecated/archived in CP31 and existing values auto-migrate via `LAST_VALID_VISUAL_THEME` (preserve `VisualTheme.isMatte` and `LocalMatteTokens` for compatibility). Unified `DuitTypography == DuitPublicTypography` + `Plus Jakarta Sans` `"tnum"` restored across the app and Dev Center. Hub tools: `feature/hub/`; engines: `domain/hub`, `domain/wealth`, `domain/automation`, `domain/intelligence`, `domain/importer`. Dev Center 4.0 backend lives on `duit-developer-console` branch `feat/dev-center-4` (`b0a350a`, awaiting owner deployment approval). QA builds use the `benchmark` type (`com.diniy.duit.bench`), never the production package. Robolectric unit tests default to `application=android.app.Application` (`app/src/test/resources/robolectric.properties`; `MainActivity` test uses `TestDuitApplication`), eliminating beta Crashlytics/IO executor crashes; on 8 GB Windows hosts, close emulators and lingering `java` processes and pass `"-Dorg.gradle.jvmargs=-Xmx1280m -Dfile.encoding=UTF-8"` for unit tests (`-Xmx1536m` for Kotlin compilation, `-Xmx2048m` for `assembleBeta` R8).
- **Known issues**: the in-app release-notes parser also lists bullets from a `## Before You Install` section in What's New (cap 5); keep install tips short or skip that section in future release bodies until `releaseHighlights` skips it.
- **Roadmap**: The v12 Effortless Finance Experience (`CP37–CP42`) builds on the CP36 baseline (`426/426` Debug across 91 suites, `452/456` Beta w/ 4 `@Ignore` skipped across 99 suites, `3/3` `companions/web/core.test.cjs`, `:app:assembleDebug` / `:app:assembleBenchmark` / `:app:assembleBeta` / `:app:verifyBetaReleaseIsolation` PASS, `EN=2,621 / MS=2,620` strings parity, synthetic Journey A–H walkthroughs + visual QA fixes verified on `emulator-5554` API 35, staged QA APK `bb0b770f...271d2`; CP36 Xiaomi 120 Hz 3-theme Light/Dark `0.00%–0.37%` modern `FrameTimeline` jank measured separately — wireless Xiaomi ADB disconnected before CP42 post-fix smoke check). Remaining items require human testing or external hardware/accounts/owner authorization: independent first-time human usability testing, CP42 post-fix Xiaomi 120 Hz smoke pass on reconnection, live Reduce Motion/Subtle device toggle pass, physical TalkBack swipe pass, live Google Drive sync/Shared Finance folder & camera QR scan, physical Wear OS pairing, real bank notification/PDF samples, real thermal-receipt OCR, LHDN e-PCB cross-check, and owner-approved Dev Center 4.0 backend deployment (`0002_dev_center_4.sql` + `wrangler deploy`).

## 2. Hard Architecture Rules
- **Money math**: Store and compute money strictly as `Long` *sen* (`amountSen`, `balanceSen`). Never use `Float`/`Double` for balances or calculations.
- **Room database**: Any schema change requires incrementing DB version, writing an explicit `Migration`, exporting schema JSON into `app/schemas/`, and adding an automated migration test. Zero DB schema changes in `v11.1.0`.
- **Manual DI**: All dependencies are wired manually in `DuitContainer` (`app/src/main/java/com/diniy/duit/di/`). Do not introduce Hilt or Koin.
- **Source sets & builds** (`app/build.gradle.kts`):
  - `app/src/main/`: all core local-first finance UI, Room, DataStore, widgets, backup (`.duitbackup` AES-256-GCM).
  - `app/src/beta/`: public updater (`BetaUpdateModel`, `ReleaseNotes`, `EditionUpdatePrompt`) and optional Firebase SDK (`app/src/beta/google-services.json` is applied automatically only if present).
  - `app/src/personal/`: Developer Center 3.0 UI (`Overview`, `Analytics`, `Inbox`, `Notify`, `More` hub) & hardware-backed auth.
- **Privacy & Manifest**: `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`, Firebase Analytics/Crashlytics/ADID default disabled until explicit opt-in consent, zero tracking in personal offline builds. Verified automatically by `:app:verifyBetaReleaseIsolation`.

## 3. Approved Themes & Verde. Design Spec
Locked visual tokens (`core/ui/theme/VerdeTheme.kt`, `SpatialDesignTokens.kt`, `.claude/skills/duit-design-system/SKILL.md`):
- **Verde. Light**: background `#EBEEDD`, card `#F7F8F0`, subtle `#E3E8D2`, primary text `#1B2414`, secondary `#5E6A4C`, accent `#CCFF00` (fill only, never text on light surfaces; paired with ink `#1B2414`), income `#3D6B0F`, expense `#B4472C`.
- **Verde. Dark**: background `#151A0F`, card `#30392A`, subtle `#252C1F`, primary text `#F8F9F5`, secondary `#B5BDA9`, accent `#CCFF00`, income `#CCFF00`, expense `#FF9B85`.
- **Typography**: `Plus Jakarta Sans` variable font (`res/font/plus_jakarta_sans.ttf`, OFL 1.1) for `VERDE`; unified `Fredoka`/`Nunito` (`DuitTypography == DuitPublicTypography` on `feat/v12-dev`) for `CANDY_BUBBLE` / `LIQUID_GLASS`. All monetary values use `fontFeatureSettings = "tnum"`.
- **Layout rules**:
  - `VisualTheme.isClean` (`LIQUID_GLASS` or `VERDE`) removes Candy sticker borders/bubbles; optical blur/refraction stays `LIQUID_GLASS`-only (`VERDE` forces subtle glass locally).
  - Verde Home header contains **only** Calendar and Settings icons; Hide Amount toggle lives inside `VerdeBalanceHeroCard`; Notification Centre opens from Settings; Quick Action uses `VerdeQuickActionSheet`; floating bottom pill nav uses 4 labelled tabs + trailing lime `+` button on the right (never centered).
- Preserve all three active themes (`Candy Bubble 2.0`, `Pure`, `Verde.`; `Mono.` archived in v12 CP31) in Light, Dark, and Follow System when modifying shared UI.

## 4. Project Skills & Android Device Safety (Mandatory)
- **Design system skill**: `.claude/skills/duit-design-system/SKILL.md` (mirrored at `.agents/skills/duit-design-system/SKILL.md`).
- **Device QA skill**: `.claude/skills/android-device-qa/SKILL.md` (mirrored at `.agents/skills/android-device-qa/SKILL.md`).
- **Strict ADB rules**:
  - Run `adb devices -l` before any device action.
  - **NEVER** run `gradlew installDebug`, `gradlew installBeta`, or `connected*AndroidTest` while a physical phone is connected (Gradle installs to all attached devices).
  - Always pin explicit serials (`adb -s <serial>` or `$env:ANDROID_SERIAL`).
  - Use isolated emulators (`adb -s emulator-5554`) for tests and screenshots.
  - Never uninstall or clear data on the owner's physical phone (`com.diniy.duit.beta`), and always install signed upgrades in-place (`install -r`) only after an encrypted backup and owner approval.

## 5. Portable Toolchain, Signing & Release Workflow
See `docs/CROSS_PC_SETUP.md` for full setup & recovery instructions. Key scripts (relative to repo root):
- `scripts/setup-dev-env.ps1`: detects/configures Git, JDK 17+, Android SDK (API 35, `adb`, `build-tools`), generates/repairs `local.properties`, checks dependencies.
- `scripts/verify-dev-env.ps1`: checks toolchain prerequisites (`-RunBuildCheck` runs unit tests + build).
- `scripts/connect-wireless-adb.ps1`: discovers ADB, pairs/connects Wireless Debugging, enforces explicit `-Serial` for read-only app checks.
- `scripts/sign-apk.ps1`: interactive-only production signing (`duit-beta.p12`, alias `duit-beta`, verifies `e26f49...5d14` cert). Never store passwords or regenerate the production keystore.
- `scripts/export-signing-recovery.ps1` / `scripts/restore-signing-recovery.ps1`: AES-256 + HMAC-SHA256 `.duitvault` backup/restore for `duit-beta.p12` + optional `app/src/beta/google-services.json`.

Standard Gradle verification:
```powershell
.\gradlew.bat :app:testDebugUnitTest :app:testBetaUnitTest :app:assembleDebug :app:assembleBeta :app:verifyBetaReleaseIsolation --no-daemon --max-workers=1
```

## 6. Infrastructure & Security Invariants (RM0 / Zero-Cost)
- **Repos**: Public source `erlingdiniy/duit` (`main`), public APK/OTA releases + `release-notifications.yml` on `erlingdiniy/duit-beta` (keyless GCP WIF via `ENABLE_LIVE_FCM_DISPATCH`), private Mission Control Worker + D1 (`duit-mission-control.erlingdiniy.workers.dev`) in `erlingdiniy/duit-developer-console`.
- **Secrets**: Never commit `.p12`, `.jks`, `.duitvault`, `google-services.json`, `local.properties`, GitHub PATs, OAuth tokens, or private backups to Git.
- **Release notes**: GitHub release body drives `BetaUpdateModel` dialogs (`ReleaseNotes.kt`): lead-in sentence (`releaseHeadline`) + max 5 concise bullets under `## What's New` / `## Improvements` + `## Verification` SHA-256 block. Never leak Owner Mode/internal infrastructure in public notes.
