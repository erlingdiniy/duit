<#
.SYNOPSIS
    Checks Git, JDK, Android SDK, platform-tools/ADB, Gradle wrapper, gh and env vars. Thin entry point to verify-dev-env.ps1.
.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\verify-environment.ps1 -RunBuildCheck
#>
& (Join-Path $PSScriptRoot "verify-dev-env.ps1") @args
exit $LASTEXITCODE
