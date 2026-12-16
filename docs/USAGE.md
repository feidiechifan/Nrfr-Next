# 使用说明 · User guide · 使い方

[简体中文](#简体中文) | [English](#english) | [日本語](#日本語)

## 简体中文

### 授权与修改配置

1. **选择授权方式。** 默认使用 Root。在管理器中允许 `su` 即可，无需安装 Shizuku。启动和返回前台时会实际读卡验证权限，管理器可能弹窗。操作结束后 Root 进程退出，无需常驻或开机自启。若使用 Shizuku，先启动服务，再从右上角切换并授权。
2. **核对卡槽。** 每次询问是默认行为。也可默认选 SIM 1、SIM 2 或记住上次选择。只检测到一张卡且预设卡槽不可用时，自动选择模式会使用可用的卡。
3. **先记下原值，再保存。** 国家或地区和运营商都能搜索。只选要改的字段。清空只丢弃草稿，保存才提交并回读。遇到超时或失败，请先重新读取。
4. **常用配置点一下就会执行。** 添加时优先填入最近成功应用的值。可按卡槽编辑、置顶、排序和删除。更换 SIM 后请重新核对。删除常用项不改变系统设置。
5. **还原设置会清除所选订阅的覆盖。** 它不会找回上次自定义的值。若仍显示旧值，可重启后再核对。

### 外观与语言

Material 3 Expressive 与 Miuix 风格共用 Compose Material 3 组件和业务逻辑。可选跟随系统、浅色、深色、AMOLED 纯黑，搭配十种强调色或 Android 12 以上的动态取色。桌面图标、配置卡图案和首页背景可分别设置。

应用支持简体中文、繁體中文、English、日本語，默认跟随系统。系统主语言不受支持时使用简体中文。

### Windows 桌面助手

发布后下载 Windows x86_64 便携包并完整解压，保留 `resources` 和 `platform-tools`，运行 `Nrfr Next.exe`。需要 WebView2。在可信电脑上连接 USB，开启 USB 调试并在手机上授权。多台设备在线时手动选择目标。

助手自动检测设备，也可手动刷新。首次安装 Next 和 Shizuku 可离线完成。启动服务时，助手会先打开 Shizuku 管理器，再启动并检查服务。若状态未确认，请在手机上查看。取消安装后请刷新，手机可能已完成安装。

候选包内含 ADB 和两份 APK，首次运行无需下载它们，也能使用外部 ADB。退出助手会保留共享 ADB 服务。

### 更新与联网

两端每次冷启动时自动检查一次 GitHub 最新正式版，仅用红点提示，也可手动检查。两端按各自版本检查更新，按语言和组件显示公告。助手展示该版本首次发布时的公告，下载入口指向最新正式发行版，繁体中文使用简体中文公告。两端自身更新均由你前往 GitHub 下载。检查不会上传 SIM 信息、序列号或授权状态。

手机已安装 Next 且有新版本时，助手会同时提供更新和打开按钮。点击更新后才会下载 APK，核对摘要、包名和签名后保留数据覆盖安装。网络异常不影响离线功能。

## English

### Access and SIM settings

1. **Choose an access method.** Root is the default. Grant `su` access in your root manager. Shizuku is optional. The app reads SIM information to verify access on launch and when you return. Your manager may prompt you. The root process exits after each operation, with no persistent service or boot startup. To use Shizuku, start its service, switch modes at the top right and grant access.
2. **Check the slot.** The app asks each time by default. You can choose SIM 1, SIM 2 or the last slot used. If the preferred slot is missing and only one SIM is available, automatic selection uses that SIM.
3. **Note the original values before saving.** Search for a country or region and a carrier. Select only the fields you want to change. Clear discards the draft. Save submits it and reads back the result. After an error or timeout, read the values again before retrying.
4. **Tap a favorite to apply it immediately.** New favorites start with the last successfully applied values when available. Edit, pin, reorder or delete them by slot. Check them again after swapping SIMs. Deleting a favorite leaves the system settings alone.
5. **Restore clears overrides for that subscription.** It cannot recover an earlier custom value. If an old value persists, restart the phone and check again.

### Appearance and language

Material 3 Expressive and the Miuix-inspired interface share Compose Material 3 components and application logic. Follow the system or choose light, dark or AMOLED black. Pick one of ten accents or use dynamic color on Android 12 and later. Set the launcher icon, card illustration and home background separately.

The app follows the system language by default. Choose 简体中文, 繁體中文, English or 日本語. If the primary system language is unsupported, the app falls back to Simplified Chinese.

### Windows desktop assistant

Once available, extract the entire Windows x86_64 portable archive. Keep `resources` and `platform-tools` alongside `Nrfr Next.exe` and run it. WebView2 is required. Connect via USB to a trusted computer, enable USB debugging and authorize the computer on your phone. Select the target if several devices are online.

The assistant detects devices automatically. You can also refresh manually. Install Next and Shizuku offline. When you start the service, the assistant opens the Shizuku manager first, then starts and checks the service. If the status is uncertain, check the phone. Refresh after canceling an installation because Android may already have finished it.

The candidate includes ADB and both APKs for offline setup. External ADB is also supported. Closing the assistant leaves the shared ADB server running.

### Updates and network access

Both apps automatically check the latest stable GitHub release once per cold start. A red dot indicates an update. You can also check manually. Each app checks its own version and shows its section in the selected language. Both Chinese variants use Simplified Chinese notes. The assistant shows the first release notes for that Desktop version and links to the latest stable package. For each app’s own updates, follow the link to GitHub. Checks send no SIM data, device serial numbers or permission status.

When a newer version of Next is available for your phone, you can still open the installed app. Choose Update to download the APK. The assistant verifies its digest, package name and signature before updating in place. Offline features remain available if the network fails.

## 日本語

### 権限と SIM 設定

1. **権限の取得方法を選びます。** 初期設定は Root です。管理アプリで `su` を許可すれば、Shizuku は不要です。起動時や画面に戻ったときに SIM 情報を読み取って権限を確認するため、許可を求められることがあります。処理後に Root プロセスは終了し、常駐や端末起動時の自動実行は不要です。Shizuku を使う場合は、サービスを起動してから右上で切り替え、権限を許可します。
2. **スロットを確認します。** 初期設定では毎回確認します。SIM 1、SIM 2、前回使ったスロットのいずれかを優先することもできます。自動選択時に指定のスロットが使えず、利用可能な SIM が 1 枚だけなら、その SIM が選ばれます。
3. **保存する前に元の値を控えてください。** 国・地域と通信事業者を検索し、変更する項目だけを選びます。クリアすると編集中の内容だけが消えます。保存すると設定を書き込み、結果を読み返します。エラーやタイムアウトの後は、再試行の前に値を読み直してください。
4. **お気に入りはタップするとすぐに適用されます。** 追加時は直近の適用に成功した値があれば優先して表示します。スロットごとに編集、固定、並べ替え、削除ができます。SIM を差し替えたら内容を確認してください。お気に入りを削除しても端末の設定は変わりません。
5. **設定の復元は、選んだ回線の上書きを解除します。** 以前のカスタム値に戻す機能ではありません。古い値が残る場合は端末を再起動して確認してください。

### 外観と言語

Material 3 Expressive と Miuix 風の画面は、Compose Material 3 の部品と処理を共用しています。システムに合わせるほか、ライト、ダーク、AMOLED の黒を選べます。アクセントカラーは 10 色で、Android 12 以降ではダイナミックカラーも使えます。アプリアイコン、カードの絵柄、ホーム画面の背景はそれぞれ変更できます。

言語は初期設定でシステムに合わせます。简体中文、繁體中文、English、日本語を選択でき、端末の優先言語が対象外の場合は簡体字中国語で表示されます。

### Windows 版デスクトップアシスタント

公開後、Windows x86_64 用ポータブル版をダウンロードし、フォルダーごと展開します。`resources` と `platform-tools` を同じ場所に残したまま `Nrfr Next.exe` を実行してください。WebView2 が必要です。信頼できる PC に USB で接続し、USB デバッグを有効にして端末側で許可します。複数台つながっている場合は対象を選んでください。

接続は自動検出され、手動でも再読み込みできます。Next と Shizuku の初回インストールはオフラインでも可能です。サービスの起動時は、先に Shizuku 管理アプリを開いてからサービスを起動し、状態を確認します。確認できない場合は端末をご覧ください。インストールのキャンセル後は表示を更新してください。

候補版は ADB と 2 つの APK を同梱し、オフラインでもセットアップできます。外部の ADB も利用できます。終了しても共有 ADB サーバーは停止しません。

### 更新と通信

両アプリともコールドスタート時に一度だけ GitHub の最新正式版を自動確認し、更新があると赤い点でお知らせします。手動確認も可能です。各アプリは自身のバージョンを確認し、選択した言語で該当部分を表示します。アシスタントでは、そのバージョンが初めて公開されたときの説明を表示し、ダウンロード先は最新の正式版となります。繁体字設定では簡体字の本文を使います。各アプリ自体の更新は GitHub からダウンロードしてください。確認時に SIM 情報、シリアル番号、権限の状態は送信しません。

端末の Next に更新がある場合も、そのまま開けます。更新を選ぶと APK をダウンロードし、ハッシュ値、パッケージ名、署名を確認してデータを保持したまま上書きします。通信できなくてもオフライン機能は使えます。
