# 源码构建 · Building from source · ビルド手順

[简体中文](#简体中文) | [English](#english) | [日本語](#日本語)

## 简体中文

### Android

使用 JDK 21 和独立安装的 Gradle 8.9。为编译隐藏 API，在独立 SDK 34 副本的 `platforms/android-34` 中准备[扩展 android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34)，用未跟踪的 `local.properties` 指向该 SDK。`gradle assembleDebug testDebugUnitTest` 构建测试版并运行单元测试。`gradle assembleRelease` 生成未签名 APK，请使用自己的密钥签名。

### 桌面助手

请先准备已签名的 Android APK，并保留同次构建生成的输出元数据。其余依赖和命令见[桌面构建说明](../desktop-next/README.md)。

### 统一发布

创建以源码提交为目标的 `vX.Y.Z` 草稿，上传本地签名 APK。仅更新桌面端时，复用上次正式 APK 原件及其文件名和哈希。Android 更新时递增 versionCode，并同步更新桌面端。只有发生变化的组件才使用本次发行版本。

手动运行 Native desktop candidates，输入草稿数字 ID 和本地 APK SHA-256。仅验证与收集任务使用写权限读取草稿和附加已验证文件，不上传签名材料。收集四个 candidate 产物到 APK 所在目录。若两端均未变化，跳过构建并复用上一版全部五个文件。核对复用文件的原始哈希。在下方命令中替换版本、目录及说明文件。将生成的 release-body.md 全文填入草稿，保留隐藏清单，确认草稿中五个发行文件及两个校验文件齐全，核对提交和哈希后手动发布。

`python scripts/release.py X.Y.Z DIRECTORY NOTES.md` → `release-manifest.json`, `SHA256SUMS.txt`, `release-body.md`

## English

### Android

Install JDK 21 and Gradle 8.9 separately. For hidden APIs, use the [extended android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34) in `platforms/android-34` in a dedicated SDK 34 copy. Point an untracked `local.properties` at that SDK. Run `gradle assembleDebug testDebugUnitTest` for a debug build and unit tests. Sign the unsigned APK from `gradle assembleRelease` with your own key.

### Desktop assistant

Keep the signed Android APK and the output metadata from the same build. For prerequisites and commands, see [Desktop build instructions](../desktop-next/README.md).

### Unified releases

Target the source commit with a `vX.Y.Z` draft and attach the locally signed APK. For desktop-only changes, reuse the previous APK byte for byte under its original name. Android changes require a higher versionCode and a desktop rebuild. Only changed components take the new release version.

Dispatch Native desktop candidates with the numeric draft ID and local APK SHA-256. Only verification and collection need write access to read the draft and attach verified files. Never upload signing credentials. Collect the four candidates beside the APK. If neither component changed, skip CI and reuse all five files. Verify reused hashes against the previous release. Substitute the version, directory and notes below. Use the full generated release-body.md including its hidden manifest. Confirm the five binaries, JSON and checksum list are attached, check the commit and digests, then publish manually.

`python scripts/release.py X.Y.Z DIRECTORY NOTES.md` → `release-manifest.json`, `SHA256SUMS.txt`, `release-body.md`

## 日本語

### Android

JDK 21 と Gradle 8.9 を別途インストールします。非公開 API のコンパイルには専用の SDK 34 のコピーを用意し、`platforms/android-34` に[拡張版 android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34) を配置します。Git 管理外の `local.properties` にその SDK を指定してください。`gradle assembleDebug testDebugUnitTest` でデバッグ版のビルドと単体テストを実行できます。`gradle assembleRelease` で生成した未署名 APK にはご自身の鍵で署名してください。

### デスクトップアシスタント

署名済みの Android APK と、同じビルドで生成された出力メタデータを用意します。必要なツールとコマンドは[デスクトップ版のビルド手順](../desktop-next/README.md)をご覧ください。

### 共通リリース

対象コミットを指定して `vX.Y.Z` の下書きを作成し、ローカルで署名した APK を添付します。デスクトップ版のみの更新では前回の APK を同じ名前で再利用します。Android 版の更新時は versionCode を増やし、デスクトップ版も再ビルドします。更新するコンポーネントにだけ新しいバージョンを付けます。

下書きの数値 ID と APK の SHA-256 を指定して Native desktop candidates を手動実行します。下書きの読み取りと検証済みファイルの添付に限り、検証・収集ジョブで書き込み権限を使います。署名鍵やパスワードはアップロードしません。4 つの成果物を APK と同じディレクトリに置きます。両方とも変更がなければ CI を省略し、前回の 5 ファイルを再利用します。再利用時は前回のハッシュと照合してください。以下の引数を置き換え、生成した release-body.md を非表示のマニフェストごと本文に使います。5 ファイルと JSON、チェックサム一覧が添付されていることを確認し、コミットとハッシュを確認して手動で公開します。

`python scripts/release.py X.Y.Z DIRECTORY NOTES.md` → `release-manifest.json`, `SHA256SUMS.txt`, `release-body.md`
