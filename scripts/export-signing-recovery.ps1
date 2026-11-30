<#
.SYNOPSIS
    Creates a password-encrypted, integrity-checked recovery vault (.duitvault) containing the
    original production keystore (duit-beta.p12) and optional Firebase app\src\beta\google-services.json.
.NOTES
    - Pure .NET PBKDF2-HMAC-SHA256 (600,000 iterations) + AES-256-CBC + Encrypt-then-MAC HMAC-SHA256.
    - Passphrase is entered interactively (masked) twice directly on the console; never stored or logged.
    - Output defaults outside Git to Documents\duit-release-staging\recovery\.
#>
[CmdletBinding()]
param(
    [string]$KeystorePath,
    [string]$OutDir,
    [string]$OutputName = "duit-signing-recovery.duitvault"
)

$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
$expectedCertSha256 = "e26f499ec2524650f5fbb7cf139e62f3de7dd001ad1afbbe1718034a2b785d14"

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

$resolvedKs = if ($KeystorePath) {
    $KeystorePath
} elseif ($env:DUIT_BETA_KEYSTORE) {
    $env:DUIT_BETA_KEYSTORE
} else {
    Join-Path $env:LOCALAPPDATA "duit-beta-signing\duit-beta.p12"
}
if (-not (Test-Path $resolvedKs)) {
    throw "Production keystore missing at $resolvedKs"
}

$stagingRoot = if ($env:DUIT_RELEASE_STAGING) {
    $env:DUIT_RELEASE_STAGING
} else {
    Join-Path ([Environment]::GetFolderPath('MyDocuments')) "duit-release-staging"
}
$resolvedOutDir = if ($OutDir) { $OutDir } else { Join-Path $stagingRoot "recovery" }
$repoFull = [System.IO.Path]::GetFullPath($repoRoot).TrimEnd('\', '/')
$outFull = [System.IO.Path]::GetFullPath($resolvedOutDir).TrimEnd('\', '/')
if ($outFull.Equals($repoFull, [StringComparison]::OrdinalIgnoreCase) -or
    $outFull.StartsWith($repoFull + [System.IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
    throw "SAFETY BLOCK: Refusing to store recovery archive inside Git repository ($repoRoot)."
}
New-Item -ItemType Directory -Force -Path $resolvedOutDir | Out-Null
$outFile = Join-Path $resolvedOutDir $OutputName

$gsPath = Join-Path $repoRoot "app\src\beta\google-services.json"
$hasGs = Test-Path $gsPath

Write-Host "============================================================================" -ForegroundColor Cyan
Write-Host "  duit. Encrypted Signing Recovery Export (AES-256 + HMAC-SHA256)" -ForegroundColor Cyan
Write-Host "============================================================================" -ForegroundColor Cyan
Write-Host "  Keystore        : $resolvedKs"
Write-Host "  Firebase JSON   : $(if ($hasGs) { $gsPath } else { 'Not present (optional)' })"
Write-Host "  Output Archive  : $outFile"
Write-Host "============================================================================" -ForegroundColor Cyan
Write-Host ""

$sec1 = Read-Host -AsSecureString "Enter NEW recovery passphrase (minimum 12 characters)"
$sec2 = Read-Host -AsSecureString "Confirm recovery passphrase"

$bstr1 = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec1)
$bstr2 = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec2)
$passBytes = $null
$derived = $null
$aesKey = $null
$macKey = $null
try {
    $p1 = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr1)
    $p2 = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr2)
    if ($p1 -ne $p2) { throw "Passphrases do not match." }
    if ($p1.Length -lt 12) { throw "Passphrase must be at least 12 characters." }
    $passBytes = [System.Text.Encoding]::UTF8.GetBytes($p1)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr1)
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr2)
    $p1 = $null
    $p2 = $null
}

