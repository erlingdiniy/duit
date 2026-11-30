<#
.SYNOPSIS
    Wireless ADB pair / discover / connect / list with explicit serials. Thin entry point to connect-wireless-adb.ps1.
.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\connect-device.ps1 -Pair 192.168.1.20:37099
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\connect-device.ps1 -ListOnly
.NOTES
    Pairing is per PC: a new PC must pair again on the phone (Developer options > Wireless debugging).
    This helper never installs, uninstalls or clears apps.
#>
& (Join-Path $PSScriptRoot "connect-wireless-adb.ps1") @args
exit $LASTEXITCODE
