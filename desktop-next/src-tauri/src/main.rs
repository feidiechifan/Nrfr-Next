#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]
mod adb;
mod releases;
mod tracker;
use std::sync::Arc;
#[tauri::command]
fn track(
    state: tauri::State<'_, Arc<tracker::Tracker>>,
    channel: tauri::ipc::Channel<tracker::Snapshot>,
) {
    state.inner().subscribe(channel);
}
use tauri::Manager;

#[tauri::command]
async fn devices() -> Result<Vec<adb::Device>, String> {
    tauri::async_runtime::spawn_blocking(adb::devices)
        .await
        .map_err(|e| e.to_string())?
}
#[tauri::command]
fn cancel(token: u64) {
    adb::cancel(token)
}
#[tauri::command]
async fn desktop_update(direct: bool) -> Result<releases::Release, String> {
    tauri::async_runtime::spawn_blocking(move || releases::latest(&releases::client(direct)?))
        .await
        .map_err(|e| e.to_string())?
}

#[derive(serde::Deserialize)]
struct ActionArgs {
    op: String,
    direct: bool,
    expected: Option<u32>,
    target: Option<String>,
}
#[tauri::command]
async fn action(
    token: u64,
    app: tauri::AppHandle,
    serial: String,
    args: ActionArgs,
    stage: tauri::ipc::Channel<String>,
) -> Result<adb::Status, String> {
    let resources = app
        .path()
        .resource_dir()
        .map_err(|e| e.to_string())?
        .join("resources");
    // Linux tarballs are relocatable. Tauri otherwise defaults to /usr/lib/<package>.
    #[cfg(target_os = "linux")]
    let resources = std::env::current_exe()
        .ok()
        .and_then(|exe| exe.parent().map(|p| p.join("resources")))
        .filter(|p| p.is_dir())
        .unwrap_or(resources);
    let cache = app
        .path()
        .app_cache_dir()
        .map_err(|e| e.to_string())?
        .join("apk");
    tauri::async_runtime::spawn_blocking(move || {
        adb::Client::begin(token).action(
            &serial,
            &args.op,
            adb::Request {
                resources: &resources,
                cache: &cache,
                direct: args.direct,
                expected: args.expected,
                target: args.target,
                stage: &|msg| {
                    let _ = stage.send(msg.into());
                },
            },
        )
    })
    .await
    .map_err(|e| e.to_string())?
}
const REPO: &str = include_str!("../../../app/src/main/res/raw/repository.txt");

#[tauri::command]
fn release_info() -> (&'static str, &'static str, &'static str, &'static str) {
    (
        REPO.trim(),
        env!("CARGO_PKG_VERSION"),
        std::env::consts::OS,
        std::env::consts::ARCH,
    )
}

fn release_url(version: &str) -> Result<String, String> {
    let parts: Vec<_> = version.split('.').collect();
    if parts.len() != 3
        || parts
            .iter()
            .any(|p| p.is_empty() || p.len() > 9 || !p.bytes().all(|b| b.is_ascii_digit()))
    {
        return Err("版本号无效".into());
    }
    Ok(format!(
        "https://github.com/{}/releases/tag/v{version}",
        REPO.trim()
    ))
}

#[tauri::command]
async fn open_release(version: String) -> Result<(), String> {
    launch(release_url(&version)?).await
}
#[tauri::command]
async fn release_notes(version: String, direct: bool) -> Result<String, String> {
    tauri::async_runtime::spawn_blocking(move || {
        releases::notes(&releases::client(direct)?, &version)
    })
    .await
    .map_err(|e| e.to_string())?
}
#[tauri::command]
async fn note_image(url: String, direct: bool) -> Result<tauri::ipc::Response, String> {
    tauri::async_runtime::spawn_blocking(move || {
        releases::image(&url, direct).map(tauri::ipc::Response::new)
    })
    .await
    .map_err(|e| e.to_string())?
}
#[tauri::command]
async fn note_link(url: String) -> Result<(), String> {
    let parsed = reqwest::Url::parse(&url).map_err(|_| "无法打开浏览器")?;
    if !matches!(parsed.scheme(), "http" | "https")
        || parsed.host_str().is_none()
        || !parsed.username().is_empty()
        || parsed.password().is_some()
    {
        return Err("无法打开浏览器".into());
    }
    launch(parsed.to_string()).await
}
async fn launch(url: String) -> Result<(), String> {
    tauri::async_runtime::spawn_blocking(move || {
        let launcher = if cfg!(windows) {
            "explorer.exe"
        } else if cfg!(target_os = "macos") {
            "/usr/bin/open"
        } else {
            "xdg-open"
        };
        let status = std::process::Command::new(launcher)
            .arg(url)
            .status()
            .map_err(|e| e.to_string())?;
        if status.success() || cfg!(windows) {
            Ok(())
        } else {
            Err("无法打开浏览器".into())
        }
    })
    .await
    .map_err(|e| e.to_string())?
}

fn main() {
    tauri::Builder::default()
        .manage(Arc::new(tracker::Tracker::default()))
        .on_window_event(|w, ev| {
            if matches!(ev, tauri::WindowEvent::Destroyed) {
                adb::shutdown();
                w.state::<Arc<tracker::Tracker>>().close();
            }
        })
        .setup(|app| {
            let _ = adb::BUNDLE.set(app.path().resource_dir()?);
            Ok(())
        })
        .invoke_handler(tauri::generate_handler![
            devices,
            action,
            track,
            cancel,
            desktop_update,
            release_info,
            release_notes,
            note_image,
            note_link,
            open_release
        ])
        .run(tauri::generate_context!())
        .expect("Nrfr Next");
}
