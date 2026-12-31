<p align="center">
  <a href="README.md">简体中文</a> | <a href="README_EN.md">English</a> | <a href="README_JA.md">日本語</a>
</p>
<p align="center">
  <a href="https://github.com/feidiechifan/Nrfr-Next"><img src="app/src/main/res/drawable-nodpi/next_art.png" width="200" alt="Nrfr Next"></a>
</p>
<h1 align="center">Nrfr Next</h1>
<p align="center">一款支持 Root 和 Shizuku 的 Android SIM 信息修改工具</p>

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

<p align="center"><a href="https://github.com/feidiechifan/Nrfr-Next/releases">软件下载</a> | <a href="docs/USAGE.md#简体中文">使用说明</a> | <a href="https://github.com/feidiechifan/Nrfr-Next/issues">问题反馈</a> | <a href="https://github.com/feidiechifan/Nrfr-Next/discussions">社区讨论</a></p>

## 关于 Nrfr Next

Nrfr Next 是基于 [Nrfr](https://github.com/Ackites/Nrfr) 二次开发的 Android SIM 信息修改工具，可用于修改系统中的 SIM 卡国家或地区及运营商信息。

在保留原版核心功能的基础上，Nrfr Next 增加了原生 Root 支持、全新的界面设计、常用配置管理，并使用 Rust 和 Tauri 重新开发了桌面助手。

我们希望在保留软件简单易用的同时，提供更加自由、个性化的使用体验。

## 功能特性

- **Root / Shizuku 双授权模式**　已 Root 的设备无需额外安装 Shizuku，也可随时切换授权方式。
- **双 SIM 卡支持**　自由选择需要修改的 SIM 卡，独立管理不同卡槽的配置。
- **双 UI 风格**　在 Material 3 Expressive 与 Miuix 之间自由切换，两种风格共用同一份配置。
- **个性化外观**　支持浅色、深色、AMOLED 纯黑、多种主题色和 Android 12 及以上的动态取色。应用图标、配置卡图案和首页背景均可单独设置。
- **常用配置**　收藏常用的国家或地区与运营商组合，支持置顶、排序和一键应用。
- **多语言支持**　支持简体中文、繁體中文、English、日本語，可跟随系统或手动切换。
- **全新桌面助手**　基于 Rust、Tauri 2 和 React 开发，支持设备检测、应用安装及 Shizuku 激活。
- **版本更新检测**　Android 应用与桌面助手通过 GitHub Releases 独立检查各自的版本更新，默认每次冷启动时自动检查一次，仅用红点提示。支持关闭自动检查、手动检查及多语言更新公告，桌面助手还可直接更新手机上的 Nrfr Next。

## 界面展示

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

### Windows 桌面助手

全新开发的桌面助手，帮助你快速安装 Nrfr Next、安装及激活 Shizuku，无需手动输入 ADB 命令。

<p align="center"><img src="docs/images/windows.png" width="680" alt="Nrfr Next · Windows"></p>

## 下载与安装

请前往 [GitHub Releases](https://github.com/feidiechifan/Nrfr-Next/releases) 下载适用于你的设备的最新版本。

| 平台 | 架构 | 发行形式 |
| --- | --- | --- |
| Android | — | APK |
| Windows | x86_64 | ZIP 便携版 |
| Linux | x86_64 | tar.gz |
| macOS | Apple Silicon | ZIP (.app) |
| macOS | Intel | ZIP (.app) |

实际可下载的安装包以 GitHub Releases 为准。Linux 和 macOS 版本目前缺少充分的实际使用测试，欢迎提供反馈。

- **Root 设备**　安装 Nrfr Next，授予 Root 权限即可使用，无需安装 Shizuku。
- **非 Root 设备**　安装并启动 Shizuku，在 Nrfr Next 中切换至 Shizuku 模式并完成授权。
- **桌面助手**　下载并解压桌面助手，开启手机 USB 调试并连接电脑，在手机上允许调试后即可通过图形界面安装应用及激活 Shizuku。

[查看详细使用说明](docs/USAGE.md#简体中文)

## 系统兼容性

Android 8.0 为最低安装版本，实际功能取决于系统版本及厂商 ROM。下表汇总历次兼容性测试结果，涵盖真机及模拟器环境。

| 系统版本 | Root | ADB 启动 Shizuku |
| --- | --- | --- |
| Android 8–14 | SIM 读写待验证 | SIM 读写待验证 |
| Android 15 | 一加 ColorOS 15 真机验证过双卡读取、修改、重启保留及还原 | 模拟器已验证读写 |
| Android 16 | 模拟器已验证写入，真机待测 | 模拟器已验证写入，真机待测 |
| Android 17 | 模拟器已验证写入和还原，真机待测 | 模拟器仅读取，真机待测 |

**已知问题**　在现有 Android 17 模拟器测试中，通过 ADB 启动的 Shizuku 暂时无法修改 SIM 信息。Root 模式及通过 Root 启动的 Shizuku 均可写入和还原。

本软件修改的是 Android 系统中的 SIM 相关配置，不会修改实体 SIM 卡，也不会改变实际接入的移动网络。

## 社区协助 · Help Wanted

Nrfr Next 是一个由个人维护的开源项目。受限于开发设备及测试环境，目前仍有部分系统和设备缺少充分的兼容性验证。

我们目前特别需要以下方面的帮助：

- Android 16 的真实设备兼容性测试数据。
- Android 17 在非 Root（ADB 启动 Shizuku）环境下修改 SIM 信息的可行方案。
- 不同手机厂商及系统版本的兼容性反馈。
- Linux 和 macOS 桌面助手的实际使用反馈。

如果你拥有相关设备、测试结果或技术解决方案，欢迎通过 [Issues](https://github.com/feidiechifan/Nrfr-Next/issues) 提供反馈，也欢迎通过 [Pull Requests](https://github.com/feidiechifan/Nrfr-Next/pulls) 贡献代码。如果你有尚未验证的想法，或者希望交流相关技术，也欢迎在 [Discussions](https://github.com/feidiechifan/Nrfr-Next/discussions) 中参与讨论。

[Discussions](https://github.com/feidiechifan/Nrfr-Next/discussions) 同样欢迎日常交流、使用心得、功能构想以及 Nefi 的二次创作。

对于被项目采纳的有效贡献，我们将在征得贡献者同意后，将其列入项目致谢名单。

感谢每一位愿意帮助 Nrfr Next 变得更好的人。

## 关于 Nefi

<p align="center"><img src="docs/images/nefi.png" width="360" alt="Nefi · ネフィ"></p>
<p align="center"><strong>Nefi · ネフィ</strong><br>Nrfr Next 官方看板娘</p>

Nefi 是专属于 Nrfr Next 的官方看板娘，由项目维护者设计、策划，并借助生成式 AI 完成美术创作。

欢迎收藏她的插画、使用表情包，也欢迎有趣的二次创作！

[美术素材使用声明](ASSET-LICENSE.md)

## 致谢 · Acknowledgements

感谢以下开源项目及其开发者：

- [Nrfr](https://github.com/Ackites/Nrfr) — Nrfr Next 的原始项目。
- [Shizuku](https://github.com/RikkaApps/Shizuku) — Android 权限服务。
- [ADB (Android Debug Bridge)](https://developer.android.com/tools/adb) — Android 设备连接与调试工具。
- [Android Open Source Project](https://source.android.com/) — Android 开源项目。
- [Tauri](https://tauri.app/) — 桌面应用开发框架。
- [React](https://react.dev/) — 桌面端 UI 框架。

同时感谢所有为 Nrfr Next 提供反馈、测试及技术帮助的朋友。未来被项目采纳的社区贡献也将在此处致谢。

## 许可证

Nrfr Next 源码采用 Apache License 2.0 开源许可证。原项目由 [Ackites](https://github.com/Ackites/Nrfr) 开发，Copyright 2024 Antkites。详见[原作者署名及变更说明](NOTICE)。

[开源许可证](LICENSE) · [第三方声明](desktop-next/THIRD-PARTY.md) · [美术素材使用声明](ASSET-LICENSE.md) · [源码构建说明](docs/BUILD.md#简体中文)

---

<p align="center"><em>Made with curiosity and a little bit of love.</em></p>
