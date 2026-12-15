use crate::releases;
use serde::Serialize;
pub struct Request<'a> {
    pub resources: &'a Path,
    pub cache: &'a Path,
    pub direct: bool,
    pub expected: Option<u32>,
    pub target: Option<String>,
    pub stage: &'a dyn Fn(&str),
}
use sha2::{Digest, Sha256};
use std::{
    env,
    io::Read,
    path::{Path, PathBuf},
    process::{Command, Stdio},
    thread,
    time::Duration,
};
use wait_timeout::ChildExt;

type Result<T> = std::result::Result<T, String>;
pub const NEXT: &str = "io.github.feidiechifan.nrfrnext";
pub const SHI: &str = "moe.shizuku.privileged.api";
const SHI_HASH: &str = "6e273ab0e991c4e79bc8b1bbb9b9dd739ccac1a8712a541a214078886b7b790f";
const SHI_CODE: u32 = 1086;

#[derive(Clone, Serialize, Debug)]
pub struct Device {
    pub serial: String,
    pub model: String,
    pub state: String,
}
#[derive(Serialize, Debug)]
pub struct Status {
    next: Option<u32>,
    shizuku: Option<u32>,
    version: Option<String>,
    service: &'static str,
}

pub static BUNDLE: std::sync::OnceLock<PathBuf> = std::sync::OnceLock::new();
fn executable() -> Result<PathBuf> {
    let file = if cfg!(windows) { "adb.exe" } else { "adb" };
    let mut dirs = Vec::new();
    if let Some(base) = BUNDLE.get() {
        dirs.push(base.join("platform-tools").join(env::consts::OS));
    }
    if let Ok(exe) = env::current_exe() {
        if let Some(base) = exe.parent() {
            dirs.push(base.join("platform-tools").join(env::consts::OS));
            dirs.push(base.join("platform-tools"));
        }
    }
    for key in ["ANDROID_HOME", "ANDROID_SDK_ROOT"] {
        if let Some(dir) = env::var_os(key) {
            dirs.push(PathBuf::from(dir).join("platform-tools"));
        }
    }
    if let Some(paths) = env::var_os("PATH") {
        dirs.extend(env::split_paths(&paths).filter(|p| p.is_absolute()));
    }
    if let Some(home) = env::var_os("HOME") {
        for sdk in ["Android/Sdk", "Library/Android/sdk"] {
            dirs.push(PathBuf::from(&home).join(sdk).join("platform-tools"));
        }
    }
    if let Some(dir) = env::var_os("LOCALAPPDATA") {
        dirs.push(PathBuf::from(dir).join("Android/Sdk/platform-tools"));
    }
    dirs.into_iter()
        .filter(|d| d.is_absolute())
        .map(|d| d.join(file))
        .find(|p| {
            #[cfg(unix)]
            {
                use std::os::unix::fs::PermissionsExt;
                p.metadata()
                    .is_ok_and(|m| m.is_file() && m.permissions().mode() & 0o111 != 0)
            }
            #[cfg(not(unix))]
            p.is_file()
        })
        .ok_or(
            "未找到官方 ADB。请将 platform-tools 放到程序旁，或配置 Android SDK 环境变量。".into(),
        )
}
use std::sync::atomic::{AtomicU64, Ordering};
// On normal window close, let running commands reap their own children
// before the Tauri event loop exits. No process-group or server termination.
static ACTIVE: std::sync::atomic::AtomicUsize = std::sync::atomic::AtomicUsize::new(0);
struct Active;
impl Drop for Active {
    fn drop(&mut self) {
        ACTIVE.fetch_sub(1, Ordering::SeqCst);
    }
}
pub fn shutdown() {
    cancel(u64::MAX);
    for _ in 0..60 {
        if ACTIVE.load(Ordering::SeqCst) == 0 {
            break;
        }
        thread::sleep(Duration::from_millis(10));
    }
}
static LATEST: AtomicU64 = AtomicU64::new(0);
pub fn cancel(token: u64) {
    LATEST.fetch_max(token.saturating_add(1), Ordering::SeqCst);
}

