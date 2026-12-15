param(
    [Parameter(Mandatory)][string]$Archive,
    [Parameter(Mandatory)][string]$OutputDir
)
$ErrorActionPreference = "Stop"
$PSNativeCommandUseErrorActionPreference = $true
if ($env:PROCESSOR_ARCHITECTURE -ne 'AMD64') { throw "Requires x64 Windows" }
if ((Get-FileHash -LiteralPath $Archive).Hash -ne '4fe305812db074cea32903a489d061eb4454cbc90a49e8fea677f4b7af764918') { throw "Unexpected Platform-Tools archive" }
$version = (Get-Content -Raw package.json | ConvertFrom-Json).version
$name = "Nrfr-Next-Desktop-$version-windows-x86_64"
$dest = Join-Path $OutputDir $name
if ((Test-Path -LiteralPath $dest) -or (Test-Path -LiteralPath "$dest.zip")) { throw 'Use a fresh output directory' }
$tools = Join-Path ([IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString())
New-Item -ItemType Directory -Path $tools | Out-Null
tar.exe -xf $Archive -C $tools platform-tools/adb.exe platform-tools/AdbWinApi.dll platform-tools/AdbWinUsbApi.dll platform-tools/source.properties platform-tools/NOTICE.txt
node stage-adb.mjs "$tools/platform-tools"
npm.cmd run tauri -- icon ../app/src/main/res/drawable-nodpi/next_art.png | Out-Null
cargo tree --locked --manifest-path src-tauri/Cargo.toml --edges normal | Out-Null
node licenses.mjs
npm.cmd run build
node --test test/releases.mjs
Push-Location src-tauri
try {
    cargo fmt --check
    cargo test --release --locked
    cargo clippy --locked --release --all-targets -- -D warnings
    cargo build --release --locked
} finally { Pop-Location }
New-Item -ItemType Directory -Path "$dest/resources","$dest/platform-tools/windows" | Out-Null
Copy-Item ../LICENSE,README.md $dest
Copy-Item src-tauri/target/release/nrfr-next-desktop.exe "$dest/Nrfr Next.exe"
foreach ($file in 'nrfr-next.apk','shizuku.apk','LICENSE','DEPENDENCIES.txt','THIRD-PARTY.md','NOTICE','ASSET-LICENSE.md') {
    Copy-Item -LiteralPath "src-tauri/payload/$file" -Destination "$dest/resources"
}
foreach ($file in 'adb.exe','AdbWinApi.dll','AdbWinUsbApi.dll','LICENSE','NOTICE.txt','source.properties','ADB-NOTICE.md','libusb-LGPL-2.1.txt','SHA256SUMS') {
    Copy-Item -LiteralPath "src-tauri/payload/platform-tools/windows/$file" -Destination "$dest/platform-tools/windows"
}
Compress-Archive -Path "$dest/*" -DestinationPath "$dest.zip"
Get-FileHash -LiteralPath "$dest.zip"
