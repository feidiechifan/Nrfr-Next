# 使用说明 · User guide · 使い方

[简体中文](#简体中文) | [English](#english) | [日本語](#日本語)

## 简体中文

### 授权与修改配置

1. **选择授权方式。** 默认使用 Root。在管理器中允许 `su` 即可，无需安装 Shizuku。启动和返回前台时会实际读卡验证权限，管理器可能弹窗。操作结束后 Root 进程退出，无需常驻或开机自启。若使用 Shizuku，先启动服务，再从右上角切换并授权。
2. **核对卡槽。** 每次询问是默认行为。也可默认选 SIM 1、SIM 2 或记住上次选择。只检测到一张卡且预设卡槽不可用时，自动选择模式会使用可用的卡。
3. **修改并保存配置。** 国家或地区和运营商均支持搜索，只需选择需要修改的字段。清空仅清除当前编辑内容，保存后才会应用修改并重新读取结果。遇到超时或失败，请先重新读取。
4. **常用配置点一下就会执行。** 添加时优先填入最近成功应用的值。可按卡槽编辑、置顶、排序和删除。更换 SIM 后请重新核对。删除常用项不改变系统设置。
5. **还原设置。** 清除所选 SIM 卡的自定义配置，恢复系统默认状态，而非上一次自定义的配置。若还原后仍显示旧值，可重启手机后再次确认。

### 外观与语言

Material 3 Expressive 与 Miuix 风格共用 Compose Material 3 组件和业务逻辑。可选跟随系统、浅色、深色、AMOLED 纯黑，搭配十种强调色或 Android 12 以上的动态取色。桌面图标、配置卡图案和首页背景可分别设置。

应用支持简体中文、繁體中文、English、日本語，默认跟随系统。系统主语言不受支持时使用简体中文。

### 下载与启动

从 [GitHub Releases](https://github.com/feidiechifan/Nrfr-Next/releases) 的 **Assets** 选择安装包。只需安装 Android 应用时，在手机上下载并打开 `Nrfr-Next-Android-版本号.apk`，按系统提示安装。已有 Root 或已启动 Shizuku 时，无需桌面助手。

#### Windows (x86_64)

下载以 `windows-x86_64.zip` 结尾的便携包，右键选择「全部解压缩」。打开解压后的文件夹，双击 `Nrfr Next.exe`。请保留同目录下的 `resources` 和 `platform-tools`。若提示缺少 WebView2，请安装 [WebView2 运行时](https://developer.microsoft.com/microsoft-edge/webview2/)。

#### Linux (x86_64)

下载以 `linux-x86_64.tar.gz` 结尾的压缩包。在桌面文件管理器中打开下载目录，右键空白处选择「在终端中打开」。以下以 2.0.1 为例，请把第一行的文件名换成实际下载的文件名。

```bash
tar -xzf Nrfr-Next-Desktop-2.0.1-linux-x86_64.tar.gz
cd Nrfr-Next
./nrfr-next-desktop
```

如果已用文件管理器解压，直接在解压出的 `Nrfr-Next` 文件夹中打开终端，只执行最后一行。下次启动也只需这一步。

- 提示 `Permission denied` 时，在 `Nrfr-Next` 目录执行 `chmod +x ./nrfr-next-desktop ./platform-tools/linux/adb` 后重试。无需使用 sudo 启动助手。
- 若提示缺少 `libwebkit2gtk-4.1.so.0`，请通过系统包管理器安装 WebKitGTK 4.1 运行库。

#### macOS

1. 打开苹果菜单 →「关于本机」。Apple 芯片（如 M1、M2）选择以 `macos-aarch64.zip` 结尾的文件，Intel 处理器选择 `macos-x86_64.zip`。
2. 在访达中双击 ZIP，将解压出的 `Nrfr Next.app` 拖到「应用程序」，再从那里双击打开。
3. 若 macOS 无法验证开发者，请先核对下载来源和 `SHA256SUMS.txt` 中的校验值。确认可信后，可在「系统设置」→「隐私与安全性」中选择「仍要打开」。若提示恶意软件或文件损坏，请停止操作，参阅 [Apple 说明](https://support.apple.com/zh-cn/102445)。

### 连接手机与启动 Shizuku

1. 在手机开发者选项中开启 USB 调试，用支持数据传输的 USB 线连接可信电脑。解锁手机并允许该电脑调试。助手会自动检测设备，也可以手动刷新。连接多台设备时，先选择目标手机。
2. 按需安装 Nrfr Next 和 Shizuku，在手机上确认安装。取消安装后请刷新，手机可能已完成安装。
3. 使用 Shizuku 时，在助手中启动服务。助手会先打开手机上的 Shizuku 管理器，再启动并检查服务。若状态未确认，请在手机上查看。回到 Nrfr Next，选择 Shizuku 并授权。

助手内置 ADB 和两份 APK，首次安装可离线完成。也支持外部 ADB。退出助手会保留共享 ADB 服务。

### 更新与联网

Android 应用与桌面助手默认开启自动更新检测，每次冷启动时检查一次 GitHub 最新正式版，仅在发现各自的新版本时以红点提示。可在设置中关闭自动检查，也可随时手动检查。

两端独立管理版本号，并按所选语言显示各自的更新公告。桌面助手显示对应版本首次发布时的更新公告，下载入口指向最新正式发行版。繁体中文使用简体中文公告。两端自身的更新均需前往 GitHub 下载并安装。检查更新不会上传 SIM 信息、序列号或授权状态。

当桌面助手检测到已连接手机上的 Nrfr Next 存在新版本时，会同时提供「更新」和「打开」按钮。点击「更新」可直接下载并校验新版 APK，通过 ADB 保留应用数据完成覆盖安装；点击「打开」则直接启动手机上已安装的 Nrfr Next。网络异常不影响离线功能。

## English

### Access and SIM settings

1. **Choose an access method.** Root is the default. Grant `su` access in your root manager. Shizuku is optional. The app reads SIM information to verify access on launch and when you return. Your manager may prompt you. The root process exits after each operation, with no persistent service or boot startup. To use Shizuku, start its service, switch modes at the top right and grant access.
2. **Check the slot.** The app asks each time by default. You can choose SIM 1, SIM 2 or the last slot used. If the preferred slot is missing and only one SIM is available, automatic selection uses that SIM.
3. **Edit and save your settings.** You can search for a country or region and a carrier. Select only the fields you want to change. Clear discards only your unsaved edits. Save applies the changes and reads back the results. If the operation times out or fails, read the current settings again before retrying.
4. **Tap a favorite to apply it immediately.** New favorites start with the last successfully applied values when available. Edit, pin, reorder or delete them by slot. Check them again after swapping SIMs. Deleting a favorite leaves the system settings alone.
5. **Restore settings.** This clears the custom settings for the selected SIM card and restores the system defaults. It won’t bring back your previous custom settings. If the old values still appear, restart your phone and check again.

### Appearance and language

Material 3 Expressive and the Miuix-inspired interface share Compose Material 3 components and application logic. Follow the system or choose light, dark or AMOLED black. Pick one of ten accents or use dynamic color on Android 12 and later. Set the launcher icon, card illustration and home background separately.

The app follows the system language by default. Choose 简体中文, 繁體中文, English or 日本語. If the primary system language is unsupported, the app falls back to Simplified Chinese.

### Download and launch

Choose the appropriate file under **Assets** on [GitHub Releases](https://github.com/feidiechifan/Nrfr-Next/releases). To install just the Android app, download `Nrfr-Next-Android-<version>.apk` on your phone, open it and follow the prompts. If you have root access or Shizuku is already running, you can skip the desktop assistant.

#### Windows (x86_64)

Download the portable package ending in `windows-x86_64.zip`. Right-click it and choose **Extract All**. Open the extracted folder and double-click `Nrfr Next.exe`. Keep the `resources` and `platform-tools` folders alongside the executable. If WebView2 is missing, install the [WebView2 Runtime](https://developer.microsoft.com/microsoft-edge/webview2/).

#### Linux (x86_64)

Download the archive ending in `linux-x86_64.tar.gz`. In your desktop file manager, open the folder where you saved it, right-click an empty area and choose **Open in Terminal**. The example below uses version 2.0.1. Replace the filename on the first line with the name of your download.

```bash
tar -xzf Nrfr-Next-Desktop-2.0.1-linux-x86_64.tar.gz
cd Nrfr-Next
./nrfr-next-desktop
```

If you already extracted the archive using your file manager, open a terminal in the extracted `Nrfr-Next` folder and run only the last line. Do the same each time you want to reopen the assistant.

- If you see `Permission denied`, open a terminal in `Nrfr-Next`, run `chmod +x ./nrfr-next-desktop ./platform-tools/linux/adb` and try again. You don’t need sudo to launch the assistant.
- If `libwebkit2gtk-4.1.so.0` is missing, install the WebKitGTK 4.1 runtime using your system’s package manager.

#### macOS

1. Open the Apple menu → **About This Mac**. For Apple silicon (such as M1 or M2), choose the file ending in `macos-aarch64.zip`. For an Intel processor, choose `macos-x86_64.zip`.
2. Double-click the ZIP in Finder. Drag `Nrfr Next.app` to **Applications**, then double-click it there.
3. If macOS can’t verify the developer, check the download source and compare the ZIP’s checksum with the value in `SHA256SUMS.txt`. If you trust the app, go to **System Settings → Privacy & Security** and choose **Open Anyway**. If macOS reports malware or says the app is damaged, stop and see [Apple’s guidance](https://support.apple.com/en-us/102445).

### Connect your phone and start Shizuku

1. Enable USB debugging in Developer options on your phone. Connect it to a trusted computer with a USB data cable. Unlock the phone and authorize debugging. The assistant detects devices automatically. You can also refresh manually. If several devices are connected, select the target phone first.
2. Install Nrfr Next and Shizuku as needed. Confirm installation on the phone. Refresh after canceling an installation because Android may already have finished it.
3. To use Shizuku, start the service from the assistant. It opens Shizuku Manager on your phone first, then starts and checks the service. If the status is uncertain, check the manager on your phone. Return to Nrfr Next, select Shizuku and grant access.

The assistant includes ADB and both APKs, so you can install the apps offline. You can also use an external ADB. Closing the assistant leaves the shared ADB server running.

### Updates and network access

Automatic update checks are on by default in both the Android app and the desktop assistant. Each checks the latest stable release on GitHub once per cold start and shows a red dot only when a newer version of that app is available. You can turn off automatic checks in settings and check manually at any time.

The two apps have independent version numbers and display their own release notes in your selected language. The assistant shows the notes from the first release that included the desktop version you’re viewing. The download link points to the latest stable release. Traditional Chinese uses the Simplified Chinese notes. To update either app from its own update screen, download the package from GitHub and install it. Update checks send no SIM information, device serial numbers or permission status.

When the assistant detects a newer version of Nrfr Next for a connected phone, it offers both **Update** and **Open**. Choose **Update** to download and verify the new APK, then install it via ADB without losing app data. Choose **Open** to launch the version already installed on your phone. Offline features remain available if the network fails.

## 日本語

### 権限と SIM 設定

1. **権限の取得方法を選びます。** 初期設定は Root です。管理アプリで `su` を許可すれば、Shizuku は不要です。起動時や画面に戻ったときに SIM 情報を読み取って権限を確認するため、許可を求められることがあります。処理後に Root プロセスは終了し、常駐や端末起動時の自動実行は不要です。Shizuku を使う場合は、サービスを起動してから右上で切り替え、権限を許可します。
2. **スロットを確認します。** 初期設定では毎回確認します。SIM 1、SIM 2、前回使ったスロットのいずれかを優先することもできます。自動選択時に指定のスロットが使えず、利用可能な SIM が 1 枚だけなら、その SIM が選ばれます。
3. **設定を変更して保存します。** 国・地域と通信事業者はどちらも検索できます。変更したい項目だけを選んでください。「クリア」で消えるのは編集中の内容だけです。保存すると変更が適用され、結果が再読み込みされます。タイムアウトやエラーが発生した場合は、まず現在の設定を再読み込みしてください。
4. **お気に入りはタップするとすぐに適用されます。** 追加時は直近の適用に成功した値があれば優先して表示します。スロットごとに編集、固定、並べ替え、削除ができます。SIM を差し替えたら内容を確認してください。お気に入りを削除しても端末の設定は変わりません。
5. **設定を復元します。** 選択した SIM カードのカスタム設定を消去し、システムの初期設定に戻します。前回のカスタム設定には戻りません。復元後も古い値が表示される場合は、スマートフォンを再起動してもう一度確認してください。

### 外観と言語

Material 3 Expressive と Miuix 風の画面は、Compose Material 3 の部品と処理を共用しています。システムに合わせるほか、ライト、ダーク、AMOLED の黒を選べます。アクセントカラーは 10 色で、Android 12 以降ではダイナミックカラーも使えます。アプリアイコン、カードの絵柄、ホーム画面の背景はそれぞれ変更できます。

言語は初期設定でシステムに合わせます。简体中文、繁體中文、English、日本語を選択でき、端末の優先言語が対象外の場合は簡体字中国語で表示されます。

### ダウンロードと起動

[GitHub Releases](https://github.com/feidiechifan/Nrfr-Next/releases) の **Assets** から、お使いの端末に合うファイルを選びます。Android アプリだけをインストールする場合は、スマートフォンで `Nrfr-Next-Android-バージョン番号.apk` をダウンロードして開き、画面の案内に従ってください。Root 権限がある場合や Shizuku がすでに起動している場合は、デスクトップアシスタントは不要です。

#### Windows (x86_64)

ファイル名が `windows-x86_64.zip` で終わるポータブル版をダウンロードし、右クリックして「すべて展開」を選びます。展開したフォルダーを開き、`Nrfr Next.exe` をダブルクリックします。`resources` と `platform-tools` は実行ファイルと同じ場所に置いてください。WebView2 が見つからない場合は、[WebView2 ランタイム](https://developer.microsoft.com/microsoft-edge/webview2/) をインストールしてください。

#### Linux (x86_64)

ファイル名が `linux-x86_64.tar.gz` で終わるアーカイブをダウンロードします。デスクトップのファイルマネージャーで保存先のフォルダーを開き、何もないところを右クリックして「端末で開く」を選びます。以下は 2.0.1 の例です。1 行目のファイル名は実際にダウンロードしたものに置き換えてください。

```bash
tar -xzf Nrfr-Next-Desktop-2.0.1-linux-x86_64.tar.gz
cd Nrfr-Next
./nrfr-next-desktop
```

ファイルマネージャーですでに展開した場合は、展開先の `Nrfr-Next` フォルダーで端末を開き、最後の 1 行だけを実行します。次回からもこの手順だけで起動できます。

- `Permission denied` と表示されたら、`Nrfr-Next` で `chmod +x ./nrfr-next-desktop ./platform-tools/linux/adb` を実行してから再度起動します。アシスタントの起動に sudo は不要です。
- `libwebkit2gtk-4.1.so.0` が見つからない場合は、システムのパッケージマネージャーから WebKitGTK 4.1 のランタイムをインストールしてください。

#### macOS

1. Apple メニュー →「この Mac について」を開きます。M1、M2 などの Apple チップならファイル名が `macos-aarch64.zip` で終わるものを、Intel プロセッサなら `macos-x86_64.zip` で終わるものを選びます。
2. Finder で ZIP をダブルクリックし、展開された `Nrfr Next.app` を「アプリケーション」にドラッグします。移動先でダブルクリックして起動します。
3. 開発元を確認できないと表示された場合は、入手元を確認し、ZIP のチェックサムを `SHA256SUMS.txt` と照合してください。信頼できる場合は「システム設定」→「プライバシーとセキュリティ」で「このまま開く」を選びます。マルウェアや破損の警告が出た場合は操作を中止し、[Apple の案内](https://support.apple.com/ja-jp/102445)をご確認ください。

### スマートフォンの接続と Shizuku の起動

1. スマートフォンの開発者向けオプションで USB デバッグを有効にし、データ通信対応の USB ケーブルで信頼できる PC に接続します。スマートフォンのロックを解除し、接続した PC からのデバッグを許可します。接続は自動で検出され、手動でも再読み込みできます。複数台接続している場合は、先に対象の端末を選びます。
2. 必要に応じて Nrfr Next と Shizuku をインストールし、スマートフォン側でインストールを許可します。キャンセルしてもインストールが完了している場合があるため、表示を更新してください。
3. Shizuku を使う場合は、アシスタントからサービスを起動します。スマートフォンの Shizuku 管理画面が開き、サービスの起動と状態確認が行われます。状態を確認できない場合はスマートフォンの管理画面で確認してください。Nrfr Next に戻り、Shizuku を選んで権限を許可します。

アシスタントには ADB と 2 つの APK が同梱されているため、初回でもオフラインでインストールできます。外部の ADB も利用できます。終了しても共有 ADB サーバーは停止しません。

### 更新と通信

Android アプリとデスクトップアシスタントでは、更新の自動確認が初期設定でオンになっています。どちらもコールドスタート時に一度だけ GitHub の最新正式版を確認し、それぞれに新しいバージョンがある場合だけ赤い点でお知らせします。設定で自動確認をオフにしても、いつでも手動で確認できます。

両アプリのバージョン番号は個別に管理され、それぞれの更新内容が選択した言語で表示されます。アシスタントでは、該当するデスクトップ版が初めて公開されたときのリリースノートを表示します。ダウンロード先は最新の正式版です。繁体字の設定では簡体字のリリースノートを表示します。各アプリの更新画面から更新する場合は、GitHub からダウンロードしてインストールしてください。更新の確認時に SIM 情報、シリアル番号、権限の状態が送信されることはありません。

接続中のスマートフォンにインストールされている Nrfr Next に新しいバージョンがあると、アシスタントに「更新」と「開く」の両方のボタンが表示されます。「更新」を選ぶと、新しい APK をダウンロードして検証し、アプリデータを残したまま ADB 経由で上書きインストールします。「開く」を選ぶと、スマートフォンにインストール済みの Nrfr Next が起動します。通信に失敗してもオフライン機能は引き続き利用できます。
