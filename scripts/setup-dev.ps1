<#
.SYNOPSIS
    One-command dev setup for duit. on any Windows PC. Thin entry point to setup-dev-env.ps1.
.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\setup-dev.ps1 -PersistEnv -VerifyBuild
#>
& (Join-Path $PSScriptRoot "setup-dev-env.ps1") @args
exit $LASTEXITCODE
