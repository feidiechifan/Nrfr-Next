param([Parameter(Mandatory)][string]$Sdk, [Parameter(Mandatory)][string]$Output)
$ErrorActionPreference = 'Stop'
$keys = Join-Path $HOME '.nrfr-next'
$pass = Get-Content "$keys/release.dpapi" | ConvertTo-SecureString
$signer = Join-Path $Sdk 'build-tools/35.0.0/apksigner.bat'
$apk = Join-Path $PSScriptRoot '../app/build/outputs/apk/release/app-release-unsigned.apk'
try {
    $env:NRFR_SIGN_PASS = [Net.NetworkCredential]::new('', $pass).Password
    & $signer sign --ks "$keys/release.p12" --ks-key-alias nrfr-next --ks-pass env:NRFR_SIGN_PASS --out $Output $apk
    if ($LASTEXITCODE) { throw 'Signing failed' }
} finally {
    Remove-Item Env:NRFR_SIGN_PASS -ErrorAction SilentlyContinue
}
& $signer verify --verbose --print-certs $Output
if ($LASTEXITCODE) { throw 'Verification failed' }
