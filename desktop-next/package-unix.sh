#!/usr/bin/env bash
# Run from desktop-next on a clean native runner after prepare.mjs.
set -euo pipefail
case "$(uname -s)-$(uname -m)" in
  Linux-x86_64) os=linux; arch=x86_64; host=linux
    digest=198ae156ab285fa555987219af237b31102fefe8b9d2bc274708a8d4f2865a07 ;;
  Darwin-arm64|Darwin-x86_64) os=macos; host=darwin
    arch=$(uname -m); [[ "$arch" != arm64 ]] || arch=aarch64
    digest=094a1395683c509fd4d48667da0d8b5ef4d42b2abfcd29f2e8149e2f989357c7 ;;
  *) echo "Unsupported native runner" >&2; exit 1 ;;
esac
tmp=$(mktemp -d)
curl -fsSL --max-time 120 "https://dl.google.com/android/repository/platform-tools_r37.0.0-$host.zip" -o "$tmp/tools.zip"
echo "$digest  $tmp/tools.zip" | shasum -a 256 -c -
unzip -q "$tmp/tools.zip" platform-tools/adb platform-tools/NOTICE.txt platform-tools/source.properties -d "$tmp"
node stage-adb.mjs "$tmp/platform-tools"
tools="src-tauri/payload/platform-tools/$os"
"$tools/adb" version
npm run tauri -- icon ../app/src/main/res/drawable-nodpi/next_art.png
(cd src-tauri && cargo tree --locked --edges normal > /dev/null)
node licenses.mjs
npm run build
node --test test/releases.mjs
(cd src-tauri && cargo test --locked --release)
version=$(node -p "require('./package.json').version")
name="Nrfr-Next-Desktop-$version-$os-$arch"
mkdir -p packages
if [[ "$os" == linux ]]; then
  ldd "$tools/adb"
  (cd src-tauri && cargo build --release --locked)
  dest="$tmp/Nrfr-Next"
  mkdir -p "$dest/platform-tools"
  cp src-tauri/target/release/nrfr-next-desktop ../LICENSE README.md "$dest/"
  cp -R src-tauri/target/release/resources "$dest/"
  cp -R "$tools" "$dest/platform-tools/"
  chmod 755 "$dest/nrfr-next-desktop" "$dest/platform-tools/linux/adb"
  tar -czf "packages/$name.tar.gz" -C "$tmp" Nrfr-Next
else
  lipo -archs "$tools/adb"
  otool -L "$tools/adb"
  npm run tauri -- build --bundles app --ci
  app="src-tauri/target/release/bundle/macos/Nrfr Next.app"
  res="$app/Contents/Resources"
  test -f "$res/resources/nrfr-next.apk"
  test -f "$res/resources/shizuku.apk"
  test -s "$res/resources/DEPENDENCIES.txt"
  exe=$(/usr/libexec/PlistBuddy -c 'Print :CFBundleExecutable' "$app/Contents/Info.plist")
  lipo -verify_arch "$(uname -m)" "$app/Contents/MacOS/$exe"
  test -x "$res/platform-tools/macos/adb"
  "$res/platform-tools/macos/adb" version
  ditto -c -k --keepParent "$app" "packages/$name.zip"
fi
shasum -a 256 packages/"$name".*
