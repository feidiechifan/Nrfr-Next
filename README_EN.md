<p align="center">
  <a href="README.md">简体中文</a> | <a href="README_EN.md">English</a> | <a href="README_JA.md">日本語</a>
</p>

<p align="center">
  <a href="https://github.com/feidiechifan/Nrfr-Next"><img src="app/src/main/res/drawable-nodpi/next_art.png" width="200" alt="Nrfr Next"></a>
</p>

<h1 align="center">Nrfr Next</h1>
<p align="center">Edit Android SIM information with root access or Shizuku</p>

<p align="center">
  <a href="https://github.com/feidiechifan/Nrfr-Next/releases"><img src="https://img.shields.io/github/v/release/feidiechifan/Nrfr-Next?style=flat&amp;label=Release&amp;color=365875" alt="Release"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-087F78?style=flat" alt="Android 8.0+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-526878?style=flat" alt="Apache 2.0"></a>
</p>

<p align="center">
  <a href="https://kotlinlang.org/"><img src="https://img.shields.io/badge/Kotlin-7F52FF?style=flat&amp;logo=kotlin&amp;logoColor=white" alt="Kotlin"></a>
  <a href="https://www.rust-lang.org/"><img src="https://img.shields.io/badge/Rust-CE422B?style=flat&amp;logo=rust&amp;logoColor=white" alt="Rust"></a>
  <a href="https://v2.tauri.app/"><img src="https://img.shields.io/badge/Tauri%202-24C8DB?style=flat&amp;logo=tauri&amp;logoColor=172333" alt="Tauri 2"></a>
  <a href="https://react.dev/"><img src="https://img.shields.io/badge/React-20232A?style=flat&amp;logo=react&amp;logoColor=61DAFB" alt="React"></a>
</p>

<p align="center"><a href="https://github.com/feidiechifan/Nrfr-Next/releases">Downloads</a> | <a href="docs/USAGE.md#english">User guide</a> | <a href="https://github.com/feidiechifan/Nrfr-Next/issues">Report an issue</a> | <a href="https://github.com/feidiechifan/Nrfr-Next/discussions">Discussions</a></p>

## About Nrfr Next

