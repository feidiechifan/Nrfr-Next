# Nrfr Next 桌面助手 2.0.1

本地衍生版本。新版使用 Rust、Tauri 2、React 和 TypeScript。统一发布时按组件实际版本检查更新，本包配套 Android 2.0.1。

## 使用

解压整个目录并保留 resources 和 platform-tools。Windows 需要 WebView2。Windows x64 便携包已包含本机官方 Platform-Tools 37.0.0 的 ADB 运行文件，首次启动不下载。优先使用 platform-tools/windows，保留原来的 platform-tools、ANDROID_HOME、ANDROID_SDK_ROOT、PATH 和常见 SDK 路径。macOS 和 Linux 发行包各自包含对应平台的 ADB。请只从可信目录运行。

启动后订阅本机 ADB Server 的 host:track-devices-l。仅一台在线设备时自动识别，多设备可选择。断开会清除状态，重新连接自动检查。手动刷新仍然可用。遇到已有协议不兼容的 Server 时，程序不会主动终止它。

打开 USB 调试并在设备上允许调试，核对自动显示的设备序列号。安装或更新 Next 后，Root 用户可以直接打开应用。可选安装并启动 Shizuku，随后在手机上切换到 Shizuku 并授权。已有运行进程不会被强制重启。关闭窗口不会停止共享 ADB。

助手在后台检查统一发行清单，自身有更新时仅显示红点。首次安装使用内置 APK。手机已安装 Next 且发现更新时，可继续打开或主动下载新版。助手校验 SHA-256、包名、签名及版本代码，保留应用数据覆盖安装。网络失败不影响离线操作。

安装过程中原按钮会变为“取消安装”。操作只中止本次请求，不能回滚 Android 已提交的安装。如果手机已确认，请刷新核对；若设备无反馈则可主动取消，安装命令超时为 120 秒。

配套 [Shizuku 13.6.0](https://github.com/RikkaApps/Shizuku/releases/tag/v13.6.0) 使用包内启动器。助手离线验证已安装的官方签名，先打开管理器再启动服务，并结合进程与管理器通信记录确认状态。日志不可用或记录过期时需在手机上确认。启动服务不保证系统允许修改运营商设置。

## 本地构建

在当前目录运行。先用同一工作区的 Gradle 构建 Android Release 并完成签名，保留 app/build/outputs/apk/release/output-metadata.json。准备对应的签名 APK 和配套 Shizuku。使用 Node 22+、Rust stable 及当前系统的 Tauri 2 构建依赖。

```sh
npm ci
node prepare.mjs /path/to/signed-next.apk /path/to/shizuku.apk
# 使用当前主机对应的官方 Platform-Tools 37.0.0
node stage-adb.mjs /path/to/android-sdk/platform-tools
npm run tauri -- icon ../app/src/main/res/drawable-nodpi/next_art.png
cargo tree --locked --manifest-path src-tauri/Cargo.toml --edges normal
node licenses.mjs
npm run build
cd src-tauri
cargo test --locked --release
cargo build --locked --release
```

便携版需要 target/release 内的可执行文件及同级 resources 和 platform-tools 文件夹。也可在 desktop-next 目录运行 npm run tauri -- build 使用平台打包器。Windows x64 仅验证了便携版。Linux、macOS 的原生依赖、安装包、权限、运行结果和签名均待各自系统测试。

构建时读取 Android 元数据以比较 versionCode，生成目标 APK 的摘要。更新 Shizuku 时需同步核对 prepare.mjs 和 adb.rs 中的摘要、版本号、启动流程及界面提示。APK、派生图片、密钥和构建目录均不提交。保留上游 Apache 2.0 许可证和作者信息。