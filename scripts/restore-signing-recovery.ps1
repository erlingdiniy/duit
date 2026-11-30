<#
.SYNOPSIS
    Restores and verifies duit. signing keystore (duit-beta.p12) and Firebase google-services.json
    from an encrypted DUITREC1 .duitvault recovery package on a new authorized Windows PC.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$ArchivePath,
    [string]$RepoRoot,
    [string]$KeystoreDir,
    [switch]$VerifyOnly,
    [switch]$Force
)

$ErrorActionPreference = "Stop"
$resolvedRepo = if ($RepoRoot) { $RepoRoot } else { Split-Path -Parent $PSScriptRoot }
$resolvedKsDir = if ($KeystoreDir) { $KeystoreDir } else { Join-Path $env:LOCALAPPDATA "duit-beta-signing" }

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

function Invoke-Pbkdf2Sha256([byte[]]$PasswordBytes, [byte[]]$Salt, [int]$Iterations, [int]$Length) {
    try {
        $rfc = New-Object System.Security.Cryptography.Rfc2898DeriveBytes($PasswordBytes, $Salt, $Iterations, [System.Security.Cryptography.HashAlgorithmName]::SHA256)
        try { return ,([byte[]]$rfc.GetBytes($Length)) } finally { $rfc.Dispose() }
    } catch {
        $hmac = New-Object System.Security.Cryptography.HMACSHA256 -ArgumentList (, $PasswordBytes)
        try {
            $blockCount = [int][Math]::Ceiling($Length / 32.0)
            $out = New-Object byte[] ($blockCount * 32)
            for ($i = 1; $i -le $blockCount; $i++) {
                $blockIdx = [byte[]]@(
                    [byte](($i -shr 24) -band 0xff),
                    [byte](($i -shr 16) -band 0xff),
                    [byte](($i -shr 8) -band 0xff),
                    [byte]($i -band 0xff)
                )
                $input0 = New-Object byte[] ($Salt.Length + 4)
                [Buffer]::BlockCopy($Salt, 0, $input0, 0, $Salt.Length)
                [Buffer]::BlockCopy($blockIdx, 0, $input0, $Salt.Length, 4)
                $u = $hmac.ComputeHash($input0)
                $t = [byte[]]$u.Clone()
                for ($iter = 2; $iter -le $Iterations; $iter++) {
                    $u = $hmac.ComputeHash($u)
                    for ($b = 0; $b -lt 32; $b++) { $t[$b] = $t[$b] -bxor $u[$b] }
                }
                [Buffer]::BlockCopy($t, 0, $out, ($i - 1) * 32, 32)
            }
            $res = New-Object byte[] $Length
            [Buffer]::BlockCopy($out, 0, $res, 0, $Length)
            return ,$res
        } finally {
            $hmac.Dispose()
        }
    }
}

if (-not (Test-Path $ArchivePath)) { throw "Recovery archive not found: $ArchivePath" }
$raw = [System.IO.File]::ReadAllBytes($ArchivePath)
if ($raw.Length -lt 100) { throw "Invalid or truncated recovery archive." }
$magic = [System.Text.Encoding]::ASCII.GetString($raw, 0, 8)
if ($magic -ne "DUITREC1") { throw "Unsupported recovery format: $magic" }

$iterations = [BitConverter]::ToUInt32($raw, 8)
if ($iterations -lt 100000 -or $iterations -gt 5000000) { throw "Suspicious iteration count: $iterations" }
$salt = New-Object byte[] 32; [Buffer]::BlockCopy($raw, 12, $salt, 0, 32)
$iv = New-Object byte[] 16; [Buffer]::BlockCopy($raw, 44, $iv, 0, 16)
$macOffset = $raw.Length - 32
$cipherLen = $macOffset - 60
if ($cipherLen -le 0) { throw "Corrupt archive payload." }

$sec = Read-Host -AsSecureString "Enter recovery passphrase for $(Split-Path -Leaf $ArchivePath)"
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
$passBytes = $null; $derived = $null; $aesKey = $null; $macKey = $null
try {
    $p = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    $passBytes = [System.Text.Encoding]::UTF8.GetBytes($p)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    $p = $null
}

