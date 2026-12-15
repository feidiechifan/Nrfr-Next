# Android Debug Bridge

Unmodified host ADB components (Windows, Linux or macOS) from Google Android SDK Platform-Tools 37.0.0 (build 14910828). Copyright The Android Open Source Project and respective contributors. See NOTICE.txt for Apache 2.0 and third-party notices. source.properties and SHA256SUMS identify the local input files.

- https://developer.android.com/tools/releases/platform-tools
- https://developer.android.com/studio/terms (sections 3.4 and 3.5)
- https://android.googlesource.com/platform/packages/modules/adb/+/refs/heads/main/Android.bp
- https://android.googlesource.com/platform/development/+/3d6df7c6248470ced971787a888c60d9c0014b19/host/windows/Android.bp

Only the host adb binary and, on Windows, AdbWinApi.dll and AdbWinUsbApi.dll are included from the SDK runtime. The SDK as a whole is not licensed here. Original archives are available under https://dl.google.com/android/repository/ as platform-tools_r37.0.0-win.zip, platform-tools_r37.0.0-linux.zip and platform-tools_r37.0.0-darwin.zip. See SHA256SUMS for shipped files.

AOSP marks the ADB module and the Windows USB prebuilts as Apache-2.0. Preserve LICENSE and the original platform NOTICE.txt. The aggregate NOTICE also covers tools not shipped here. Review linked components separately, including [libusb](https://github.com/libusb/libusb/blob/master/COPYING) under LGPL-2.1. Do not publicly distribute until applicable corresponding sources and relinking materials have been verified for each build. No Google endorsement is implied.

All three host adb binaries show libusb implementation markers without an imported shared libusb. Treat them as statically linked pending exact build provenance. See libusb-LGPL-2.1.txt and the distribution gate in THIRD-PARTY.md. Do not infer compliance from NOTICE.txt alone.