// One action at a time in the single desktop window. An older invocation must
// not cancel a newer retry even if the IPC requests arrive out of order.
pub struct Client(u64);
impl Client {
    pub fn begin(token: u64) -> Self {
        LATEST.fetch_max(token, Ordering::SeqCst);
        Self(token)
    }
    fn cancelled(&self) -> bool {
        let latest = LATEST.load(Ordering::SeqCst);
        latest == u64::MAX || (self.0 != 0 && self.0 < latest)
    }
    fn run(&self, serial: &str, args: &[&str]) -> Result<String> {
        let mut cmd = Command::new(executable()?);
        #[cfg(windows)]
        {
            use std::os::windows::process::CommandExt;
            cmd.creation_flags(0x08000000);
        }
        if !serial.is_empty() {
            cmd.args(["-s", serial]);
        }
        let installing = args.first() == Some(&"install");
        let timeout = Duration::from_secs(if installing { 120 } else { 18 });
        self.execute(cmd.args(args), args, timeout)
    }
    fn execute(&self, cmd: &mut Command, args: &[&str], timeout: Duration) -> Result<String> {
        ACTIVE.fetch_add(1, Ordering::SeqCst);
        let _active = Active;
        if self.cancelled() {
            return Err(CANCEL.into());
        }
        // Separate file handles avoid waiting for pipe EOF inherited by another
        // process, and let us see a rejection even if the adb client is still alive.
        let mut out = Output::new()?;
        let mut err = Output::new()?;
        let mut child = cmd
            .stdin(Stdio::null())
            .stdout(out.writer()?)
            .stderr(err.writer()?)
            .spawn()
            .map_err(|e| format!("ADB 启动失败 · {e}"))?;
        let started = std::time::Instant::now();
        let installing = args.first() == Some(&"install");
        let result = (|| -> Result<String> {
            loop {
                let status = child
                    .wait_timeout(Duration::from_millis(60))
                    .map_err(|e| e.to_string())?;
                if self.cancelled() {
                    return Err(CANCEL.into());
                }
                if installing || status.is_some() {
                    out.drain()?;
                    err.drain()?;
                }
                if installing {
                    let detail = format!("{} {}", err.text(), out.text());
                    if phone_cancelled(&detail) {
                        return Err("手机已取消安装，可重新安装。".into());
                    }
                    if detail.contains("Failure [") || detail.contains("failed to install") {
                        return Err(install_error(&detail));
                    }
                }
                if let Some(status) = status {
                    let stdout = out.text();
                    let stderr = err.text();
                    if !status.success()
                        && !(args == ["shell", "pidof", "shizuku_server"]
                            && status.code() == Some(1)
                            && stdout.is_empty()
                            && stderr.is_empty())
                    {
                        if installing {
                            return Err(install_error(&format!("{stderr} {stdout}")));
                        }
                        return Err(format!("ADB {} · {} {}", args[0], stderr, stdout)
                            .chars()
                            .take(420)
                            .collect());
                    }
                    return Ok(if installing {
                        format!("{stdout}\n{stderr}")
                    } else {
                        stdout
                    });
                }
                if started.elapsed() >= timeout {
                    return Err("ADB 超时，可刷新设备状态后重试。".into());
                }
            }
        })();
        // Reap only this command. Never kill a shared ADB server or its process tree.
        if child.try_wait().ok().flatten().is_none() {
            let _ = child.kill();
            let _ = child.wait();
        }
        result
    }
}
const CANCEL: &str = "已停止本次安装请求。若手机已确认安装，请刷新核对结果。";
fn install_error(output: &str) -> String {
    if output.contains("User restriction prevents installing") {
        return "设备策略禁止安装，请在手机上检查安装权限后重试。".into();
    }
    if output.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE") {
        return "已安装的应用签名不同，无法覆盖。原应用和数据已保留。".into();
    }
    if output.contains("INSTALL_FAILED_INSUFFICIENT_STORAGE") {
        return "设备存储不足，清理空间后可重试。".into();
    }
    let reason = output
        .split_once("Failure [")
        .map(|(_, r)| r.split(']').next().unwrap_or(r))
        .or_else(|| output.split_once(".apk: ").map(|(_, r)| r))
        .unwrap_or(output)
        .trim()
        .lines()
        .next()
        .unwrap_or("");
    format!(
        "安装失败 · {}",
        reason.chars().take(160).collect::<String>()
    )
}
fn phone_cancelled(output: &str) -> bool {
    let lower = output.to_ascii_lowercase();
    [
        "install_failed_aborted",
        "cancelled by user",
        "canceled by user",
        "user cancelled",
        "user canceled",
        "user rejected",
        "user denied",
        "用户取消",
    ]
    .iter()
    .any(|part| lower.contains(part))
}
struct Output {
    file: tempfile::NamedTempFile,
    bytes: Vec<u8>,
}
impl Output {
    fn new() -> Result<Self> {
        Ok(Self {
            file: tempfile::NamedTempFile::new().map_err(|e| e.to_string())?,
            bytes: Vec::new(),
        })
    }
    fn writer(&self) -> Result<std::fs::File> {
        self.file.reopen().map_err(|e| e.to_string())
    }
    fn drain(&mut self) -> Result<()> {
        (&mut self.file)
            .take(1024 * 1024)
            .read_to_end(&mut self.bytes)
            .map_err(|e| e.to_string())?;
        if self.bytes.len() > 1024 * 1024 {
            return Err("ADB 输出过大，已终止当前操作。".into());
        }
        Ok(())
    }
    fn text(&self) -> String {
        String::from_utf8_lossy(&self.bytes).trim().to_owned()
    }
}
pub fn parse_devices(text: &str) -> Vec<Device> {
    text.lines()
        .filter_map(|l| {
            let mut parts = l.split_whitespace();
            let serial = parts.next()?;
            let state = parts.next()?;
            if serial == "List" || serial == "*" {
                return None;
            }
            let model = parts
                .find_map(|p| p.strip_prefix("model:"))
                .unwrap_or(serial)
                .replace('_', " ");
            Some(Device {
                serial: serial.into(),
                model,
                state: state.into(),
            })
        })
        .collect()
}
pub fn start_server() -> Result<()> {
    Client(0).run("", &["start-server"]).map(|_| ())
}
pub fn devices() -> Result<Vec<Device>> {
    Client(0).devices()
}
impl Client {
    fn devices(&self) -> Result<Vec<Device>> {
        crate::tracker::compatible()?;
        Ok(parse_devices(&self.run("", &["devices", "-l"])?))
    }
}
fn version(lines: &str, id: &str) -> Result<Option<u32>> {
    for line in lines.lines() {
        let mut fields = line.split_whitespace();
        let Some(name) = fields.next().and_then(|s| s.strip_prefix("package:")) else {
            return Err(format!("无法读取设备应用列表 · {line}"));
        };
        if name == id {
            return fields
                .find_map(|s| s.strip_prefix("versionCode:"))
                .and_then(|s| s.parse().ok())
                .map(Some)
                .ok_or("版本号读取失败".into());
        }
    }
    Ok(None)
}
fn allow_install(current: Option<u32>, target: u32) -> bool {
    current.is_none_or(|v| v < target)
}
fn install_ok(msg: &str) -> bool {
    msg.lines().any(|s| s.trim() == "Success")
        && !msg.contains("Failure")
        && !msg.contains("Error:")
}
fn sent(logs: &str) -> bool {
    logs.lines()
        .any(|l| l.contains("send binder to user app moe.shizuku.privileged.api in user "))
}
impl Client {
    fn installed(&self, s: &str, id: &str) -> Result<Option<u32>> {
        version(
            &self.run(
                s,
                &[
                    "shell",
                    "pm",
                    "list",
                    "packages",
                    "--user",
                    "current",
                    "--show-versioncode",
                    id,
                ],
            )?,
            id,
        )
    }
    fn path(&self, s: &str, id: &str) -> Result<String> {
        let output = self.run(s, &["shell", "pm", "path", "--user", "current", id])?;
        let p = output
            .lines()
            .find_map(|line| {
                line.strip_prefix("package:")
                    .filter(|p| p.ends_with("/base.apk"))
            })
            .ok_or("未找到安装路径")?;
        if !p.starts_with("/data/app/")
            || !p
                .bytes()
                .all(|b| b.is_ascii_alphanumeric() || b"/=+~.-_".contains(&b))
        {
            return Err("安装路径异常".into());
        }
        Ok(p.to_owned())
    }
    fn verify(&self, s: &str, id: &str, hash: &str) -> Result<()> {
        let apk = self.path(s, id)?;
        if self
            .run(s, &["shell", "sha256sum", &apk])?
            .split_whitespace()
            .next()
            != Some(hash)
        {
            return Err("APK 校验失败，请核对来源后重试。".into());
        }
        Ok(())
    }
    fn install(
        &self,
        s: &str,
        id: &str,
        pkg: releases::Package,
        expected: Option<u32>,
    ) -> Result<()> {
        let releases::Package {
            path: apk,
            code,
            hash,
        } = pkg;
        let current = self.installed(s, id)?;
        if current != expected || !allow_install(current, code) {
            return Err("安装状态已变化，请刷新后重试。".into());
        }
        let data = std::fs::read(&apk).map_err(|_| "APK 校验失败，请核对来源后重试。")?;
        if format!("{:x}", Sha256::digest(data)) != hash {
            return Err("APK 校验失败，请核对来源后重试。".into());
        }
        let msg = self.run(
            s,
            &[
                "install",
                "--no-incremental",
                "-r",
                apk.to_str().ok_or("路径编码错误")?,
            ],
        )?;
        if !install_ok(&msg) || self.installed(s, id)? != Some(code) {
            return Err(format!("安装未确认 · {msg}"));
        }
        self.verify(s, id, &hash)
    }

