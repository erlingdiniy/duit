<#
.SYNOPSIS
    Portable interactive production APK signer for duit. (uses original duit-beta.p12).
.DESCRIPTION
    Prompts ONLY interactively via apksigner.bat (never captures, logs, or stores keystore
    passwords). Verifies signer certificate SHA-256 == e26f49...5d14 and outputs signed APK.
#>
[CmdletBinding()]
param(
    [string]$ApkPath,
    [string]$VersionName,
    [string]$KeystorePath,
    [string]$KeyAlias = "duit-beta",
    [string]$StagingRoot,
    [string]$OutApk,
    [switch]$OpenWindow
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
$expectedCertSha256 = "e26f499ec2524650f5fbb7cf139e62f3de7dd001ad1afbbe1718034a2b785d14"

function Resolve-SdkDir {
    if ($env:ANDROID_HOME -and (Test-Path $env:ANDROID_HOME)) { return $env:ANDROID_HOME }
    if ($env:ANDROID_SDK_ROOT -and (Test-Path $env:ANDROID_SDK_ROOT)) { return $env:ANDROID_SDK_ROOT }
    $localProps = Join-Path $repoRoot "local.properties"
    if (Test-Path $localProps) {
        $line = Get-Content $localProps | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($line) {
            $parsed = ($line -replace '^sdk\.dir=', '' -replace '\\\\', '\' -replace '\\:', ':').Trim()
            if (Test-Path $parsed) { return $parsed }
        }
    }
    return (Join-Path $env:LOCALAPPDATA "Android\Sdk")
}

if (-not $VersionName) {
    $gp = Join-Path $repoRoot "gradle.properties"
    if (Test-Path $gp) {
        $vLine = Get-Content $gp | Where-Object { $_ -match '^duitBetaVersionName=(.+)$' } | Select-Object -First 1
        if ($vLine -and ($vLine -match '^duitBetaVersionName=(.+)$')) { $VersionName = $Matches[1].Trim() }
    }
    if (-not $VersionName) { $VersionName = "11.1.0" }
}

if (-not $ApkPath) {
    $ApkPath = Join-Path $repoRoot "app\build\outputs\apk\beta\app-beta-unsigned.apk"
}
if (-not (Test-Path $ApkPath)) { throw "Unsigned APK not found: $ApkPath" }

$resolvedKeystore = if ($KeystorePath) {
    $KeystorePath
} elseif ($env:DUIT_BETA_KEYSTORE) {
    $env:DUIT_BETA_KEYSTORE
} else {
    Join-Path $env:LOCALAPPDATA "duit-beta-signing\duit-beta.p12"
}
if (-not (Test-Path $resolvedKeystore)) {
    throw "Production keystore missing at $resolvedKeystore. Restore via scripts\restore-signing-recovery.ps1 or set DUIT_BETA_KEYSTORE. NEVER regenerate."
}

$resolvedStaging = if ($StagingRoot) {
    $StagingRoot
} elseif ($env:DUIT_RELEASE_STAGING) {
    $env:DUIT_RELEASE_STAGING
} else {
    Join-Path ([Environment]::GetFolderPath('MyDocuments')) "duit-release-staging"
}

$targetSigned = if ($OutApk) {
    $OutApk
} else {
    $dir = Join-Path $resolvedStaging "release-v$VersionName"
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    Copy-Item -Path $ApkPath -Destination (Join-Path $dir "duit-$VersionName-unsigned.apk") -Force
    Join-Path $dir "duit-$VersionName.apk"
}

$sdk = Resolve-SdkDir
$bt = Get-ChildItem (Join-Path $sdk "build-tools") -Directory -ErrorAction SilentlyContinue |
    Sort-Object Name -Descending | Select-Object -First 1
if (-not $bt) { throw "No Android build-tools installed under $sdk" }
$apksigner = Join-Path $bt.FullName "apksigner.bat"
$aapt2 = Join-Path $bt.FullName "aapt2.exe"
if (-not (Test-Path $apksigner)) { throw "Missing apksigner.bat at $apksigner" }

if ($OpenWindow -or [Console]::IsInputRedirected) {
    $tempCmd = Join-Path $env:TEMP ("duit-sign-" + [guid]::NewGuid().ToString("N") + ".cmd")
    $tempOut = Join-Path $env:TEMP ("duit-signing-" + [guid]::NewGuid().ToString("N") + ".apk")
    $cmdBody = @"
@echo off
setlocal EnableExtensions DisableDelayedExpansion
title Sign duit. (v$VersionName)
call "$apksigner" sign --ks "$resolvedKeystore" --ks-key-alias "$KeyAlias" --v4-signing-enabled false --out "$tempOut" "$ApkPath"
if errorlevel 1 (
  if exist "$tempOut" del /f /q "$tempOut"
  echo [FAIL] apksigner failed.
  pause
  exit /b 1
)
call "$apksigner" verify --print-certs "$tempOut" | findstr /i "$expectedCertSha256" >nul
if errorlevel 1 (
  del /f /q "$tempOut"
  echo [FAIL] Certificate SHA-256 mismatch!
  pause
  exit /b 1
)
move /y "$tempOut" "$targetSigned" >nul
echo.
echo [SIGNED PASS] $targetSigned
for %%I in ("$targetSigned") do echo Size: %%~zI bytes
certutil -hashfile "$targetSigned" SHA256
echo.
echo Press any key to close this signing window...
pause >nul
exit /b 0
"@
    Set-Content -Path $tempCmd -Value $cmdBody -Encoding ASCII
    try {
        $proc = Start-Process -FilePath "cmd.exe" -ArgumentList "/c", "`"$tempCmd`"" -WindowStyle Normal -Wait -PassThru
        if ($proc.ExitCode -ne 0) { throw "Interactive signing window exited with code $($proc.ExitCode)" }
    } finally {
        Remove-Item -Path $tempCmd -Force -ErrorAction SilentlyContinue
    }
} else {
    $tempOut = Join-Path $env:TEMP ("duit-signing-" + [guid]::NewGuid().ToString("N") + ".apk")
    try {
        Write-Host "==================================================================" -ForegroundColor Cyan
        Write-Host "  Sign duit. ($ApkPath -> $targetSigned)" -ForegroundColor Cyan
        Write-Host "  Keystore: $resolvedKeystore | Alias: $KeyAlias" -ForegroundColor Cyan
        Write-Host "==================================================================" -ForegroundColor Cyan
        & $apksigner sign --ks $resolvedKeystore --ks-key-alias $KeyAlias --v4-signing-enabled false --out $tempOut $ApkPath
        if ($LASTEXITCODE -ne 0) { throw "apksigner failed (exit $LASTEXITCODE)" }
        $verifyOut = (& $apksigner verify --print-certs $tempOut) | Out-String
        if ($LASTEXITCODE -ne 0 -or ($verifyOut -notmatch "(?i)$expectedCertSha256")) {
            throw "Certificate verification failed or SHA-256 mismatch!"
        }
        Move-Item -Path $tempOut -Destination $targetSigned -Force
    } finally {
        if (Test-Path $tempOut) { Remove-Item -Path $tempOut -Force -ErrorAction SilentlyContinue }
    }
}

if (-not (Test-Path $targetSigned)) { throw "Signed APK missing: $targetSigned" }
if (Test-Path $aapt2) {
    $badging = (& $aapt2 dump badging $targetSigned | Select-Object -First 1).ToString().Trim()
    if ($badging -notmatch "name='com\.diniy\.duit\.beta'") {
        throw "Unexpected package ID in signed APK: $badging"
    }
    Write-Host "[BADGING] $badging" -ForegroundColor Green
}
$size = (Get-Item $targetSigned).Length
$sha256 = (Get-FileHash -Path $targetSigned -Algorithm SHA256).Hash.ToLowerInvariant()
Write-Host "[SIGNED PASS] $targetSigned ($size bytes)" -ForegroundColor Green
Write-Host "SHA-256: $sha256" -ForegroundColor Green