try {
    $ksBytes = [System.IO.File]::ReadAllBytes($resolvedKs)
    $ksSha = (Get-FileHash -Path $resolvedKs -Algorithm SHA256).Hash.ToLowerInvariant()
    $filesManifest = [ordered]@{
        "duit-beta.p12" = @{
            sizeBytes = $ksBytes.Length
            sha256 = $ksSha
            expectedCertSha256 = $expectedCertSha256
        }
    }
    $gsBytes = $null
    if ($hasGs) {
        $gsBytes = [System.IO.File]::ReadAllBytes($gsPath)
        $gsSha = (Get-FileHash -Path $gsPath -Algorithm SHA256).Hash.ToLowerInvariant()
        $filesManifest["google-services.json"] = @{
            sizeBytes = $gsBytes.Length
            sha256 = $gsSha
        }
    }
    $manifestJson = ([ordered]@{
        format = "DUITREC1"
        createdUtc = [DateTime]::UtcNow.ToString("o")
        repo = "erlingdiniy/duit"
        packageId = "com.diniy.duit.beta"
        files = $filesManifest
    } | ConvertTo-Json -Depth 5)
    $manifestBytes = [System.Text.Encoding]::UTF8.GetBytes($manifestJson)

    $zipMs = New-Object System.IO.MemoryStream
    try {
        $zip = New-Object System.IO.Compression.ZipArchive($zipMs, [System.IO.Compression.ZipArchiveMode]::Create, $true)
        try {
            foreach ($item in @(
                @{ Name = "manifest.json"; Bytes = $manifestBytes },
                @{ Name = "duit-beta.p12"; Bytes = $ksBytes }
            ) + $(if ($hasGs) { @(@{ Name = "google-services.json"; Bytes = $gsBytes }) } else { @() })) {
                $e = $zip.CreateEntry($item.Name, [System.IO.Compression.CompressionLevel]::Optimal)
                $es = $e.Open()
                try { $es.Write($item.Bytes, 0, $item.Bytes.Length) } finally { $es.Dispose() }
            }
        } finally {
            $zip.Dispose()
        }
        $plainZip = $zipMs.ToArray()
    } finally {
        $zipMs.Dispose()
    }

    $iterations = 600000
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $salt = New-Object byte[] 32
    $iv = New-Object byte[] 16
    $rng.GetBytes($salt)
    $rng.GetBytes($iv)
    $rng.Dispose()

    Write-Host "[CRYPTO] Deriving 512-bit AES+HMAC keys (PBKDF2-SHA256 x $iterations)..." -ForegroundColor Yellow
    [byte[]]$derived = Invoke-Pbkdf2Sha256 -PasswordBytes $passBytes -Salt $salt -Iterations $iterations -Length 64
    $aesKey = New-Object byte[] 32
    $macKey = New-Object byte[] 32
    [Buffer]::BlockCopy($derived, 0, $aesKey, 0, 32)
    [Buffer]::BlockCopy($derived, 32, $macKey, 0, 32)

    $aes = [System.Security.Cryptography.Aes]::Create()
    $aes.Mode = [System.Security.Cryptography.CipherMode]::CBC
    $aes.Padding = [System.Security.Cryptography.PaddingMode]::PKCS7
    $aes.Key = $aesKey
    $aes.IV = $iv
    $enc = $aes.CreateEncryptor()
    try {
        $cipher = $enc.TransformFinalBlock($plainZip, 0, $plainZip.Length)
    } finally {
        $enc.Dispose()
        $aes.Dispose()
    }

    $magic = [System.Text.Encoding]::ASCII.GetBytes("DUITREC1")
    $iterBytes = [BitConverter]::GetBytes([UInt32]$iterations)
    $authHeaderPlusCipher = New-Object byte[] (8 + 4 + 32 + 16 + $cipher.Length)
    [Buffer]::BlockCopy($magic, 0, $authHeaderPlusCipher, 0, 8)
    [Buffer]::BlockCopy($iterBytes, 0, $authHeaderPlusCipher, 8, 4)
    [Buffer]::BlockCopy($salt, 0, $authHeaderPlusCipher, 12, 32)
    [Buffer]::BlockCopy($iv, 0, $authHeaderPlusCipher, 44, 16)
    [Buffer]::BlockCopy($cipher, 0, $authHeaderPlusCipher, 60, $cipher.Length)

    $hmacOut = New-Object System.Security.Cryptography.HMACSHA256 -ArgumentList (, $macKey)
    try { $tag = $hmacOut.ComputeHash($authHeaderPlusCipher) } finally { $hmacOut.Dispose() }

    $tmpOut = "$outFile.tmp"
    $fs = [System.IO.File]::Create($tmpOut)
    try {
        $fs.Write($authHeaderPlusCipher, 0, $authHeaderPlusCipher.Length)
        $fs.Write($tag, 0, $tag.Length)
    } finally {
        $fs.Dispose()
    }
    Move-Item -Path $tmpOut -Destination $outFile -Force

    # Self-verify round-trip in RAM before finishing
    $rawCheck = [System.IO.File]::ReadAllBytes($outFile)
    $cipherOff = 60
    $cipherLen = $rawCheck.Length - 60 - 32
    $aesDec = [System.Security.Cryptography.Aes]::Create()
    $aesDec.Mode = [System.Security.Cryptography.CipherMode]::CBC
    $aesDec.Padding = [System.Security.Cryptography.PaddingMode]::PKCS7
    $aesDec.Key = $aesKey
    $aesDec.IV = $iv
    $dec = $aesDec.CreateDecryptor()
    try {
        $decZip = $dec.TransformFinalBlock($rawCheck, $cipherOff, $cipherLen)
    } finally {
        $dec.Dispose()
        $aesDec.Dispose()
    }
    $checkMs = New-Object System.IO.MemoryStream -ArgumentList (, $decZip)
    try {
        $checkZip = New-Object System.IO.Compression.ZipArchive($checkMs, [System.IO.Compression.ZipArchiveMode]::Read)
        try {
            if (-not $checkZip.GetEntry("duit-beta.p12") -or -not $checkZip.GetEntry("manifest.json")) {
                throw "Self-verification failed: expected entries missing!"
            }
        } finally { $checkZip.Dispose() }
    } finally { $checkMs.Dispose() }

    $vaultSha = (Get-FileHash -Path $outFile -Algorithm SHA256).Hash.ToLowerInvariant()
    $vaultSize = (Get-Item $outFile).Length
    Set-Content -Path "$outFile.sha256.txt" -Value "$vaultSha  $OutputName" -Encoding ASCII
    Write-Host ""
    Write-Host "[RECOVERY EXPORT PASS] $outFile ($vaultSize bytes)" -ForegroundColor Green
    Write-Host "Archive SHA-256 : $vaultSha" -ForegroundColor Green
    Write-Host "Checksum file   : $outFile.sha256.txt" -ForegroundColor Green
    Write-Host "Store this .duitvault on offline/encrypted backup storage (NEVER commit to Git)." -ForegroundColor Yellow
} finally {
    foreach ($arr in @($passBytes, $derived, $aesKey, $macKey)) {
        if ($arr) { [Array]::Clear($arr, 0, $arr.Length) }
    }
}
