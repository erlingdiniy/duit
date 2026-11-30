<#
.SYNOPSIS
    Safe Wireless ADB helper with explicit device serial enforcement.
.DESCRIPTION
    Discovers ADB automatically, supports Wi-Fi pairing (-Pair ip:port), TLS connection
    (-Connect ip:port or mDNS auto-discovery), and read-only com.diniy.duit.beta checks (-CheckApp).
    Never uninstalls or clears data on any device.
#>
[CmdletBinding()]
param(
    [string]$Pair,
    [string]$Connect,
    [string]$Serial,
    [switch]$CheckApp,
    [switch]$ListOnly
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot

function Find-Adb {
    foreach ($candidate in @(
        $(if ($env:ANDROID_HOME) { Join-Path $env:ANDROID_HOME "platform-tools\adb.exe" }),
        $(if ($env:ANDROID_SDK_ROOT) { Join-Path $env:ANDROID_SDK_ROOT "platform-tools\adb.exe" })
    )) {
        if ($candidate -and (Test-Path $candidate)) { return $candidate }
    }
    $localProps = Join-Path $repoRoot "local.properties"
    if (Test-Path $localProps) {
        $line = Get-Content $localProps | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($line) {
            $p = Join-Path (($line -replace '^sdk\.dir=', '' -replace '\\\\', '\' -replace '\\:', ':').Trim()) "platform-tools\adb.exe"
            if (Test-Path $p) { return $p }
        }
    }
    $def = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
    if (Test-Path $def) { return $def }
    $cmd = Get-Command adb.exe -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    throw "adb.exe not found. Run scripts\setup-dev-env.ps1 first."
}

$adb = Find-Adb
Write-Host "[ADB] Using: $adb" -ForegroundColor Cyan

if ($Pair) {
    $code = Read-Host "Enter Wireless Debugging 6-digit pairing code for $Pair"
    & $adb pair $Pair $code
    if ($LASTEXITCODE -ne 0) { throw "adb pair failed." }
}

if ($Connect) {
    & $adb connect $Connect
    if ($LASTEXITCODE -ne 0) { throw "adb connect $Connect failed." }
}

Write-Host "`n=== Connected Devices ===" -ForegroundColor Cyan
$devicesOut = & $adb devices -l
$devicesOut | ForEach-Object { Write-Host $_ }

if (-not $ListOnly -and -not $Connect) {
    $online = @(& $adb devices | Where-Object { $_ -match '\tdevice$' })
    if ($online.Count -eq 0) {
        Write-Host "`n=== Scanning mDNS Wireless Debugging services ===" -ForegroundColor Cyan
        $mdns = @(& $adb mdns services 2>$null)
        $mdns | ForEach-Object { Write-Host $_ }
        $tlsTarget = $mdns | Where-Object { $_ -match '_adb-tls-connect\._tcp\s+([^\s]+)' } | Select-Object -First 1
        if ($tlsTarget -and ($tlsTarget -match '_adb-tls-connect\._tcp\s+([^\s]+)')) {
            $endpoint = $Matches[1]
            Write-Host "[CONNECT] Discovered $endpoint -> adb connect $endpoint" -ForegroundColor Yellow
            & $adb connect $endpoint
            Write-Host "`n=== Updated Devices ===" -ForegroundColor Cyan
            & $adb devices -l
        }
    }
}

$activeIds = @(& $adb devices | Where-Object { $_ -match '\tdevice$' } | ForEach-Object { ($_ -split '\t')[0].Trim() })
if ($activeIds.Count -gt 0) {
    $suggested = if ($Serial) { $Serial } elseif ($activeIds.Count -eq 1) { $activeIds[0] } else { $null }
    if ($suggested) {
        Write-Host "`nExplicit target pinning snippet:" -ForegroundColor Green
        Write-Host "  `$env:ANDROID_SERIAL = `"$suggested`""
        Write-Host "  adb -s `"$suggested`" shell dumpsys package com.diniy.duit.beta | Select-String version"
    } else {
        Write-Host "`n[SAFETY] Multiple devices connected ($($activeIds -join ', ')). Always pass -s <serial> explicitly!" -ForegroundColor Yellow
    }
}

if ($CheckApp) {
    $target = if ($Serial) { $Serial } elseif ($activeIds.Count -eq 1) { $activeIds[0] } else {
        throw "Pass -Serial <device-id> explicitly when checking com.diniy.duit.beta ($($activeIds.Count) devices found)."
    }
    Write-Host "`n=== Read-Only App Check on $target ===" -ForegroundColor Cyan
    & $adb -s $target shell dumpsys package com.diniy.duit.beta | Select-String -Pattern 'versionCode=|versionName=|lastUpdateTime=|firstInstallTime='
    Write-Host "Backups on external storage (names/timestamps only):" -ForegroundColor Cyan
    & $adb -s $target shell "ls -lt /sdcard/Download/*.duitbackup /sdcard/Documents/*.duitbackup /sdcard/Documents/duit/*.duitbackup 2>/dev/null | head -n 5"
}
