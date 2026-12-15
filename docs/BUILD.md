# 源码构建 · Building from source · ビルド手順

[简体中文](#简体中文) | [English](#english) | [日本語](#日本語)

## 简体中文

### Android

使用 JDK 21 和独立安装的 Gradle 8.9。为编译隐藏 API，在独立 SDK 34 副本的 `platforms/android-34` 中准备[扩展 android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34)，用未跟踪的 `local.properties` 指向该 SDK。`gradle assembleDebug testDebugUnitTest` 构建测试版并运行单元测试。`gradle assembleRelease` 生成未签名 APK，请使用自己的密钥签名。

### 桌面助手

请先准备已签名的 Android APK，并保留同次构建生成的输出元数据。其余依赖和命令见[桌面构建说明](../desktop-next/README.md)。

## English

### Android

Install JDK 21 and Gradle 8.9 separately. For hidden APIs, use the [extended android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34) in `platforms/android-34` in a dedicated SDK 34 copy. Point an untracked `local.properties` at that SDK. Run `gradle assembleDebug testDebugUnitTest` for a debug build and unit tests. Sign the unsigned APK from `gradle assembleRelease` with your own key.

### Desktop assistant

Keep the signed Android APK and the output metadata from the same build. For prerequisites and commands, see [Desktop build instructions](../desktop-next/README.md).

## 日本語

### Android

JDK 21 と Gradle 8.9 を別途インストールします。非公開 API のコンパイルには専用の SDK 34 のコピーを用意し、`platforms/android-34` に[拡張版 android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34) を配置します。Git 管理外の `local.properties` にその SDK を指定してください。`gradle assembleDebug testDebugUnitTest` でデバッグ版のビルドと単体テストを実行できます。`gradle assembleRelease` で生成した未署名 APK にはご自身の鍵で署名してください。

### デスクトップアシスタント

署名済みの Android APK と、同じビルドで生成された出力メタデータを用意します。必要なツールとコマンドは[デスクトップ版のビルド手順](../desktop-next/README.md)をご覧ください。
