# duit. v12.0.0 — Complete Experience Audit & Usability Consolidation

Baseline checkpoint: **CP22** (`2181882` on `feat/v12-dev`). Schema frozen at **v20**.

---

## 1. Competitor Usability Benchmarks (Adapted Principles, Zero Copied Assets)

### Belanje. (Malaysian Personal + SME Finance Reference)
- **Card-first modular Overview**: Surfaces key balances, accounts, upcoming bills, and category budgets cleanly without forcing dense tables on the initial fold.
- **Explicit Personal / Business Space separation**: Keeps business accounting workflows cleanly isolated from everyday personal cash flow.
- **Malaysian everyday specificity**: Native focus on DuitNow/local e-wallets (TNG, GrabPay, Boost, ShopeePay, Setel), MY bank accounts, statutory taxes/LHDN reliefs, Zakat, and EN/BM natural terminology.
- **Account-aware budgeting & goal links**: Connects budgets, savings vaults/goals, and bills to real accounts rather than disconnected forms.

### bajet.lah (Low-Friction Daily Tracker Reference)
- **"Anti-leceh" rapid transaction entry**: Keeps everyday logging fast with minimal taps, smart defaults, and optional details tucked away until needed.
- **Safe "left-to-spend" clarity**: Computes real disposable money after commitments/protected funds cleanly at a glance.
- **Local-first auto-tracking with explicit review**: Notification parsing and receipt/statement extraction stay local on-device without asking for bank passwords, surfacing ambiguous detections cleanly for review rather than auto-mutating balances silently.
- **Fast, friendly, skippable onboarding**: Gets new users to their working ledger rapidly without heavy upfront questionnaires.

---

## 2. Full Application Audit Inventory

### Primary Navigation & Core Destinations (`DuitNavHost` / `feature/*`)
| Destination / Feature | Package / File | Pre-Overhaul Issues Identified | Overhaul Action |
|---|---|---|---|
| Bottom Navigation Bar | `PrismaticFloatingNav.kt`, `DuitNavHost.kt` | Tabs were `Home / Activity / Planning / Insights`; `Wallets & Cards` had no dedicated primary tab (buried behind "View all" or Settings → Money Tools → Wallets & Cards). | Preserve 4-tab pill + trailing Quick Action `+` (never centered). Promote **Home / Wallets / Activity / Explore**. Keep `PLANNING` & `INSIGHTS` reachable from Explore, Dashboard cards, widgets, and deep links with clean back stacks. |
| Splash & First-Time Setup | `CandySplash.kt`, `OnboardingScreen.kt`, `FirstTimeSetupScreen.kt` | Static placeholder wording (`MotionPreferences` hardcoded in `MainActivity.kt`); onboarding had theme selection & module toggles but no optional card step or motion responsiveness check. | Preserve zero-delay startup (`CandySplash` overlay without blocking app launch), add optional starter bank card option and skippable step clarity; preserve existing user bypass (`hasCompletedOnboarding`). |
| Home Dashboard | `HomeScreen.kt`, `HomeViewModel.kt`, `HomeFinancialOverviewCard.kt` | Missing prominent Bank Cards swipeable carousel; had scattered legacy sections (`QUICK_ACTIONS`, generic `FINANCIAL_OVERVIEW`), no focused Budget Progress or conditional Auto-Tracking Review card. | Clean 8-tier default hierarchy (Balance + Safe to Spend → My Bank Cards carousel → Income & Expenses → conditional Auto Tracking Review → Budget Progress → Upcoming Commitments → Recent Activity) with Dashboard Studio control and Calendar + Settings header only. |
| Wallets & Cards | `HomeScreen` sub-views, `WalletDetailSheet.kt`, `SmartCardsTool.kt` | Disconnected! Bank/credit cards lived inside Hub → `SmartCardsTool.kt` while Cash/Bank/E-Wallets lived on Home sub-sheets. | Unified into primary Tab 2 **`WalletsAndCardsScreen.kt`**: prominent swipeable `BankCardCarousel`, Card Detail expansion, grouped Wallets & Accounts (no double-counting), and credit liabilities clarity. |
| Quick Action & Transaction Editor | `TransactionEditorSheet.kt`, `CategoryManagementSheet.kt` | Relied on slow soft-keyboard IME flow for amounts, showed date/time/title/note at the same visual weight, no direct Smart Card picker in the sheet. | Redesigned for `<10s` entry: in-sheet spring keypad, smart defaults, horizontal category + wallet/card pills, collapsible **More details** accordion (`DuitMotion.expandSpring()`), duplicate-safe `submissionId`. |
| Activity Ledger | `ActivityScreen.kt` | Basic list without unified filter chips for wallet/card/type or pending auto-tracking review shortcut. | Added spring filter chips (Type, Wallet/Card), responsive search, and conditional pending Auto Tracking review pill. |
| Explore (Financial Hub) | `FinancialHubScreen.kt`, 10 `feature/hub/*.kt` files | Buried under Settings → Money Tools; mixed 28 tools under fragmented groups (`Manage`, `Reports`, `Debt`, `Calculators`, `Planning`); no Favorites pinning or Space switcher. | Promoted to Tab 4 **Explore**, reorganized into 6 intuitive groups (**Money Management**, **Smart Tools**, **Money Insights**, **Wealth**, **Malaysian Finance**, **Life & Business**), added global EN/BM search, **Favorites** row, and **Financial Space** switcher (`Personal` / `Business` / `Shared`). |
| Planning, Insights, Tax, Calendar, Receipts | `feature/planning/*`, `insights/*`, `tax/*`, `calendar/*`, `receipts/*` | Reached primarily from bottom nav or scattered shortcuts; inconsistent entrance/press motion across cards. | Unified under Explore (**Money Management**, **Money Insights**, **Malaysian Finance**, **Smart Tools**) while keeping widget/notification deep links 100% functional; harmonized card/press motion & typography. |
| Settings Hub | `SettingsHubScreen.kt`, `SettingsBackupAndDataScreens.kt`, `AppPermissionsScreen.kt` | Overloaded with a `Money tools` group (`Financial Hub`, `Wallets & Cards`, `Financial Spaces`, `Smart Automation`, `Intelligence`); `MOTION_HAPTICS` had dead alias; Motion Intensity selector was hidden in `MainActivity.kt`! | Removed `Money tools` bloat from Settings (links consolidated into Explore/Tab 2). Organized into 9 clean groups: **Appearance** (incl. Motion Intensity: Minimal/Balanced/Expressive/Maximum + Reduce Motion + Dashboard Studio + Widget Studio), **Preferences**, **Automatic Tracking**, **Notifications**, **Privacy & Security**, **Data & Backup**, **Connected Devices**, **Help & Support**, **About duit.** |
| Reusable Core UI & Motion System | `core/ui/components/*`, `core/ui/theme/*` | `MainActivity.kt` hardcoded `BALANCED` ignoring stored `AnimationIntensity` & `reduceMotion`; `VisualTheme.MONO` aliased `ThemeMotion.Verde`; `DuitPressIndication` used linear `tween` instead of springs; no centralized staggered/sheet/card spring engine. | Created `core/ui/motion/DuitMotion.kt` with per-theme physics across all 4 themes (`CANDY_BUBBLE`, `LIQUID_GLASS`, `VERDE`, `MONO`), fixed `MainActivity` preference wiring, added `ThemeMotion.Mono`, upgraded `DuitPressIndication` to spring interpolation and `SpatialAnimatedCounterText` with privacy-safe transitions. |
| Developer Center 4.0 | `app/src/personal/java/com/diniy/duit/devcenter/ui/*` | Owner-only UI in `personal/` source set; needs motion/visual parity with zero disruption to PoP/Worker security or D1 backend. | Audited & preserved all Dev Center 4.0 capabilities (PoP, Inbox, Community, Performance, Security Center, Notifications); harmonized shared card/button press motion & EN/BM parity; zero ClaudeWaves GPL-3.0 code copied. |

