<#
.SYNOPSIS
    Verifies local Windows prerequisites and optional maintainer assets for duit.
.DESCRIPTION
    Checks Git, JDK 17+, Android SDK (platform 35, platform-tools/adb, build-tools/apksigner+aapt2),
    local.properties, Gradle Wrapper, optional keystore/Firebase/gh readiness, ADB devices, and
    optionally runs unit tests + debug assembly.
#>
[CmdletBinding()]
param(
    [switch]$RunBuildCheck,
    [switch]$IncludeBetaCheck
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
$failures = 0

function Report-Check([string]$Status, [string]$Label, [string]$Detail) {
    $color = switch ($Status) {
        "OK"   { "Green" }
        "INFO" { "Cyan" }
        "WARN" { "Yellow" }
        default { "Red" }
    }
    Write-Host ("[{0,-4}] {1,-22} {2}" -f $Status, $Label, $Detail) -ForegroundColor $color
}

function Resolve-SdkDir {
    if ($env:ANDROID_HOME -and (Test-Path $env:ANDROID_HOME)) { return $env:ANDROID_HOME }
    if ($env:ANDROID_SDK_ROOT -and (Test-Path $env:ANDROID_SDK_ROOT)) { return $env:ANDROID_SDK_ROOT }
    $localProps = Join-Path $repoRoot "local.properties"
    if (Test-Path $localProps) {
        $line = Get-Content $localProps | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($line) {
            return ($line -replace '^sdk\.dir=', '' -replace '\\\\', '\' -replace '\\:', ':').Trim()
        }
    }
    return (Join-Path $env:LOCALAPPDATA "Android\Sdk")
}

Write-Host "=== duit. Environment Verification ($repoRoot) ===" -ForegroundColor Cyan

# 1. Git
$git = Get-Command git.exe -ErrorAction SilentlyContinue
if ($git) {
    $gitVer = (& $git.Source --version).Trim()
    Report-Check "OK" "Git" $gitVer
} else {
    Report-Check "FAIL" "Git" "git.exe not found"
    $failures++
}

# 2. JDK 17+
$javaExe = if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
    Join-Path $env:JAVA_HOME "bin\java.exe"
} else {
    $c = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($c) { $c.Source } else { $null }
}
if ($javaExe) {
    $jOut = (& cmd.exe /c "`"$javaExe`" -version 2>&1" | Select-Object -First 1).ToString().Trim()
    if ($jOut -match 'version "(\d+)' -and ([int]$Matches[1] -ge 17)) {
        Report-Check "OK" "Java JDK 17+" "$jOut ($javaExe)"
    } else {
        Report-Check "FAIL" "Java JDK 17+" "Found older JDK: $jOut"
        $failures++
    }
} else {
    Report-Check "FAIL" "Java JDK 17+" "java.exe / JAVA_HOME not found"
    $failures++
}

# 3. Android SDK + platform 35 + adb + build-tools
$sdk = Resolve-SdkDir
if (Test-Path $sdk) {
    Report-Check "OK" "Android SDK" $sdk
} else {
    Report-Check "FAIL" "Android SDK" "Missing at $sdk"
    $failures++
}

$p35 = Join-Path $sdk "platforms\android-35"
if (Test-Path $p35) {
    Report-Check "OK" "Android API 35" $p35
} else {
    Report-Check "FAIL" "Android API 35" "Missing $p35"
    $failures++
}

$adb = Join-Path $sdk "platform-tools\adb.exe"
if (Test-Path $adb) {
    Report-Check "OK" "ADB (platform-tools)" $adb
} else {
    Report-Check "FAIL" "ADB (platform-tools)" "Missing $adb"
    $failures++
}

$bt = Get-ChildItem (Join-Path $sdk "build-tools") -Directory -ErrorAction SilentlyContinue |
    Sort-Object Name -Descending | Select-Object -First 1
if ($bt -and (Test-Path (Join-Path $bt.FullName "apksigner.bat")) -and (Test-Path (Join-Path $bt.FullName "aapt2.exe"))) {
    Report-Check "OK" "SDK Build-Tools" $bt.FullName
} else {
    Report-Check "FAIL" "SDK Build-Tools" "Missing apksigner.bat/aapt2.exe under $sdk\build-tools"
    $failures++
}

# 4. local.properties & Gradle Wrapper
$lp = Join-Path $repoRoot "local.properties"
if (Test-Path $lp) {
    Report-Check "OK" "local.properties" "Present"
} else {
    Report-Check "WARN" "local.properties" "Missing (run scripts\setup-dev-env.ps1)"
}

$gradlew = Join-Path $repoRoot "gradlew.bat"
if (Test-Path $gradlew) {
    Report-Check "OK" "Gradle Wrapper" $gradlew
} else {
    Report-Check "FAIL" "Gradle Wrapper" "Missing $gradlew"
    $failures++
}

# 5. Optional maintainer tooling / secrets status (never fail open-source builds)
$keystore = if ($env:DUIT_BETA_KEYSTORE) { $env:DUIT_BETA_KEYSTORE } else { Join-Path $env:LOCALAPPDATA "duit-beta-signing\duit-beta.p12" }
if (Test-Path $keystore) {
    Report-Check "OK" "Release Keystore" $keystore
} else {
    Report-Check "INFO" "Release Keystore" "Not present (restore with scripts\restore-signing-recovery.ps1 when signing releases)"
}

$gsJson = Join-Path $repoRoot "app\src\beta\google-services.json"
if (Test-Path $gsJson) {
    Report-Check "OK" "Firebase config" $gsJson
} else {
    Report-Check "INFO" "Firebase config" "Optional google-services.json absent (source builds compile without FCM; restore via recovery vault for releases)"
}

$gh = Get-Command gh.exe -ErrorAction SilentlyContinue
if ($gh) {
    $null = & $gh.Source auth status 2>&1
    if ($LASTEXITCODE -eq 0) {
        Report-Check "OK" "GitHub CLI (gh)" "Authenticated"
    } else {
        Report-Check "INFO" "GitHub CLI (gh)" "Installed, not authenticated (run: gh auth login)"
    }
} else {
    Report-Check "INFO" "GitHub CLI (gh)" "Optional (install via: winget install GitHub.cli)"
}

if (Test-Path $adb) {
    $devs = @(& $adb devices | Where-Object { $_ -match '\tdevice$' } | ForEach-Object { ($_ -split '\t')[0].Trim() })
    Report-Check "INFO" "ADB Devices" $(if ($devs.Count -gt 0) { $devs -join ", " } else { "None connected" })
}

$emu = Join-Path $sdk "emulator\emulator.exe"
if (Test-Path $emu) {
    $avds = @(& $emu -list-avds 2>$null)
    Report-Check "INFO" "Android AVDs" $(if ($avds.Count -gt 0) { $avds -join ", " } else { "None configured" })
}

if ($failures -gt 0) {
    Write-Host "[FAIL] $failures prerequisite check(s) failed. Run scripts\setup-dev-env.ps1 to fix." -ForegroundColor Red
    exit 1
}

if ($RunBuildCheck) {
    Write-Host "`n[BUILD] Running :app:testDebugUnitTest :app:assembleDebug..." -ForegroundColor Cyan
    Push-Location $repoRoot
    try {
        $tasks = @(":app:testDebugUnitTest", ":app:assembleDebug")
        if ($IncludeBetaCheck) {
            $tasks += @(":app:testBetaUnitTest", ":app:assembleBeta", ":app:verifyBetaReleaseIsolation")
        }
        & .\gradlew.bat @tasks --no-daemon --max-workers=1
        if ($LASTEXITCODE -ne 0) {
            Write-Host "[FAIL] Gradle verification build failed." -ForegroundColor Red
            exit $LASTEXITCODE
        }
        Write-Host "[PASS] Build and unit tests passed." -ForegroundColor Green
    } finally {
        Pop-Location
    }
}

Write-Host "[PASS] Environment verified." -ForegroundColor Green
exit 0
