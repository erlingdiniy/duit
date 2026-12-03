# duit. companions

Read-only companions that open an **encrypted duit. backup** (`.duitbackup`) on a computer. They use the
phone's own format (PBKDF2-HMAC-SHA256 150k → AES-256-GCM with header AAD, plus the inner SHA-256 check),
so no server, account or hosting is needed (RM0).

| Companion | How to open | What it does | Sync |
|---|---|---|---|
| Web | Open `web/index.html` from disk in Chrome, Edge, Firefox or Safari (any static host also works) | Overview, transactions (search/filter), wallets, monthly reports and category split | None. Import a fresh backup to update |
| Desktop (Windows/macOS) | `desktop/Open duit companion (Windows).cmd` or `(macOS).command` | Same page in its own app window (Edge/Chrome `--app`), separate browser profile | None |

Privacy: the page's CSP has `connect-src 'none'`, so it cannot send anything anywhere; data lives only in
memory until **Close backup** or the window closes. Text from the backup is only inserted with `textContent`.

Not supported (on purpose, no fake sync): editing, live sync with the phone, Google Drive. A native
installer (MSI/DMG) is not built: it would need code signing to avoid OS warnings, which costs money.

## Tests
```powershell
node --test companions/web/core.test.cjs
```
`fixtures/synthetic-sample.duitbackup` (password `sample-pass`, made-up data) is written by the app's
`CompanionFixtureTest` with the real `BackupCryptoEngine` (`DUIT_WRITE_FIXTURE=1`).

## Wear OS (`:wear` module, `shared-wear/` protocol)
- Watch shows Safe to Spend hidden as `RM •••` until tapped; when the phone masks widget amounts (Privacy Mode,
  Hide Balances, Always-Mask, or App Lock) the phone sends no amounts at all.
- The phone publishes the summary only when widgets refresh (no extra alarms); the watch reads it only while open.
- Quick expense (+RM1/+RM5/+RM10 steps) goes to the phone's **Automation Inbox** for review, never straight into the
  ledger. Random 128-bit ids make replays harmless (unique fingerprint); amount limited to RM100,000.
- Pairing and transport are the Wear OS Data Layer (paired devices only, same app id and signing key).
- Built ids: `debug` = `com.diniy.duit`, `benchmark` = `com.diniy.duit.bench` (debug key). No watch build exists for
  production `com.diniy.duit.beta`: it would need the production signing key.
- Verified: protocol and phone receiver unit tests (inbox insert, replay, bad input), `:wear:assembleBenchmark`.
- **Not verified on devices:** no Wear OS emulator image is installed, and pairing an emulator watch needs the
  Wear OS app with a Google sign-in on the phone.