---

## 3. Consolidation & Removal Log

- **Consolidated `Settings → Money tools` into Explore (Tab 4) & Wallets (Tab 2)**: Removed 5 duplicate financial-feature rows (`Financial Hub`, `Wallets & Cards`, `Financial Spaces`, `Smart Automation`, `Intelligence`) from the top of `SettingsHubOverviewScreen` so Settings contains application settings cleanly. Legacy `SettingsHubRoute` enum values remain supported internally so Help Centre links never break.
- **Unified `Wallets & Cards` (Tab 2)**: Promoted wallets & Smart Cards into one cohesive primary screen instead of splitting wallets across Home sub-sheets and cards inside Hub → `SmartCardsTool`. `SmartCardsTool` remains accessible as a contextual detail tool in Explore.
- **Reorganized `HubTool` from 9 fragmented groups into 6 clean Explore groups**: Merged `Manage`, `Reports`, `Debt`, `Planning`, `Calculators`, `Intelligence`, `Wealth`, `Automation`, `Malaysian Finance`, `Life & Family`, `Business` cleanly into **Money Management**, **Smart Tools**, **Money Insights**, **Wealth**, **Malaysian Finance**, and **Life & Business** (preserving all 28+ working tools with zero feature loss).
- **Decluttered `TransactionEditorSheet` form density**: Moved secondary fields (`Title`, `Note`, `Date/Time`, `Salary cycle reset`) inside an expandable **More details** accordion instead of permanently stretching the sheet; added fast tactile keypad and smart wallet/card chips upfront.
- **Wired `Motion & Haptics` into `AppearanceSettingsScreen`**: Exposed `Motion Intensity` (**Minimal**, **Balanced**, **Expressive**, **Maximum**) and **Reduce Motion** directly inside Appearance where users expect visual/motion preferences, fixing the previous stub where `MainActivity.kt` ignored stored motion preferences.
