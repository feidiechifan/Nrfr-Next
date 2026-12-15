"""Run from the checkout root: python scripts/release.py VERSION DIRECTORY NOTES.md"""
import hashlib
import json
import plistlib
import re
import sys
import tarfile
import zipfile
from pathlib import Path


def digest(data):
    return hashlib.sha256(data).hexdigest()


def check(condition, reason):
    if not condition:
        raise ValueError(reason)


def version(value):
    check(re.fullmatch(r'(0|[1-9]\d{0,8})(\.(0|[1-9]\d{0,8})){2}', value), value)
    return tuple(map(int, value.split('.')))


def verify_archive(path, platform, apk, desktop):
    linux = platform.startswith('linux')
    mac = platform.startswith('macos')
    prefix = 'Nrfr-Next/' if linux else 'Nrfr Next.app/Contents/Resources/' if mac else ''
    with (tarfile.open(path, 'r:gz') if linux else zipfile.ZipFile(path)) as archive:
        def read(name):
            if linux:
                return archive.extractfile(name).read()
            return archive.read(name)

        resources = prefix + 'resources/'
        check(read(resources + 'nrfr-next.apk') == apk, 'Embedded APK mismatch')
        check(digest(read(resources + 'shizuku.apk')) ==
              '6e273ab0e991c4e79bc8b1bbb9b9dd739ccac1a8712a541a214078886b7b790f', 'Shizuku')
        for name in ['NOTICE', 'LICENSE', 'DEPENDENCIES.txt', 'THIRD-PARTY.md', 'ASSET-LICENSE.md']:
            check(read(resources + name), name)
        tools = prefix + 'platform-tools/' + platform.split('-')[0] + '/'
        for notice in ['LICENSE', 'NOTICE.txt', 'ADB-NOTICE.md', 'libusb-LGPL-2.1.txt']:
            check(read(tools + notice), notice)
        check(b'Pkg.Revision=37.0.0' in read(tools + 'source.properties'), 'ADB version')
        for line in read(tools + 'SHA256SUMS').decode().splitlines():
            sha, name = line.split()
            check(digest(read(tools + name)) == sha, name)
        check(read(tools + ('adb' if linux or mac else 'adb.exe')), 'ADB')
        if linux:
            exe = 'Nrfr-Next/nrfr-next-desktop'
            data = read(exe)
            check(data[:4] == b'\x7fELF' and data[18:20] == b'\x3e\0', 'ELF x64')
            for name in [exe, tools + 'adb']:
                check(archive.getmember(name).mode & 0o111, name)
        elif mac:
            root = 'Nrfr Next.app/Contents/'
            info = plistlib.loads(read(root + 'Info.plist'))
            check(info['CFBundleShortVersionString'] == desktop, 'app version')
            exe = root + 'MacOS/' + info['CFBundleExecutable']
            cpu = 0x100000c if platform.endswith('aarch64') else 0x1000007
            check(int.from_bytes(read(exe)[4:8], 'little') == cpu, 'Mach-O CPU')
            for name in [exe, tools + 'adb']:
                check((archive.getinfo(name).external_attr >> 16) & 0o111, name)
        else:
            data = read('Nrfr Next.exe')
            offset = int.from_bytes(data[60:64], 'little')
            check(data[offset:offset+6] == b'PE\0\0\x64\x86', 'PE x64')
            for dll in ['AdbWinApi.dll', 'AdbWinUsbApi.dll']:
                check(read(tools + dll), dll)


def main(release, folder, notes):
    root = Path(folder)
    gradle = Path('app/build.gradle.kts').read_text(encoding='utf8')
    android = re.search(r'versionName\s*=\s*"([^"]+)"', gradle)[1]
    code = int(re.search(r'versionCode\s*=\s*(\d+)', gradle)[1])
    desktop = json.loads(Path('desktop-next/package.json').read_text())['version']
    check(version(desktop) <= version(android) == version(release), 'Match the Android release version')
    name = f'Nrfr-Next-Android-{android}.apk'
    apk = (root / name).read_bytes()
    files = {name: digest(apk)}
    for platform in ['windows-x86_64', 'linux-x86_64', 'macos-aarch64', 'macos-x86_64']:
        ext = 'tar.gz' if platform.startswith('linux') else 'zip'
        name = f'Nrfr-Next-Desktop-{desktop}-{platform}.{ext}'
        verify_archive(root / name, platform, apk, desktop)
        files[name] = digest((root / name).read_bytes())
    manifest = dict(release=release, android=android, versionCode=code, desktop=desktop,
                    bundledAndroid=android, files=files)
    raw = json.dumps(manifest, separators=(',', ':'))
    body = Path(notes).read_text(encoding='utf8').strip()
    check(body and '<!-- nrfr-manifest ' not in body, 'Use the original notes')
    (root / 'release-manifest.json').write_bytes(raw.encode())
    (root / 'release-body.md').write_bytes((body + '\n\n<!-- nrfr-manifest ' + raw + ' -->\n').encode())
    files = {**files, 'release-manifest.json': digest(raw.encode())}
    (root / 'SHA256SUMS.txt').write_bytes(''.join(f'{h}  {p}\n' for p,h in files.items()).encode())


if __name__ == '__main__':
    main(*sys.argv[1:])
