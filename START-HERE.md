# START HERE: continue duit. on any Windows PC

Current release: **v11.1.1 "The Refinement Update"** (versionCode `11001001`), published on
[erlingdiniy/duit-beta](https://github.com/erlingdiniy/duit-beta/releases/tag/v11.1.1). Source: `main` on `erlingdiniy/duit`, tag `v11.1.1`.

## 1. One-time setup on a new PC (PowerShell)
```powershell
winget install --id Git.Git -e; winget install --id GitHub.cli -e        # skip what is already installed
gh auth login                                                            # GitHub account erlingdiniy
git clone https://github.com/erlingdiniy/duit.git
cd duit
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\setup-dev.ps1 -PersistEnv -VerifyBuild
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\verify-environment.ps1
```
`setup-dev.ps1` finds JDK 17 and the Android SDK wherever they are installed (any username or drive) and writes `local.properties`. It does not need admin. Install Android Studio first if no SDK exists (`platforms;android-35`, `platform-tools`, `build-tools`).

## 2. Open the project with an AI agent
- **Claude Code**: open the `duit` folder. It reads `CLAUDE.md` → `AGENTS.md` and the project skills in `.claude/skills/` (`duit-design-system`, `android-device-qa`) automatically.
- **Google Antigravity**: open the folder. It reads `AGENTS.md` and `.agents/skills/` (same skills, kept in sync).
- No restore step is needed for these project skills: they are in Git. Personal tooling notes (for example `.bossku/`) are not in Git and are optional.

## 3. Build and test (never installs on a device)
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-app.ps1 -Target Tests   # unit tests
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-app.ps1 -Target All     # tests + debug + unsigned beta APK
```

## 4. Restore signing (only on a PC that will publish releases)
Copy `duit-signing-recovery.duitvault` from the original PC (USB or password manager; never Git, never cloud without the owner's OK), then:
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\restore-signing-recovery.ps1 -ArchivePath <path>\duit-signing-recovery.duitvault
```
It asks for the recovery passphrase and restores `duit-beta.p12` to `%LOCALAPPDATA%\duit-beta-signing\` (plus `google-services.json`). Never regenerate the key: updates need cert SHA-256 `e26f499ec2524650f5fbb7cf139e62f3de7dd001ad1afbbe1718034a2b785d14`.
Sign: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts\sign-apk.ps1 -OpenWindow` (password typed only in the window it opens).

## 5. Connect the phone (optional)
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\connect-device.ps1 -Pair <ip:pairing-port>   # once per PC: phone > Developer options > Wireless debugging > Pair with code
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\connect-device.ps1 -ListOnly
```
Wireless ADB pairing does **not** move between PCs. Always use `adb -s <serial>`. The phone holds real money data: read-only checks only, never uninstall or `pm clear` `com.diniy.duit.beta`. See `.claude/skills/android-device-qa/SKILL.md`.

## 6. Pick up where you left off
- Status, rules, roadmap: `AGENTS.md` (section 1 is the checkpoint).
- Latest handoff: `docs/v12.0.0-RC-HANDOFF.md` (v12.0.0 release in progress; previous: `docs/v11.1.1-RC-HANDOFF.md`). Infrastructure and recovery: `docs/CROSS_PC_SETUP.md`.
- Backend (private): `git clone https://github.com/erlingdiniy/duit-developer-console.git` only when the Worker or console needs changes.

## 7. Switching between PCs without conflicts
1. Before you leave a PC: `git status` → commit → `git push` (and push the developer console repo if you touched it).
2. On the other PC: `git pull --ff-only` before any edit.
3. Work on one PC at a time; never let two agents edit the same working tree at once.
4. Release staging (`Documents\duit-release-staging\`) and the `.duitvault` stay outside Git on purpose.
