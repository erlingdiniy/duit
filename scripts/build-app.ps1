<#
.SYNOPSIS
    Builds and tests duit. without installing anything on any device.
.DESCRIPTION
    Debug  -> app\build\outputs\apk\debug\app-debug.apk
    Beta   -> app\build\outputs\apk\beta\app-beta-unsigned.apk (sign with scripts\sign-apk.ps1 -OpenWindow)
    Tests  -> debug + beta unit tests
    All    -> Tests, then Debug and Beta
    Install explicitly with: adb -s <emulator-serial> install -r <apk>   (never `gradlew install*` while a phone is connected)
.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-app.ps1 -Target All
#>
[CmdletBinding()]
param(
    [ValidateSet("Debug", "Beta", "Tests", "All")]
    [string]$Target = "Debug"
)
$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
$tasks = switch ($Target) {
    "Debug" { @(":app:assembleDebug") }
    "Beta"  { @(":app:assembleBeta") }
    "Tests" { @(":app:testDebugUnitTest", ":app:testBetaUnitTest") }
    "All"   { @(":app:testDebugUnitTest", ":app:testBetaUnitTest", ":app:assembleDebug", ":app:assembleBeta") }
}
Push-Location $repoRoot
try {
    & .\gradlew.bat @tasks
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed: $($tasks -join ' ')" }
} finally {
    Pop-Location
}
Get-ChildItem (Join-Path $repoRoot "app\build\outputs\apk") -Recurse -Filter *.apk -ErrorAction SilentlyContinue |
    Where-Object { $_.Directory.Name -in @("debug", "beta") -and $_.LastWriteTime -gt (Get-Date).AddHours(-1) } |
    ForEach-Object { Write-Host "[APK] $($_.FullName) ($($_.Length) bytes)" -ForegroundColor Green }
