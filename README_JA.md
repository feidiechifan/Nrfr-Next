<p align="center">
  <a href="README.md">简体中文</a> | <a href="README_EN.md">English</a> | <a href="README_JA.md">日本語</a>
</p>

<p align="center">
  <a href="https://github.com/feidiechifan/Nrfr-Next"><img src="app/src/main/res/drawable-nodpi/next_art.png" width="200" alt="Nrfr Next"></a>
</p>

<h1 align="center">Nrfr Next</h1>
<p align="center">Root と Shizuku に対応した Android 向け SIM 情報変更ツール</p>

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

<p align="center"><a href="https://github.com/feidiechifan/Nrfr-Next/releases">ダウンロード</a> | <a href="docs/USAGE.md#日本語">使い方</a> | <a href="https://github.com/feidiechifan/Nrfr-Next/issues">不具合の報告</a> | <a href="https://github.com/feidiechifan/Nrfr-Next/discussions">コミュニティ</a></p>

## Nrfr Next について

Nrfr Next は、[Nrfr](https://github.com/Ackites/Nrfr) をベースに開発した Android アプリです。Android システム上の SIM カードの国・地域や通信事業者情報を変更できます。

オリジナルの基本機能を引き継ぎ、Root 権限を直接使えるようにしました。画面デザインを一新し、よく使う設定を保存できるお気に入り機能も追加しました。デスクトップアシスタントは Rust と Tauri で作り直しました。

シンプルな使い心地を大切にしながら、一人ひとりの好みに合わせて使えるアプリを目指しています。

## 主な機能

- **Root と Shizuku** — Root 化済みの端末なら Shizuku をインストールせずに使えます。権限の取得方法はいつでも切り替えられます。
- **デュアル SIM** — 変更したい SIM を選び、スロットごとに設定を管理できます。
- **2 種類の UI** — 設定を引き継いだまま、Material 3 Expressive と Miuix を切り替えられます。
- **外観のカスタマイズ** — ライト、ダーク、AMOLED 向けの完全な黒から選べます。複数のテーマカラーに加え、Android 12 以降ではダイナミックカラーにも対応。アプリアイコン、カードの絵柄、ホーム画面の背景も個別に選べます。
- **お気に入り** — 国・地域と通信事業者の組み合わせを保存し、ワンタップで適用できます。固定や並べ替えも可能です。
- **4 言語に対応** — システムの言語に合わせるほか、簡体字中国語、繁体字中国語、英語、日本語から選べます。
- **新しいデスクトップアシスタント** — Rust、Tauri 2、React で開発。端末の検出、アプリのインストール、Shizuku の起動ができます。
- **更新の確認** — Android アプリとデスクトップアシスタントは、GitHub Releases でそれぞれの更新を確認します。初期設定ではコールドスタート時に一度だけ自動で確認し、更新があると赤い点だけでお知らせします。自動確認はオフにでき、手動確認や多言語のリリースノートにも対応しています。アシスタントからスマートフォンの Nrfr Next を直接更新することもできます。

## スクリーンショット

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

### Windows 版デスクトップアシスタント

ADB コマンドを入力せずに、Nrfr Next のインストールから Shizuku のインストール・起動まで、画面上で操作できます。

<p align="center"><img src="docs/images/windows.png" width="680" alt="Nrfr Next · Windows"></p>

## ダウンロードとインストール

[GitHub Releases](https://github.com/feidiechifan/Nrfr-Next/releases) からお使いの端末に合った最新版をダウンロードしてください。

| プラットフォーム | アーキテクチャ | 配布形式 |
| --- | --- | --- |
| Android | — | APK |
| Windows | x86_64 | ポータブル版 ZIP |
| Linux | x86_64 | tar.gz |
| macOS | Apple Silicon | ZIP (.app) |
| macOS | Intel | ZIP (.app) |

実際にダウンロードできるファイルは GitHub Releases でご確認ください。Linux 版と macOS 版は実環境での動作確認が十分ではないため、使用感や動作報告をお寄せいただけると助かります。

- **Root 化済みの端末** — Nrfr Next をインストールし、Root 権限を許可します。Shizuku は不要です。
- **Root 化していない端末** — Shizuku をインストールして起動し、Nrfr Next で Shizuku モードに切り替えて権限を許可します。
- **デスクトップアシスタント** — ダウンロードしたファイルを展開し、USB デバッグを有効にした端末を PC に接続します。端末側でデバッグを許可すると、画面上でアプリのインストールや Shizuku の起動ができます。

[詳しい使い方](docs/USAGE.md#日本語)

## システムの互換性

Android 8.0 はインストール可能な最低バージョンです。実際の動作は Android のバージョンやメーカー独自の ROM によって異なります。以下の表は、実機およびエミュレーターでの互換性テスト結果をまとめたものです。

| システム | Root | ADB で起動した Shizuku |
| --- | --- | --- |
| Android 8–14 | SIM 情報の読み書きは未確認 | SIM 情報の読み書きは未確認 |
| Android 15 | OnePlus（ColorOS 15）の実機で SIM 2 枚の読み取り、変更、再起動後の保持、復元を確認 | エミュレーターで読み書きを確認 |
| Android 16 | エミュレーターで書き込みを確認。実機は未確認 | エミュレーターで書き込みを確認。実機は未確認 |
| Android 17 | エミュレーターで書き込みと復元を確認。実機は未確認 | エミュレーターでは読み取りのみ。実機は未確認 |

**既知の問題** — Android 17 のエミュレーターでは、ADB で起動した Shizuku から SIM 情報を変更できませんでした。Root モードと、Root 権限で起動した Shizuku では、変更と復元の両方を確認しています。

変更するのは Android 上の SIM 関連設定です。物理 SIM の内容や実際の接続先のモバイルネットワークは変わりません。

## ご協力のお願い · Help Wanted

Nrfr Next は個人で開発・管理しているオープンソースプロジェクトです。手元の端末やテスト環境には限りがあり、まだ十分に動作を確認できていない機種や OS があります。

特に次のような情報をお寄せいただけると助かります。

- Android 16 の実機での動作確認結果
- Android 17 の非 Root 環境で、ADB から起動した Shizuku を使って SIM 情報を変更する方法
- メーカーや OS のバージョンによる動作の違い
- Linux 版・macOS 版デスクトップアシスタントの使用感

お手元の端末での動作報告やテスト結果、具体的な解決策は [Issues](https://github.com/feidiechifan/Nrfr-Next/issues) にお寄せください。[プルリクエスト](https://github.com/feidiechifan/Nrfr-Next/pulls)でのコードのご提供も歓迎します。まだ試していないアイデアや技術的な話題は、ぜひ [Discussions](https://github.com/feidiechifan/Nrfr-Next/discussions) で一緒に考えましょう。

[Discussions](https://github.com/feidiechifan/Nrfr-Next/discussions) では、雑談や使い方の共有、新機能のアイデア、ネフィの二次創作も歓迎しています。

いただいたご提案やコードを採用した場合は、ご本人の同意を得たうえで謝辞にお名前を掲載します。

Nrfr Next をより良くするために力を貸してくださる皆さんに、心から感謝します。

## ネフィについて

<p align="center"><img src="docs/images/nefi.png" width="360" alt="Nefi · ネフィ"></p>
<p align="center"><strong>Nefi · ネフィ</strong><br>Nrfr Next 公式看板娘</p>

ネフィは Nrfr Next の公式看板娘です。プロジェクトのメンテナーが企画・デザインを担当し、生成 AI を活用してイラストを制作しました。

イラストをコレクションしたり、スタンプとして使ったりしてお楽しみください。遊び心のある二次創作も大歓迎です！

[イラストの利用条件](ASSET-LICENSE.md)

## 謝辞 · Acknowledgements

以下のオープンソースプロジェクトと開発者の皆さんに感謝します。

- [Nrfr](https://github.com/Ackites/Nrfr) — Nrfr Next のベースとなったプロジェクト。
- [Shizuku](https://github.com/RikkaApps/Shizuku) — Android アプリに権限を提供するサービス。
- [ADB (Android Debug Bridge)](https://developer.android.com/tools/adb) — Android 端末の接続・デバッグ用ツール。
- [Android Open Source Project](https://source.android.com/) — Android の基盤となるオープンソースプロジェクト。
- [Tauri](https://tauri.app/) — デスクトップアプリの開発フレームワーク。
- [React](https://react.dev/) — デスクトップ版の UI ライブラリ。

フィードバックやテスト、技術的なサポートをお寄せくださった皆さんにも感謝します。今後、コミュニティから採用したご提案についても、こちらでご紹介します。

## ライセンス

Nrfr Next のソースコードには Apache License 2.0 が適用されます。原作は [Ackites](https://github.com/Ackites/Nrfr) による Nrfr です。Copyright 2024 Antkites。[原作者の表記と変更点](NOTICE)もご覧ください。

[ライセンス](LICENSE) · [サードパーティに関する表記](desktop-next/THIRD-PARTY.md) · [イラストの利用条件](ASSET-LICENSE.md) · [ビルド手順](docs/BUILD.md#日本語)

---

<p align="center"><em>Made with curiosity and a little bit of love.</em></p>
