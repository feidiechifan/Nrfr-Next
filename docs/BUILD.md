# 源码构建 · Building from source · ビルド手順

[简体中文](#简体中文) | [English](#english) | [日本語](#日本語)

## 简体中文

### Android

使用 JDK 21 和独立安装的 Gradle 8.9。为编译隐藏 API，在独立 SDK 34 副本的 `platforms/android-34` 中准备[扩展 android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34)，用未跟踪的 `local.properties` 指向该 SDK。`gradle assembleDebug testDebugUnitTest` 构建测试版并运行单元测试。`gradle assembleRelease` 生成未签名 APK，请使用自己的密钥签名。

### 桌面助手

请先准备已签名的 Android APK，并保留同次构建生成的输出元数据。其余依赖和命令见[桌面构建说明](../desktop-next/README.md)。

### 统一发布

发行号跟随 Android，递增 versionCode。仅替换内置 APK 时重新打包，保留 Desktop 版本号。助手自身有改动时才更新其版本号。公共 Nefi 图片放在最前面，在每个语言标题（`## 简体中文`、`## English`、`## 日本語`）下分别使用 `### Android` 和 `### Desktop`。以源码提交为目标创建标签为 `vX.Y.Z`、标题为 `Nrfr Next X.Y.Z` 的草稿，上传本地签名 APK。

手动运行 Native desktop candidates，输入草稿数字 ID 和本地 APK SHA-256。仅验证与收集任务使用写权限读取草稿和附加已验证文件，不上传签名材料。收集四个 candidate 产物到 APK 所在目录。在下方命令中替换版本、目录及说明文件。将生成的 release-body.md 全文填入草稿，保留隐藏清单，确认草稿中五个发行文件及两个校验文件齐全，核对提交和哈希后手动发布。

`python scripts/release.py X.Y.Z DIRECTORY NOTES.md` → `release-manifest.json`, `SHA256SUMS.txt`, `release-body.md`

## English

### Android

Install JDK 21 and Gradle 8.9 separately. For hidden APIs, use the [extended android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34) in `platforms/android-34` in a dedicated SDK 34 copy. Point an untracked `local.properties` at that SDK. Run `gradle assembleDebug testDebugUnitTest` for a debug build and unit tests. Sign the unsigned APK from `gradle assembleRelease` with your own key.

### Desktop assistant

Keep the signed Android APK and the output metadata from the same build. For prerequisites and commands, see [Desktop build instructions](../desktop-next/README.md).

### Unified releases

Use the Android version for the release and increment versionCode. Rebuild the assistant with the new APK, but only bump Desktop when the assistant itself changes. Put the shared Nefi image first, then use `### Android` and `### Desktop` under each language heading (`## 简体中文`, `## English`, `## 日本語`). Target the source commit with a `vX.Y.Z` draft titled `Nrfr Next X.Y.Z` and attach the locally signed APK.

Dispatch Native desktop candidates with the numeric draft ID and local APK SHA-256. Only verification and collection need write access to read the draft and attach verified files. Never upload signing credentials. Collect the four candidates beside the APK. Substitute the version, directory and notes below. Use the full generated release-body.md including its hidden manifest. Confirm the five binaries, JSON and checksum list are attached, check the commit and digests, then publish manually.

`python scripts/release.py X.Y.Z DIRECTORY NOTES.md` → `release-manifest.json`, `SHA256SUMS.txt`, `release-body.md`

## 日本語

### Android

JDK 21 と Gradle 8.9 を別途インストールします。非公開 API のコンパイルには専用の SDK 34 のコピーを用意し、`platforms/android-34` に[拡張版 android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34) を配置します。Git 管理外の `local.properties` にその SDK を指定してください。`gradle assembleDebug testDebugUnitTest` でデバッグ版のビルドと単体テストを実行できます。`gradle assembleRelease` で生成した未署名 APK にはご自身の鍵で署名してください。

### デスクトップアシスタント

署名済みの Android APK と、同じビルドで生成された出力メタデータを用意します。必要なツールとコマンドは[デスクトップ版のビルド手順](../desktop-next/README.md)をご覧ください。

### 共通リリース

リリース番号には Android 版のバージョンを使い、versionCode を増やします。同梱 APK の差し替えだけなら、Desktop のバージョンを据え置いて再ビルドします。アシスタント自体を変更した場合のみバージョンを上げます。共通の Nefi 画像を冒頭に置き、各言語の見出し（`## 简体中文`、`## English`、`## 日本語`）の下に `### Android` と `### Desktop` を設けます。対象コミットを指定し、タグ `vX.Y.Z`、タイトル `Nrfr Next X.Y.Z` で下書きを作成し、ローカルで署名した APK を添付します。

下書きの数値 ID と APK の SHA-256 を指定して Native desktop candidates を手動実行します。下書きの読み取りと検証済みファイルの添付に限り、検証・収集ジョブで書き込み権限を使います。署名鍵やパスワードはアップロードしません。4 つの成果物を APK と同じディレクトリに置きます。以下の引数を置き換え、生成した release-body.md を非表示のマニフェストごと本文に使います。5 ファイルと JSON、チェックサム一覧が添付されていることを確認し、コミットとハッシュを確認して手動で公開します。

`python scripts/release.py X.Y.Z DIRECTORY NOTES.md` → `release-manifest.json`, `SHA256SUMS.txt`, `release-body.md`