    fn pid(&self, s: &str) -> Result<String> {
        self.run(s, &["shell", "pidof", "shizuku_server"])
    }

    fn service(&self, s: &str) -> Result<&'static str> {
        let p = self.pid(s)?;
        if p.is_empty() {
            return Ok("off");
        }
        if p.parse::<u32>().is_err() {
            return Ok("unknown");
        }
        let logs = self
            .run(
                s,
                &[
                    "shell",
                    "logcat",
                    "-d",
                    &format!("--pid={p}"),
                    "-s",
                    "Service:I",
                ],
            )
            .unwrap_or_default();
        if sent(&logs) && self.pid(s)? == p {
            Ok("sent")
        } else {
            Ok("unknown")
        }
    }
    fn open(&self, s: &str, id: &str) -> Result<()> {
        let activity = if id == SHI {
            "moe.shizuku.privileged.api/moe.shizuku.manager.MainActivity"
        } else {
            "io.github.feidiechifan.nrfrnext/com.github.nrfr.MainActivity"
        };
        let msg = self.run(s, &["shell", "am", "start", "-W", "-n", activity])?;
        if !msg.lines().any(|l| l.trim() == "Status: ok") {
            return Err(format!("启动失败 · {msg}"));
        }
        Ok(())
    }
    fn refresh_manager(&self, s: &str) -> Result<()> {
        let focus = self.run(s, &["shell", "dumpsys window | grep mCurrentFocus"])?;
        if focus.contains("moe.shizuku.privileged.api/moe.shizuku.manager.MainActivity") {
            self.run(s, &["shell", "input", "keyevent", "KEYCODE_HOME"])?;
            thread::sleep(Duration::from_millis(600));
            self.open(s, SHI)?;
        }
        Ok(())
    }
    fn start(&self, s: &str, stage: &dyn Fn(&str)) -> Result<()> {
        let path = self.path(s, SHI)?;
        let dir = tempfile::tempdir().map_err(|_| "无法写入下载缓存。")?;
        let apk = dir.path().join("manager.apk");
        self.run(s, &["pull", &path, apk.to_str().ok_or("路径编码错误")?])?;
        releases::verify(std::fs::read(apk).map_err(|_| "无法读取设备应用列表")?, SHI)?;
        self.open(s, SHI)?;
        stage("管理器已打开，正在检查服务");
        std::thread::sleep(Duration::from_millis(450));
        if !self.pid(s)?.is_empty() {
            return Ok(());
        }
        if self.path(s, SHI)? != path {
            return Err("安装状态已变化，请刷新后重试。".into());
        }
        let result = self.run(
        s,
        &[
            "shell",
            r#"p=$(pm path moe.shizuku.privileged.api) && apk_path=${p#package:} && "$(dirname "$apk_path")"/lib/*/libshizuku.so"#,
        ],
    )?;
        if !result.contains("shizuku_starter exit with 0") && self.pid(s)?.is_empty() {
            return Err("Shizuku 服务启动失败，请重试。".into());
        }
        for _ in 0..12 {
            thread::sleep(Duration::from_millis(500));
            if self.service(s)? == "sent" {
                // Refresh a stale activity once. UI navigation cannot invalidate a running server.
                if let Err(err) = self.refresh_manager(s) {
                    eprintln!("Shizuku manager refresh: {err}");
                }
                return Ok(());
            }
        }
        if self.pid(s)?.is_empty() {
            Err("Shizuku 服务启动失败，请重试。".into())
        } else {
            Ok(())
        }
    }
    pub fn action(&self, s: &str, op: &str, req: Request) -> Result<Status> {
        if s.is_empty()
            || !self
                .devices()?
                .iter()
                .any(|d| d.serial == s && d.state == "device")
        {
            return Err("设备已离线或未授权，请重新连接并刷新。".into());
        }
        match op {
            "inspect" => (),
            "open" => self.open(s, NEXT)?,
            "manager" => self.open(s, SHI)?,
            "start" => self.start(s, req.stage)?,
            "next" | "shizuku" => {
                let (id, file, code, hash) = if op == "next" {
                    (
                        NEXT,
                        "nrfr-next.apk",
                        env!("NEXT_CODE").parse().unwrap(),
                        env!("NEXT_HASH"),
                    )
                } else {
                    (SHI, "shizuku.apk", SHI_CODE, SHI_HASH)
                };
                self.install(
                    s,
                    id,
                    releases::Package {
                        path: req.resources.join(file),
                        code,
                        hash: hash.into(),
                    },
                    None,
                )?;
            }
            "update" => {
                let current = self
                    .installed(s, NEXT)?
                    .ok_or("安装状态已变化，请刷新后重试。")?;
                let release = releases::latest(&releases::client(req.direct)?)?;
                if req.expected != Some(current)
                    || req.target.as_ref() != Some(&release.android)
                    || current >= release.code
                {
                    return Err("安装状态已变化，请刷新后重试。".into());
                }
                (req.stage)("正在下载并验证 APK");
                let pkg = release.download(&releases::client(false)?, req.cache, || {
                    if self.cancelled() {
                        Err(CANCEL.into())
                    } else {
                        Ok(())
                    }
                })?;
                (req.stage)("安装 Nrfr Next");
                self.install(s, NEXT, pkg, Some(current))?;
            }
            _ => return Err("未知操作".into()),
        }
        let next = self.installed(s, NEXT)?;
        let shizuku = self.installed(s, SHI)?;
        Ok(Status {
            next,
            shizuku,
            version: next
                .and_then(|_| self.run(s, &["shell", "dumpsys", "package", NEXT]).ok())
                .and_then(|info| {
                    info.lines()
                        .find_map(|l| l.trim().strip_prefix("versionName=").map(str::to_owned))
                }),
            service: if shizuku.is_some() {
                self.service(s)?
            } else {
                "off"
            },
        })
    }
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    #[ignore = "explicit authorized phone only"]
    fn phone_start() {
        let serial = env::var("NRFR_AUTHORIZED_PHONE").unwrap();
        let client = Client::begin(1);
        assert!(client.installed(&serial, SHI).unwrap().is_some());
        for _ in 0..2 {
            client.start(&serial, &|s| println!("{s}")).unwrap();
            println!("service {}", client.service(&serial).unwrap());
        }
    }

    #[test]
    #[ignore = "run alone from a test binary without bundled platform-tools"]
    fn external_sdk() {
        let sdk = PathBuf::from(env::var_os("ANDROID_HOME").unwrap());
        assert!(executable()
            .unwrap()
            .starts_with(sdk.join("platform-tools")));
        assert!(Client(0)
            .run("", &["version"])
            .unwrap()
            .contains("Android Debug Bridge"));
    }

    #[test]
    #[ignore = "explicit test emulator and prepared portable folder required"]
    fn portable_emulator() {
        let serial = env::var("NRFR_TEST_EMULATOR").unwrap();
        assert!(serial.starts_with("emulator-") && serial[9..].parse::<u16>().is_ok());
        let base = PathBuf::from(env::var_os("NRFR_TEST_BUNDLE").unwrap());
        assert!(BUNDLE.set(base.clone()).is_ok());
        assert!(executable().unwrap().starts_with(&base));
        let client = Client::begin(1);
        assert_eq!(
            client
                .run(&serial, &["shell", "getprop", "ro.kernel.qemu"])
                .unwrap()
                .trim(),
            "1"
        );
        let cache = PathBuf::from(env::var_os("TEST_CACHE").unwrap());
        let online = env::var("NRFR_TEST_UPGRADE").ok();
        let ops = if online.is_some() {
            vec!["update", "open"]
        } else {
            vec!["next", "shizuku", "manager", "start", "start", "open"]
        };
        for op in ops {
            let expected = client.installed(&serial, NEXT).unwrap();
            println!("{op}");
            let status = client
                .action(
                    &serial,
                    op,
                    Request {
                        resources: &base.join("resources"),
                        cache: &cache,
                        direct: true,
                        expected,
                        target: online.clone(),
                        stage: &|s| println!("{s}"),
                    },
                )
                .unwrap();
            println!("installed {:?}", status.version);
            assert!(status.next.is_some());
            if op == "start" {
                assert_eq!(status.service, "sent");
            }
        }
    }

    #[test]
    fn exact() {
        assert_eq!(
            version(
                "package:com.github.nrfr.root versionCode:7",
                "com.github.nrfr"
            )
            .unwrap(),
            None
        );
        assert_eq!(
            version(
                "package:a.debug versionCode:1\npackage:a versionCode:22",
                "a"
            )
            .unwrap(),
            Some(22)
        );
        assert!(version("package:a", "a").is_err());
    }
    #[test]
    fn states() {
        let d = parse_devices(
            "List of devices attached\nx unauthorized\ny offline\nz device model:Pixel_8",
        );
        assert_eq!(d.len(), 3);
        assert_eq!(d[2].model, "Pixel 8");
        assert_eq!(d[1].state, "offline");
    }
    #[test]
    fn updates() {
        assert!(allow_install(None, 8));
        assert!(allow_install(Some(7), 8));
        assert!(!allow_install(Some(9), 8));
        assert!(!allow_install(Some(8), 8));
    }
    #[test]
    fn failure() {
        assert!(!install_ok("Failure [INSTALL_FAILED]"));
        assert!(!install_ok(""));
        assert!(install_ok("Performing Streamed Install\nSuccess"));
    }
    #[test]
    fn delivery() {
        assert!(!sent("starting server..."));
        assert!(sent(
            "Service : send binder to user app moe.shizuku.privileged.api in user 0"
        ));
    }

    #[test]
    fn install_output() {
        assert_eq!(
            install_error("adb: failed to install file.apk: Failure [TEST]"),
            "安装失败 · TEST"
        );
        assert!(!install_error(
            "failed to install private.apk: User restriction prevents installing"
        )
        .contains("private"));
        assert!(phone_cancelled(
            "Failure [INSTALL_FAILED_ABORTED: user rejected]"
        ));
        assert!(phone_cancelled(
            "INSTALL_FAILED_USER_RESTRICTED: Install canceled by user"
        ));
        assert!(!phone_cancelled("INSTALL_FAILED_UPDATE_INCOMPATIBLE"));
    }
    #[test]
    fn child_fixture() {
        use std::io::Write;
        match std::env::var("NRFR_CHILD_FIXTURE").as_deref() {
            Ok("cancel") => {
                eprintln!("Failure [INSTALL_FAILED_ABORTED: canceled by user]");
                std::io::stderr().flush().unwrap()
            }
            Ok("success") => {
                println!("Success");
                return;
            }
            Ok("wait") => {
                println!("{}", "x".repeat(90000));
                eprintln!("{}", "y".repeat(90000))
            }
            _ => return,
        }
        thread::sleep(Duration::from_secs(12))
    }
    #[test]
    fn cancel_timeout_retry() {
        fn command(mode: &str) -> Command {
            let mut c = Command::new(std::env::current_exe().unwrap());
            c.args(["--exact", "adb::tests::child_fixture", "--nocapture"])
                .env("NRFR_CHILD_FIXTURE", mode);
            c
        }
        let args = ["install"];
        let deadline = Duration::from_secs(3);
        let start = std::time::Instant::now();
        let a = Client::begin(101);
        assert!(a
            .execute(&mut command("cancel"), &args, deadline)
            .unwrap_err()
            .contains("手机已取消"));
        let t = thread::spawn(|| {
            thread::sleep(Duration::from_millis(180));
            cancel(101)
        });
        assert_eq!(
            a.execute(&mut command("wait"), &args, deadline)
                .unwrap_err(),
            CANCEL
        );
        t.join().unwrap();
        let retry = Client::begin(102);
        cancel(101);
        assert!(install_ok(
            &retry
                .execute(&mut command("success"), &args, deadline)
                .unwrap()
        ));
        assert!(retry
            .execute(&mut command("wait"), &args, Duration::from_millis(200))
            .unwrap_err()
            .contains("超时"));
        assert!(start.elapsed() < Duration::from_secs(5));
    }
}
