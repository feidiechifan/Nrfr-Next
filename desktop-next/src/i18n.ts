export const choices = ["system", "zh-CN", "zh-TW", "en", "ja"] as const;
export type Choice = typeof choices[number];
export type Locale = Exclude<Choice, "system">;
const key = "desktop.language";

export function savedLanguage(): Choice {
  try {
    const value = localStorage.getItem(key);
    return choices.find(c => c === value) ?? "system";
  } catch { return "system"; }
}
export function rememberLanguage(choice: Choice) {
  try { localStorage.setItem(key, choice); } catch { /* Session only if storage is blocked. */ }
}
export function resolveLanguage(choice: Choice, system: string): Locale {
  if (choice !== "system") return choice;
  const tag = system.toLowerCase().replaceAll("_", "-");
  const [lang, script] = tag.split("-");
  if (lang === "en" || lang === "ja") return lang;
  if (lang === "zh" && (script === "hant" || ["tw","hk","mo"].includes(script))) return "zh-TW";
  return "zh-CN";
}

// Simplified Chinese source, Traditional Chinese, English, Japanese.
const messages = {
  "管理器已打开，正在检查服务": ["管理器已開啟，正在檢查服務", "Manager opened, checking service", "管理アプリを開きました。サービスを確認中"],
  "正在下载并验证 APK": ["正在下載並驗證 APK", "Downloading and verifying APK", "APK をダウンロードして検証中"],
  "Shizuku 服务已启动。": ["Shizuku 服務已啟動。", "Shizuku is running.", "Shizuku が起動しました。"],
  "打开 Shizuku": ["開啟 Shizuku", "Open Shizuku", "Shizuku を開く"],
  "已打开 Shizuku。": ["已開啟 Shizuku。", "Opened Shizuku.", "Shizuku を開きました。"],
  "重试": ["重試", "Retry", "再試行"],
  "跟随系统": ["系統預設","System default","システム設定"],
  "语言": ["語言","Language","言語"],
  "桌面助手": ["桌面助手","Desktop assistant","デスクトップ版"],
  "连接你的设备": ["連接你的裝置","Connect your device","端末を接続"],
  "已有 Root 权限？安装后直接打开应用即可。": ["已有 Root 權限？安裝後直接開啟應用程式即可。","Already rooted? Open the app after installation.","Root 化済みなら、インストール後にアプリを開くだけです。"],
  "检查设备": ["檢查裝置","Checking device","端末を確認中"],
  "安装 Nrfr Next": ["安裝 Nrfr Next","Installing Nrfr Next","Nrfr Next をインストール中"],
  "正在安装 Shizuku": ["正在安裝 Shizuku","Installing Shizuku","Shizuku をインストール中"],
  "启动并检查服务": ["啟動並檢查服務","Starting and checking the service","サービスを起動して確認中"],
  "打开 Nrfr Next": ["開啟 Nrfr Next","Opening Nrfr Next","Nrfr Next を起動中"],
  "已连接": ["已連接","Connected","接続済み"],
  "待授权": ["等待授權","Authorization required","許可待ち"],
  "离线": ["離線","Offline","オフライン"],
  "不可用": ["無法使用","Unavailable","利用不可"],
  "选择设备": ["選擇裝置","Select a device","端末を選択"],
  "未连接设备": ["未連接裝置","No device connected","端末未接続"],
  "设备列表": ["裝置清單","Devices","端末一覧"],
  "暂无设备，请连接手机并开启 USB 调试": ["找不到裝置，請連接手機並開啟 USB 偵錯","Connect your phone and enable USB debugging","端末を接続し、USB デバッグを有効にしてください"],
  "已在设备上打开 Nrfr Next。": ["已在裝置上開啟 Nrfr Next。","Opened Nrfr Next on your device.","端末で Nrfr Next を開きました。"],
  "安装完成，版本和 APK 校验通过。": ["安裝完成，版本與 APK 驗證通過。","Installed. Version and APK verified.","インストールが完了し、バージョンと APK を確認しました。"],
  "请选择已授权的目标设备。": ["請選擇已授權的目標裝置。","Select an authorized device.","許可済みの端末を選択してください。"],
  "请在手机上允许 USB 调试。": ["請在手機上允許 USB 偵錯。","Allow USB debugging on your phone.","端末で USB デバッグを許可してください。"],
  "设备离线，请检查连接。": ["裝置離線，請檢查連線。","Device offline. Check the connection.","端末がオフラインです。接続を確認してください。"],
  "请连接手机并开启 USB 调试。若已开启仍未识别，请在手机的 USB 用途中选择“文件传输”。": ["請連接手機並開啟 USB 偵錯。若仍無法辨識，請在手機的 USB 用途中選擇「檔案傳輸」。","Connect your phone and enable USB debugging. If it still doesn’t appear, select File transfer in your phone’s USB settings.","端末を接続して USB デバッグを有効にしてください。認識されない場合は、端末の USB 設定で「ファイル転送」を選んでください。"],
  "刷新": ["重新整理","Refresh","再読み込み"],
  "等待设备检查": ["等待檢查裝置","Waiting for device check","端末の確認待ち"],
  "尚未安装": ["尚未安裝","Not installed","未インストール"],
  "已安装 · {v}": ["已安裝 · {v}","Installed · {v}","インストール済み · {v}"],
  "已安装 · 版本代码 {v}": ["已安裝 · 版本代碼 {v}","Installed · Version code {v}","インストール済み · バージョンコード {v}"],
  "取消安装": ["取消安裝","Cancel installation","インストールを中止"],
  "更新 {v}": ["更新 {v}","Update to {v}","{v} に更新"],
  "安装 {v}": ["安裝 {v}","Install {v}","{v} をインストール"],
  "打开应用": ["開啟應用程式","Open app","アプリを開く"],
  "可选": ["選用","Optional","任意"],
  "适用于无 Root 的设备": ["適用於沒有 Root 權限的裝置","For devices without root","Root 権限のない端末向け"],
  "服务已运行 · 授权请在手机上确认": ["服務執行中 · 請在手機上確認授權","Running · Check permissions on your phone","実行中 · 端末で権限を確認してください"],
  "已有进程 · 请在手机确认服务状态": ["已有程序 · 請在手機上確認服務狀態","Process detected · Check service status on your phone","プロセスを検出 · 端末で状態を確認してください"],
  "已安装 · 服务未启动": ["已安裝 · 服務尚未啟動","Installed · Service stopped","インストール済み · サービス停止中"],
  "安装 Shizuku": ["安裝 Shizuku","Install Shizuku","Shizuku をインストール"],
  "启动服务": ["啟動服務","Start service","サービスを起動"],
  "已启动": ["已啟動","Running","起動済み"],
  "使用 Shizuku 时，请在手机上选择该模式并允许授权。": ["使用 Shizuku 時，請在手機上選擇該模式並授權。","To use Shizuku, select it on your phone and grant access.","Shizuku を使う場合は端末で Shizuku モードを選び、権限を許可してください。"],
  "无法读取版本信息": ["無法讀取版本資訊","Can’t read version information","バージョン情報を読み取れません"],
  "查看更新": ["查看更新","View update","更新情報"],
  "自动检查更新": ["自動檢查更新","Automatically check for updates","更新を自動で確認"],
  "应用启动后自动检查是否有新版本。": ["應用程式啟動後自動檢查是否有新版本。","Check for a new version when the app starts.","アプリの起動時に新しいバージョンがあるか確認します。"],
  "检查更新": ["檢查更新","Check for updates","更新を確認"],
  "发现新版本": ["發現新版本","Update available","新しいバージョンがあります"],
  "桌面助手更新": ["桌面助手更新","Desktop assistant updates","デスクトップ版の更新"],
  "当前版本公告": ["目前版本公告","Current release notes","現行版のリリースノート"],
  "新版本公告": ["新版公告","New release notes","新版のリリースノート"],
  "收起公告": ["收起公告","Hide notes","ノートを隠す"],
  "暂无版本公告": ["暫無版本公告","No release notes available.","リリースノートはまだありません。"],
  "当前版本": ["目前版本","Current version","現在のバージョン"],
  "最新版本": ["最新版本","Latest version","最新バージョン"],
  "正在检查…": ["檢查中…","Checking…","確認中…"],
  "暂无新版本": ["暫無新版本","No updates available","更新はありません"],
  "关闭": ["關閉","Close","閉じる"],
  "无法打开浏览器": ["無法開啟瀏覽器","Can’t open the browser","ブラウザーを開けません"],
  "前往 GitHub 下载": ["前往 GitHub 下載","Download on GitHub","GitHub でダウンロード"],
} as const;
const errors: Record<string, readonly [string,string,string]> = {
  "无法连接 GitHub，请检查网络或代理。": ["無法連線至 GitHub，請檢查網路或代理。", "Cannot reach GitHub. Check your network or proxy.", "GitHub に接続できません。ネットワークやプロキシを確認してください。"],
  "GitHub 请求已限流，请稍后重试。": ["GitHub 請求次數已達上限，請稍後再試。", "GitHub rate limit reached. Please try again later.", "GitHub の利用制限に達しました。しばらくしてから再試行してください。"],
  "未找到匹配的正式发行包。": ["找不到符合的正式發行套件。", "No matching stable package found.", "対応する正式版が見つかりません。"],
  "APK 校验失败，请核对来源后重试。": ["APK 驗證失敗，請核對來源後重試。", "APK verification failed. Check the source and retry.", "APK の検証に失敗しました。入手元を確認してください。"],
  "无法写入下载缓存。": ["無法寫入下載快取。", "Cannot write to the download cache.", "キャッシュに書き込めません。"],
  "安装状态已变化，请刷新后重试。": ["安裝狀態已變更，請重新整理後重試。", "Installation status changed. Refresh and try again.", "インストール状態が変わりました。再読み込みしてください。"],
  "Shizuku 服务启动失败，请重试。": ["Shizuku 服務啟動失敗，請重試。", "Shizuku failed to start. Try again.", "Shizuku を起動できません。もう一度お試しください。"],
  "未找到官方 ADB。请将 platform-tools 放到程序旁，或配置 Android SDK 环境变量。": ["找不到官方 ADB。請將 platform-tools 放在程式旁，或設定 Android SDK 環境變數。","ADB not found. Place platform-tools beside the app or set the Android SDK environment variables.","ADB が見つかりません。アプリと同じ場所に platform-tools を置くか、Android SDK の環境変数を設定してください。"],
  "ADB 启动失败": ["ADB 啟動失敗","Couldn’t launch ADB","ADB の起動に失敗しました"],
  "手机已取消安装，可重新安装。": ["手機已取消安裝，可重新安裝。","Installation canceled on the phone. You can try again.","端末でインストールがキャンセルされました。再試行できます。"],
  "ADB 超时，可刷新设备状态后重试。": ["ADB 逾時，請重新整理裝置狀態後再試。","ADB timed out. Refresh the device list and try again.","ADB がタイムアウトしました。端末一覧を更新して再試行してください。"],
  "已停止本次安装请求。若手机已确认安装，请刷新核对结果。": ["已停止此次安裝要求。若手機已確認安裝，請重新整理以核對結果。","Installation request stopped. If you confirmed it on the phone, refresh to check the result.","インストール要求を中止しました。端末で承認済みの場合は再読み込みして結果を確認してください。"],
  "设备策略禁止安装，请在手机上检查安装权限后重试。": ["裝置政策禁止安裝，請在手機上檢查安裝權限後再試。","Device policy blocks installation. Check installation permissions on your phone and try again.","端末のポリシーでインストールが制限されています。権限を確認して再試行してください。"],
  "已安装的应用签名不同，无法覆盖。原应用和数据已保留。": ["已安裝的應用程式簽章不同，無法覆蓋。已保留原有程式和資料。","Signature mismatch. The existing app and its data were left intact.","署名が異なるため上書きできません。既存のアプリとデータは保持されています。"],
  "设备存储不足，清理空间后可重试。": ["裝置儲存空間不足，請釋出空間後再試。","Not enough device storage. Free up space and try again.","端末の空き容量が不足しています。空き容量を確保して再試行してください。"],
  "安装失败": ["安裝失敗","Installation failed","インストールに失敗しました"],
  "ADB 输出过大，已终止当前操作。": ["ADB 輸出過大，已停止目前操作。","Excessive ADB output. Operation stopped.","ADB の出力が大きすぎるため処理を中止しました。"],
  "无法读取设备应用列表": ["無法讀取裝置應用程式清單","Can’t read the app list","端末のアプリ一覧を読み取れません"],
  "版本号读取失败": ["無法讀取版本號","Can’t read version number","バージョン番号を読み取れません"],
  "未找到安装路径": ["找不到安裝路徑","Installation path not found","インストール先が見つかりません"],
  "安装路径异常": ["安裝路徑異常","Unexpected installation path","インストール先が不正です"],
  "设备版本更高，已阻止降级。": ["裝置上的版本較新，已阻止降級。","A newer version is installed. Downgrade blocked.","新しいバージョンがあるためダウングレードを中止しました。"],
  "路径编码错误": ["路徑編碼錯誤","Invalid path encoding","パスの文字コードが不正です"],
  "安装未确认": ["安裝未確認","Installation unconfirmed","インストールを確認できません"],
  "已有服务进程，请在 Shizuku 中确认状态，未重启已有服务。": ["已有服務程序，請在 Shizuku 中確認狀態。未重新啟動服務。","Service process detected and left running. Check Shizuku for its status.","既存のサービスは再起動していません。Shizuku で状態を確認してください。"],
  "启动器未确认成功，请打开 Shizuku 查看。": ["啟動程式未確認成功，請開啟 Shizuku 查看。","Startup unconfirmed. Check Shizuku on the phone.","起動を確認できません。Shizuku を開いて確認してください。"],
  "设备已离线或未授权，请重新连接并刷新。": ["裝置已離線或未授權，請重新連接並重新整理。","Device offline or unauthorized. Reconnect and refresh.","端末がオフラインまたは未許可です。接続し直して再読み込みしてください。"],
  "启动失败": ["啟動失敗","Launch failed","起動に失敗しました"],
  "未知操作": ["未知操作","Unknown action","不明な操作"],
  "版本号无效": ["版本號無效","Invalid version","無効なバージョン"],
  "仅支持本机 TCP ADB 服务": ["僅支援本機 TCP ADB 服務","Only local TCP ADB servers are supported","ローカルの TCP ADB サーバーのみ利用できます"],
  "请使用本机 ADB 服务": ["請使用本機 ADB 服務","Use a local ADB server","ローカルの ADB サーバーを使用してください"],
  "ADB 端口无效": ["ADB 連接埠無效","Invalid ADB port","ADB ポートが無効です"],
  "ADB 服务已断开": ["ADB 服務已中斷","ADB disconnected","ADB 接続が切れました"],
  "连接本机 ADB 服务超时": ["連線至本機 ADB 服務逾時","Connection to the local ADB server timed out","ローカル ADB サーバーへの接続がタイムアウトしました"],
  "本机 ADB 服务未接受连接": ["本機 ADB 服務未接受連線","The local ADB server refused the connection","ローカル ADB サーバーへの接続が拒否されました"],
  "无法连接本机 ADB 服务": ["無法連線至本機 ADB 服務","Cannot connect to the local ADB server","ローカル ADB サーバーに接続できません"],
  "ADB 帧无效": ["ADB 框架無效","Invalid ADB frame","無効な ADB フレーム"],
  "ADB 长度无效": ["ADB 長度無效","Invalid ADB length","ADB のデータ長が不正です"],
  "设备列表不完整": ["裝置清單不完整","Incomplete device list","端末一覧が不完全です"],
  "ADB 服务无响应": ["ADB 服務無回應","ADB server not responding","ADB サーバーが応答しません"],
  "ADB 端口响应异常": ["ADB 連接埠回應異常","Unexpected ADB port response","ADB ポートの応答が不正です"],
  "已有 ADB 服务协议不兼容，已保留该服务。": ["現有 ADB 服務通訊協定不相容，已保留該服務。","Incompatible ADB server detected. It was left running.","既存の ADB サーバーと互換性がありません。サーバーは停止していません。"],
  "正在重新连接": ["正在重新連接","Reconnecting","再接続中"],
};
export type Message = keyof typeof messages;
export function translator(locale: Locale) {
  const index = choices.indexOf(locale) - 2;
  function t(key: Message, value = ""): string {
    return (messages[key]?.[index] ?? key).replace("{v}", value);
  }
  function error(raw: string): string {
    if (!raw || index < 0) return raw;
    const retry = " · 正在重新连接";
    if (raw.endsWith(retry)) return error(raw.slice(0, -retry.length)) + " · " + errors["正在重新连接"][index];
    const [prefix, ...details] = raw.split(" · ");
    if (Object.hasOwn(errors,prefix))
      return [errors[prefix][index], ...details].join(" · ");
    return raw;
  }
  return {t, error};
}
export type Translate = ReturnType<typeof translator>["t"];