Nrfr Next builds on [Nrfr](https://github.com/Ackites/Nrfr) to let you change the country or region and carrier name Android reports for a SIM.

I kept the original features and added native root support, two new interface styles and a way to save your favorite configurations. I also rebuilt the desktop assistant with Rust and Tauri.

My goal is to keep the app simple while giving you more control over how it looks and works.

## Features

- **Root or Shizuku** — Use root directly without installing Shizuku, or switch between the two whenever you like.
- **Dual SIM** — Choose which SIM to edit and manage each slot’s settings separately.
- **Two interface styles** — Switch between Material 3 Expressive and Miuix without losing your settings.
- **Personalization** — Choose light, dark or pure black for AMOLED displays. Pick an accent color or use dynamic colors on Android 12 and later. Set the app icon, card artwork and home screen background independently.
- **Favorites** — Save country or region and carrier combinations, pin or reorder them, and apply one with a tap.
- **Four languages** — Follow your system language or choose Simplified Chinese, Traditional Chinese, English or Japanese.
- **New desktop assistant** — Built with Rust, Tauri 2 and React, it detects devices, installs apps and starts Shizuku.
- **Update checks** — The Android app and desktop assistant each check GitHub Releases for their own updates. By default, each checks once per cold start and shows only a red dot when an update is available. You can turn off automatic checks, check manually and read release notes in multiple languages. The assistant can also update Nrfr Next directly on your phone.

## Screenshots

<table align="center">
  <tr>
    <td width="50%" align="center"><img src="docs/images/material-light.png" width="320" alt="Material 3 Expressive"></td>
    <td width="50%" align="center"><img src="docs/images/miuix-dark.png" width="320" alt="Miuix"></td>
  </tr>
  <tr>
    <td align="center">Material 3 Expressive</td>
    <td align="center">Miuix</td>
  </tr>
</table>

### Windows desktop assistant

Install Nrfr Next and set up Shizuku from a single window, without typing ADB commands.

<p align="center"><img src="docs/images/windows.png" width="680" alt="Nrfr Next · Windows"></p>

## Download and installation

Download the latest version for your device from [GitHub Releases](https://github.com/feidiechifan/Nrfr-Next/releases).

| Platform | Architecture | Package |
| --- | --- | --- |
| Android | — | APK |
| Windows | x86_64 | Portable ZIP |
| Linux | x86_64 | tar.gz |
| macOS | Apple Silicon | ZIP (.app) |
| macOS | Intel | ZIP (.app) |

Check GitHub Releases for the packages currently available. Linux and macOS still need more real-world testing. Feedback on either platform is welcome.

- **Rooted phone** — Install Nrfr Next and grant it root access. Shizuku is optional.
- **Phone without root** — Install and start Shizuku, switch to Shizuku in Nrfr Next and approve the permission request.
- **Desktop assistant** — Extract the archive, enable USB debugging and connect your phone to your computer. Authorize the computer on your phone, then use the assistant to install the apps and start Shizuku.

[Read the user guide](docs/USAGE.md#english)

## Compatibility

Android 8.0 is the minimum supported installation version. Actual functionality depends on the Android version and manufacturer ROM. The table below summarizes compatibility testing across physical devices and emulators.

| Android version | Root | Shizuku started via ADB |
| --- | --- | --- |
| Android 8–14 | SIM reads and writes unverified | SIM reads and writes unverified |
| Android 15 | OnePlus with ColorOS 15 — read both SIMs, applied changes, confirmed they survived a reboot and restored defaults | Reads and writes verified on an emulator |
| Android 16 | Writes verified on an emulator, hardware testing pending | Writes verified on an emulator, hardware testing pending |
| Android 17 | Writes and restores verified on an emulator, hardware testing pending | Read-only on an emulator, hardware testing pending |

**Known issue** — On the Android 17 emulator, Shizuku started via ADB could read SIM information but couldn’t change it. Both direct root access and Shizuku started with root supported applying and restoring settings.

Nrfr Next changes SIM settings in Android. It leaves the physical SIM and the mobile network you actually connect to unchanged.

## Help Wanted

I maintain Nrfr Next as a personal open source project. With a limited set of devices and test environments, I can’t check every combination of phone and operating system.

Here’s where your help would make the biggest difference:

- Test results from physical devices running Android 16.
- A way to change SIM information on Android 17 without root, using Shizuku started via ADB.
- Compatibility reports across phone manufacturers and OS versions.
- Firsthand feedback on the desktop assistant for Linux and macOS.

If you have a device to test, results to share or a concrete solution, please open an [issue](https://github.com/feidiechifan/Nrfr-Next/issues). Code contributions are welcome via [pull requests](https://github.com/feidiechifan/Nrfr-Next/pulls). For ideas you haven’t tried yet or technical questions you’d like to explore together, join us in [Discussions](https://github.com/feidiechifan/Nrfr-Next/discussions).

[Discussions](https://github.com/feidiechifan/Nrfr-Next/discussions) is also a place to chat, share tips, suggest features and post Nefi fan art.

If I use your contribution, I’ll ask your permission before adding your name to the acknowledgements.

Thank you to everyone who helps make Nrfr Next better.

## About Nefi

<p align="center"><img src="docs/images/nefi.png" width="360" alt="Nefi · ネフィ"></p>
<p align="center"><strong>Nefi · ネフィ</strong><br>Official mascot of Nrfr Next</p>

Nefi is the official mascot of Nrfr Next. The project maintainer created the concept and designed her, with generative AI helping bring the illustrations to life.

Feel free to save her illustrations, use them as reaction images and share your own fan art!

[Artwork terms](ASSET-LICENSE.md)

## Acknowledgements

Thanks to these open source projects and the people behind them:

- [Nrfr](https://github.com/Ackites/Nrfr) — The original project behind Nrfr Next.
- [Shizuku](https://github.com/RikkaApps/Shizuku) — A service that lets Android apps use elevated permissions.
- [ADB (Android Debug Bridge)](https://developer.android.com/tools/adb) — A tool for connecting to and debugging Android devices.
- [Android Open Source Project](https://source.android.com/) — The open source foundation of Android.
- [Tauri](https://tauri.app/) — The framework behind the desktop assistant.
- [React](https://react.dev/) — The library behind the desktop interface.

Thanks also to everyone who has shared feedback, tested the app or helped solve a technical problem. I’ll acknowledge community contributions here as I incorporate them into the project.

## License

The Nrfr Next source code is available under the Apache License 2.0. The original project was developed by [Ackites](https://github.com/Ackites/Nrfr), Copyright 2024 Antkites. See [attribution and changes](NOTICE).

[License](LICENSE) · [Third-party notices](desktop-next/THIRD-PARTY.md) · [Artwork terms](ASSET-LICENSE.md) · [Build instructions](docs/BUILD.md#english)

---

<p align="center"><em>Made with curiosity and a little bit of love.</em></p>