try {
    Write-Host "[CRYPTO] Verifying integrity (PBKDF2-SHA256 x $iterations + HMAC)..." -ForegroundColor Yellow
    [byte[]]$derived = Invoke-Pbkdf2Sha256 -PasswordBytes $passBytes -Salt $salt -Iterations ([int]$iterations) -Length 64
    $aesKey = New-Object byte[] 32; [Buffer]::BlockCopy($derived, 0, $aesKey, 0, 32)
    $macKey = New-Object byte[] 32; [Buffer]::BlockCopy($derived, 32, $macKey, 0, 32)

    $hmac = New-Object System.Security.Cryptography.HMACSHA256 -ArgumentList (, $macKey)
    try {
        $computed = $hmac.ComputeHash($raw, 0, $macOffset)
    } finally { $hmac.Dispose() }
    $diff = 0
    for ($i = 0; $i -lt 32; $i++) { $diff = $diff -bor ($computed[$i] -bxor $raw[$macOffset + $i]) }
    if ($diff -ne 0) { throw "HMAC verification failed (wrong passphrase or corrupted archive)." }

    $aes = [System.Security.Cryptography.Aes]::Create()
    $aes.Mode = [System.Security.Cryptography.CipherMode]::CBC
    $aes.Padding = [System.Security.Cryptography.PaddingMode]::PKCS7
    $aes.Key = $aesKey
    $aes.IV = $iv
    $dec = $aes.CreateDecryptor()
    try {
        $plainZip = $dec.TransformFinalBlock($raw, 60, $cipherLen)
    } finally {
        $dec.Dispose()
        $aes.Dispose()
    }

    $sha256Alg = [System.Security.Cryptography.SHA256]::Create()
    $ms = New-Object System.IO.MemoryStream -ArgumentList (, $plainZip)
    try {
        $zip = New-Object System.IO.Compression.ZipArchive($ms, [System.IO.Compression.ZipArchiveMode]::Read)
        try {
            $mEntry = $zip.GetEntry("manifest.json")
            if (-not $mEntry) { throw "manifest.json missing from recovery archive." }
            $sr = New-Object System.IO.StreamReader($mEntry.Open(), [System.Text.Encoding]::UTF8)
            $manifest = $sr.ReadToEnd() | ConvertFrom-Json
            $sr.Dispose()

            foreach ($prop in $manifest.files.PSObject.Properties) {
                $name = $prop.Name
                $meta = $prop.Value
                $entry = $zip.GetEntry($name)
                if (-not $entry) { throw "Expected file '$name' missing from archive." }
                $ems = New-Object System.IO.MemoryStream
                $es = $entry.Open()
                try { $es.CopyTo($ems) } finally { $es.Dispose() }
                $fileBytes = $ems.ToArray()
                $ems.Dispose()
                $hashHex = ([BitConverter]::ToString($sha256Alg.ComputeHash($fileBytes)) -replace '-', '').ToLowerInvariant()
                if ($hashHex -ne $meta.sha256) { throw "SHA-256 mismatch for '$name'!" }
                Write-Host "[VERIFIED] $name ($($fileBytes.Length) bytes, sha256=$hashHex)" -ForegroundColor Green

                if (-not $VerifyOnly) {
                    $dest = switch ($name) {
                        "duit-beta.p12"        { Join-Path $resolvedKsDir "duit-beta.p12" }
                        "google-services.json" { Join-Path $resolvedRepo "app\src\beta\google-services.json" }
                        default                { $null }
                    }
                    if ($dest) {
                        if ((Test-Path $dest) -and -not $Force) {
                            Write-Host "[SKIP] Destination already exists (pass -Force to overwrite): $dest" -ForegroundColor Yellow
                        } else {
                            New-Item -ItemType Directory -Force -Path (Split-Path -Parent $dest) | Out-Null
                            [System.IO.File]::WriteAllBytes($dest, $fileBytes)
                            Write-Host "[RESTORED] $dest" -ForegroundColor Green
                        }
                    }
                }
            }
        } finally {
            $zip.Dispose()
        }
    } finally {
        $ms.Dispose()
        $sha256Alg.Dispose()
    }
    Write-Host "[PASS] Recovery archive verified$(if (-not $VerifyOnly) { ' & restored' })." -ForegroundColor Green
} finally {
    foreach ($arr in @($passBytes, $derived, $aesKey, $macKey)) {
        if ($arr) { [Array]::Clear($arr, 0, $arr.Length) }
    }
}
