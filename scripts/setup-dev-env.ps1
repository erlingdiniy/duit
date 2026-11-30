<#
.SYNOPSIS
    Portable Windows setup script for duit. (any Windows username/folder).
.DESCRIPTION
    Detects or installs required toolchain prerequisites (Git, JDK 17+, Android SDK platform 35,
    platform-tools/adb, build-tools), writes/repairs local.properties, configures session/user env,
    and runs scripts\verify-dev-env.ps1.
#>
[CmdletBinding()]
param(
    [switch]$PersistEnv,
    [switch]$InstallMissing,
    [switch]$VerifyBuild,
    [switch]$DryRunGradleDeps
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot

function Find-Java17Home {
    $candidates = New-Object System.Collections.Generic.List[string]
    if ($env:JAVA_HOME) { $candidates.Add($env:JAVA_HOME) }
    $javaCmd = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($javaCmd) {
        $binDir = Split-Path -Parent $javaCmd.Source
        $candidates.Add((Split-Path -Parent $binDir))
    }
    foreach ($root in @(
        "C:\Program Files\Eclipse Adoptium",
        "C:\Program Files\Java",
        "C:\Program Files\Microsoft",
        "C:\Program Files\Amazon Corretto",
        "C:\Program Files\Android\Android Studio\jbr",
        (Join-Path $env:LOCALAPPDATA "Programs\Eclipse Adoptium")
    )) {
        if (-not (Test-Path $root)) { continue }
        if (Test-Path (Join-Path $root "bin\java.exe")) {
            $candidates.Add($root)
        } else {
            Get-ChildItem -Path $root -Directory -ErrorAction SilentlyContinue |
                Sort-Object Name -Descending |
                ForEach-Object { if (Test-Path (Join-Path $_.FullName "bin\java.exe")) { $candidates.Add($_.FullName) } }
        }
    }
    foreach ($javaDir in ($candidates | Select-Object -Unique)) {
        $exe = Join-Path $javaDir "bin\java.exe"
        if (-not (Test-Path $exe)) { continue }
        $verOut = (& cmd.exe /c "`"$exe`" -version 2>&1") | Out-String
        if ($verOut -match 'version "(\d+)') {
            $major = [int]$Matches[1]
            if ($major -ge 17) { return $javaDir }
        }
    }
    return $null
}

function Find-AndroidSdk {
    $candidates = @()
    if ($env:ANDROID_HOME) { $candidates += $env:ANDROID_HOME }
    if ($env:ANDROID_SDK_ROOT) { $candidates += $env:ANDROID_SDK_ROOT }
    $localProps = Join-Path $repoRoot "local.properties"
    if (Test-Path $localProps) {
        $line = Get-Content $localProps | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($line) {
            $candidates += ($line -replace '^sdk\.dir=', '' -replace '\\\\', '\' -replace '\\:', ':').Trim()
        }
    }
    $candidates += @(
        (Join-Path $env:LOCALAPPDATA "Android\Sdk"),
        "C:\Android\Sdk",
        (Join-Path $env:USERPROFILE "AppData\Local\Android\Sdk")
    )
    foreach ($dir in ($candidates | Where-Object { $_ } | Select-Object -Unique)) {
        if ((Test-Path (Join-Path $dir "platform-tools\adb.exe")) -or (Test-Path (Join-Path $dir "platforms"))) {
            return $dir
        }
    }
    return $null
}

function Escape-PropsPath([string]$PathValue) {
    return ($PathValue -replace '\\', '\\' -replace ':', '\:')
}

Write-Host "=== duit. Portable Setup ($repoRoot) ===" -ForegroundColor Cyan

# 1. Git
$gitCmd = Get-Command git.exe -ErrorAction SilentlyContinue
if (-not $gitCmd -and $InstallMissing) {
    $winget = Get-Command winget.exe -ErrorAction SilentlyContinue
    if ($winget) {
        Write-Host "[SETUP] Installing Git via winget..." -ForegroundColor Yellow
        & $winget.Source install --id Git.Git -e --accept-source-agreements --accept-package-agreements
        $gitCmd = Get-Command git.exe -ErrorAction SilentlyContinue
    }
}
if ($gitCmd) {
    Write-Host "[OK] Git: $($gitCmd.Source)" -ForegroundColor Green
} else {
    Write-Host "[WARN] Git not found on PATH. Install: winget install --id Git.Git -e" -ForegroundColor Yellow
}

# 2. JDK 17+
$java17 = Find-Java17Home
if (-not $java17 -and $InstallMissing) {
    $winget = Get-Command winget.exe -ErrorAction SilentlyContinue
    if ($winget) {
        Write-Host "[SETUP] Installing Eclipse Temurin JDK 17 via winget..." -ForegroundColor Yellow
        & $winget.Source install --id EclipseAdoptium.Temurin.17.JDK -e --accept-source-agreements --accept-package-agreements
        $java17 = Find-Java17Home
    }
}
if ($java17) {
    $env:JAVA_HOME = $java17
    $jBin = Join-Path $java17 "bin"
    if ($env:PATH -notlike "*$jBin*") { $env:PATH = "$jBin;$env:PATH" }
    Write-Host "[OK] JAVA_HOME: $java17" -ForegroundColor Green
    if ($PersistEnv) {
        [Environment]::SetEnvironmentVariable("JAVA_HOME", $java17, "User")
    }
} else {
    Write-Host "[MISS] JDK 17+ not found. Install: winget install --id EclipseAdoptium.Temurin.17.JDK -e" -ForegroundColor Red
}

# 3. Android SDK
$sdk = Find-AndroidSdk
if (-not $sdk) {
    Write-Host "[MISS] Android SDK not found. Install Android Studio or Android cmdline-tools to %LOCALAPPDATA%\Android\Sdk." -ForegroundColor Red
} else {
    $env:ANDROID_HOME = $sdk
    $env:ANDROID_SDK_ROOT = $sdk
    $pt = Join-Path $sdk "platform-tools"
    if ((Test-Path $pt) -and ($env:PATH -notlike "*$pt*")) { $env:PATH = "$pt;$env:PATH" }
    Write-Host "[OK] ANDROID_HOME: $sdk" -ForegroundColor Green

    if ($PersistEnv) {
        [Environment]::SetEnvironmentVariable("ANDROID_HOME", $sdk, "User")
        [Environment]::SetEnvironmentVariable("ANDROID_SDK_ROOT", $sdk, "User")
    }

    # Check android-35 & build-tools via sdkmanager if InstallMissing
    $hasPlatform35 = Test-Path (Join-Path $sdk "platforms\android-35")
    $hasBuildTools = (Get-ChildItem (Join-Path $sdk "build-tools") -Directory -ErrorAction SilentlyContinue).Count -gt 0
    $hasAdb = Test-Path (Join-Path $sdk "platform-tools\adb.exe")
    if ((-not $hasPlatform35 -or -not $hasBuildTools -or -not $hasAdb) -and $InstallMissing) {
        $sdkMgr = Join-Path $sdk "cmdline-tools\latest\bin\sdkmanager.bat"
        if (Test-Path $sdkMgr) {
            Write-Host "[SETUP] Installing platform-tools, platforms;android-35, build-tools;36.0.0..." -ForegroundColor Yellow
            & $sdkMgr "platform-tools" "platforms;android-35" "build-tools;36.0.0"
        }
    }

    # Generate or repair local.properties cleanly
    $localProps = Join-Path $repoRoot "local.properties"
    $escapedSdk = Escape-PropsPath $sdk
    if (-not (Test-Path $localProps)) {
        @("sdk.dir=$escapedSdk") | Set-Content -Path $localProps -Encoding ASCII
        Write-Host "[CREATED] $localProps (sdk.dir=$sdk)" -ForegroundColor Green
    } else {
        $lines = @(Get-Content $localProps)
        $hasValidSdk = $false
        $newLines = New-Object System.Collections.Generic.List[string]
        $updated = $false
        foreach ($l in $lines) {
            if ($l -match '^sdk\.dir=(.+)$') {
                $cur = ($Matches[1] -replace '\\\\', '\' -replace '\\:', ':').Trim()
                if (Test-Path $cur) {
                    $hasValidSdk = $true
                    $newLines.Add($l)
                } else {
                    $newLines.Add("sdk.dir=$escapedSdk")
                    $updated = $true
                }
            } else {
                $newLines.Add($l)
            }
        }
        if (-not $hasValidSdk -and -not $updated) {
            $newLines.Add("sdk.dir=$escapedSdk")
            $updated = $true
        }
        if ($updated) {
            $newLines | Set-Content -Path $localProps -Encoding ASCII
            Write-Host "[UPDATED] $localProps -> sdk.dir=$sdk" -ForegroundColor Green
        } else {
            Write-Host "[OK] local.properties sdk.dir valid" -ForegroundColor Green
        }
    }
}

if ($DryRunGradleDeps -or $VerifyBuild) {
    Push-Location $repoRoot
    try {
        if ($DryRunGradleDeps) {
            Write-Host "[SETUP] Resolving Gradle dependencies (--refresh-dependencies skipped unless needed)..." -ForegroundColor Cyan
            & .\gradlew.bat :app:dependencies --configuration debugRuntimeClasspath --no-daemon --max-workers=1 | Out-Null
            if ($LASTEXITCODE -ne 0) { throw "Gradle dependency resolution failed." }
            Write-Host "[OK] Gradle dependency graph resolved." -ForegroundColor Green
        }
    } finally {
        Pop-Location
    }
}

Write-Host ""
$verifyArgs = @{}
if ($VerifyBuild) { $verifyArgs.RunBuildCheck = $true }
& (Join-Path $PSScriptRoot "verify-dev-env.ps1") @verifyArgs
exit $LASTEXITCODE
