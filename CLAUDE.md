# duit. — Claude Code Instructions

New PC? Start with [`START-HERE.md`](START-HERE.md). See [`AGENTS.md`](AGENTS.md) for the authoritative project architecture, Unified Edition layout, Verde./Pure/Candy themes, project skills, ADB safety rules, build/signing scripts, and the current (`v11.1.1`) checkpoint.

## Communication & Style
- Communicate with the user in casual **Bahasa Melayu**.
- Keep source code, commits, tests, and application UI strings in **English**.
- Explain technical decisions briefly; keep responses concise.

## Non-Negotiable Rules
1. Money is `Long` sen (`amountSen`, `balanceSen`) — never `Float`/`Double`.
2. Any Room DB schema change requires version bump, `Migration`, and exported schema under `app/schemas/`.
3. Manual DI in `DuitContainer` only (no Hilt/Koin).
4. Load `.claude/skills/duit-design-system/SKILL.md` before UI edits and `.claude/skills/android-device-qa/SKILL.md` before any ADB action.
5. Never run untargeted `gradlew install*` or `connected*AndroidTest` while a physical device is connected; always pass `adb -s <serial>`. Never delete user data or uninstall production `com.diniy.duit.beta`.
6. Never commit keystores (`.p12`), `.duitvault`, `google-services.json`, `local.properties`, or tokens. Never regenerate production keys or introduce paid infrastructure (`RM0` constraint).
7. Report after each task: changes made, files modified, exact tests/commands run, and remaining issues/limitations.
