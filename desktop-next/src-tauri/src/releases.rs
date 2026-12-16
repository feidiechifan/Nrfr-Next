use crate::adb::{NEXT, SHI};
use apksig::{apk::apk_utils::ApkUtils, apk_verifier::Builder, util::data_source::SliceDataSource};
use reqwest::blocking::Client;
use serde::Deserialize;
use sha2::{Digest, Sha256};
use std::{
    io::{Read, Write},
    path::{Path, PathBuf},
    time::Duration,
};

type Result<T> = std::result::Result<T, String>;
const NETWORK: &str = "无法连接 GitHub，请检查网络或代理。";
const LIMIT: &str = "GitHub 请求已限流，请稍后重试。";
const INVALID: &str = "未找到匹配的正式发行包。";
const BAD: &str = "APK 校验失败，请核对来源后重试。";
const IO: &str = "无法写入下载缓存。";
const MAX: u64 = 150 * 1024 * 1024;

#[derive(Deserialize, Debug)]
struct Row {
    tag_name: String,
    published_at: Option<String>,
    draft: bool,
    prerelease: bool,
    body: Option<String>,
    assets: Vec<Asset>,
}
#[derive(Clone, Deserialize, Debug)]
struct Asset {
    id: u64,
    name: String,
    size: u64,
    digest: Option<String>,
    browser_download_url: String,
}
#[derive(Clone, Debug, serde::Serialize)]
pub struct Release {
    pub version: String,
    pub project: String,
    pub android: String,
    pub code: u32,
    #[serde(skip)]
    asset: Asset,
    #[serde(skip)]
    hash: String,
    #[serde(skip)]
    notes: Option<String>,
}

pub fn key(s: &str) -> Option<[u32; 3]> {
    let mut nums = s.split('.');
    let mut result = [0; 3];
    for n in &mut result {
        let p = nums.next()?;
        if p.len() > 9
            || !p.bytes().all(|c| c.is_ascii_digit())
            || (p.len() > 1 && p.starts_with('0'))
        {
            return None;
        }
        *n = p.parse().ok()?;
    }
    nums.next().is_none().then_some(result)
}
fn candidate(row: Row) -> Option<Release> {
    if row.draft || row.prerelease {
        return None;
    }
    let json = row
        .body
        .as_ref()?
        .split_once("<!-- nrfr-manifest ")?
        .1
        .split_once(" -->")?
        .0;
    let m: serde_json::Value = serde_json::from_str(json).ok()?;
    manifest(&m, Some(row))
}

// GitHub exposes the same signed-APK hashes on the Latest release even when the
// unauthenticated REST quota of a shared network is exhausted.
fn manifest(m: &serde_json::Value, row: Option<Row>) -> Option<Release> {
    let project = m["release"].as_str()?;
    let android = m["android"].as_str()?;
    let version = m["desktop"].as_str()?;
    let code = u32::try_from(m["versionCode"].as_u64()?).ok()?;
    if code == 0
        || row
            .as_ref()
            .is_some_and(|r| r.tag_name != format!("v{project}"))
        || m["bundledAndroid"] != android
        || key(android)? > key(project)?
        || key(version)? > key(project)?
    {
        return None;
    }
    let ext = if cfg!(target_os = "linux") {
        "tar.gz"
    } else {
        "zip"
    };
    let desktop = format!(
        "Nrfr-Next-Desktop-{version}-{}-{}.{ext}",
        std::env::consts::OS,
        std::env::consts::ARCH
    );
    let name = format!("Nrfr-Next-Android-{android}.apk");
    let hash = m["files"][&name].as_str()?;
    for file in [&desktop, &name] {
        let digest = m["files"][file].as_str()?;
        if digest.len() != 64 || !digest.bytes().all(|b| b.is_ascii_hexdigit()) {
            return None;
        }
        if let Some(row) = &row {
            let asset = row.assets.iter().find(|a| &a.name == file)?;
            if asset
                .digest
                .as_ref()
                .is_some_and(|s| s != &format!("sha256:{digest}"))
            {
                return None;
            }
        }
    }
    let url = format!(
        "https://github.com/{}/releases/download/v{project}/{name}",
        crate::REPO.trim()
    );
    // The desktop version cannot have appeared before its own release number.
    let notes = row
        .as_ref()
        .filter(|_| version == project)
        .and_then(|row| row.body.as_deref())
        .and_then(|body| body.split_once("<!-- nrfr-manifest "))
        .map(|(body, _)| body.trim().to_owned());
    let asset = if let Some(row) = row {
        if !row.assets.iter().any(|a| a.name == "release-manifest.json") {
            return None;
        }
        let asset = row.assets.into_iter().find(|a| a.name == name)?;
        if asset.browser_download_url != url {
            return None;
        }
        asset
    } else {
        Asset {
            name,
            id: 0,
            size: 0,
            digest: None,
            browser_download_url: url,
        }
    };
    Some(Release {
        project: project.into(),
        version: version.into(),
        android: android.into(),
        code,
        asset,
        hash: hash.into(),
        notes,
    })
}
#[cfg(test)]
fn select(rows: Vec<Row>) -> Result<Release> {
    rows.into_iter()
        .filter_map(candidate)
        .max_by_key(|r| key(&r.project))
        .ok_or(INVALID.into())
}

pub fn client() -> Result<Client> {
    let b = Client::builder()
        .user_agent("Nrfr-Next-Desktop")
        .https_only(true)
        .connect_timeout(Duration::from_secs(10))
        .timeout(Duration::from_secs(120))
        .redirect(reqwest::redirect::Policy::custom(|a| {
            if a.previous().len() < 5
                && a.url().scheme() == "https"
                && matches!(
                    a.url().host_str(),
                    Some(
                        "github.com"
                            | "release-assets.githubusercontent.com"
                            | "objects.githubusercontent.com"
                    )
                )
            {
                a.follow()
            } else {
                a.stop()
            }
        }));
    b.build().map_err(|_| NETWORK.into())
}
fn latest_manifest(c: &Client) -> Result<Release> {
    let url = format!(
        "https://github.com/{}/releases/latest/download/release-manifest.json",
        crate::REPO.trim()
    );
    let response = c
        .get(url)
        .timeout(Duration::from_secs(16))
        .send()
        .and_then(|r| r.error_for_status())
        .map_err(|_| LIMIT)?;
    let m = serde_json::from_reader(response.take(65536)).map_err(|_| INVALID)?;
    manifest(&m, None).ok_or(INVALID.into())
}

// Keep verified metadata (including the APK hash) in Rust. The UI cache only
// supplies a previous status while offline and cannot authorize a download.
#[derive(Default)]
struct Session {
    attempted: bool,
    valid: Option<Release>,
}
static SESSION: std::sync::Mutex<Session> = std::sync::Mutex::new(Session {
    attempted: false,
    valid: None,
});

impl Session {
    fn check(&mut self, manual: bool, fetch: impl FnOnce() -> Result<Release>) -> Result<Release> {
        if !manual && self.attempted {
            return self.valid.clone().ok_or_else(|| NETWORK.to_owned());
        }
        self.attempted = true;
        let mut release = fetch()?;
        if release.notes.is_none() {
            release.notes = self
                .valid
                .as_ref()
                .filter(|r| r.project == release.project && r.version == release.version)
                .and_then(|r| r.notes.clone());
        }
        self.valid = Some(release.clone());
        Ok(release)
    }
}

pub fn check(manual: bool) -> Result<Release> {
    SESSION
        .lock()
        .unwrap_or_else(|e| e.into_inner())
        .check(manual, || latest(&client()?))
}

pub fn phone_release() -> Result<Release> {
    let mut session = SESSION.lock().unwrap_or_else(|e| e.into_inner());
    // Explicit update after a failed cold check may retry the network.
    let retry = session.valid.is_none();
    session.check(retry, || latest(&client()?))
}

pub fn latest(c: &Client) -> Result<Release> {
    let url = format!(
        "https://api.github.com/repos/{}/releases/latest",
        crate::REPO.trim()
    );
    let res = c
        .get(url)
        .timeout(Duration::from_secs(18))
        .send()
        .map_err(|_| NETWORK)?;
    match res.status().as_u16() {
        403 | 429 => latest_manifest(c),
        200 => candidate(serde_json::from_reader(res.take(2 * 1024 * 1024)).map_err(|_| INVALID)?)
            .ok_or(INVALID.into()),
        status => Err(format!("{NETWORK} · HTTP {status}")),
    }
}

// Release notes belong to the first publication, even after APK-only repacks.
fn publication(row: Row, version: &str) -> Option<(String, String)> {
    let date = row.published_at.clone()?;
    let body = row
        .body
        .as_ref()?
        .split_once("<!-- nrfr-manifest ")?
        .0
        .trim()
        .to_owned();
    (candidate(row)?.version == version).then_some((date, body))
}

pub fn notes(c: &Client, version: &str) -> Result<String> {
    key(version).ok_or(INVALID)?;
    if let Some(body) = SESSION
        .lock()
        .unwrap_or_else(|e| e.into_inner())
        .valid
        .as_ref()
        .filter(|r| r.version == version)
        .and_then(|r| r.notes.clone())
    {
        return if body.is_empty() {
            Err("暂无版本公告".into())
        } else {
            Ok(body)
        };
    }
    let mut first = None;
    for page in 1.. {
        let url = format!(
            "https://api.github.com/repos/{}/releases?per_page=100&page={page}",
            crate::REPO.trim()
        );
        let res = c
            .get(url)
            .timeout(Duration::from_secs(18))
            .send()
            .map_err(|_| NETWORK)?;
        match res.status().as_u16() {
            200 => (),
            403 | 429 => return Err(LIMIT.into()),
            status => return Err(format!("{NETWORK} · HTTP {status}")),
        }
        let rows: Vec<Row> =
            serde_json::from_reader(res.take(16 * 1024 * 1024)).map_err(|_| INVALID)?;
        let last = rows.len() < 100;
        first = rows
            .into_iter()
            .filter_map(|row| publication(row, version))
            .chain(first)
            .min_by(|a, b| a.0.cmp(&b.0));
        if last {
            break;
        }
    }
    first
        .map(|(_, body)| body)
        .filter(|s| !s.is_empty())
        .ok_or("暂无版本公告".into())
}

fn trusted(url: &reqwest::Url) -> bool {
    url.scheme() == "https"
        && url.username().is_empty()
        && url.password().is_none()
        && url.port().is_none()
        && url.host_str().is_some_and(|h| {
            h == "github.com"
                || h.ends_with(".githubusercontent.com")
                || h == "github-production-user-asset-6210df.s3.amazonaws.com"
        })
}
pub fn image(source: &str) -> Result<Vec<u8>> {
    let mut url = reqwest::Url::parse(source).map_err(|_| INVALID)?;
    let builder = Client::builder()
        .redirect(reqwest::redirect::Policy::none())
        .timeout(Duration::from_secs(12));
    let c = builder.build().map_err(|_| NETWORK)?;
    for _ in 0..5 {
        if !trusted(&url) {
            return Err(INVALID.into());
        }
        let res = c.get(url.clone()).send().map_err(|_| NETWORK)?;
        if res.status().is_redirection() {
            let dest = res
                .headers()
                .get("location")
                .and_then(|h| h.to_str().ok())
                .ok_or(INVALID)?;
            url = url.join(dest).map_err(|_| INVALID)?;
            continue;
        }
        if res.status().as_u16() != 200 {
            return Err(NETWORK.into());
        }
        let mut bytes = Vec::new();
        const LIMIT: u64 = 6 * 1024 * 1024;
        res.take(LIMIT + 1)
            .read_to_end(&mut bytes)
            .map_err(|_| NETWORK)?;
        if bytes.len() as u64 > LIMIT {
            return Err(INVALID.into());
        }
        return Ok(bytes);
    }
    Err(INVALID.into())
}

pub fn verify(data: Vec<u8>, id: &str) -> Result<u32> {
    let pin = match id {
        SHI => "268b5590e868fb08bae7e0ac413564cd1ff88f5ccff74af9dbd0dc918e30db30",
        NEXT => "d82b62137983e37b89b4e821ee24f071e78d5e0c4204125c5eede0f46f73b869",
        _ => return Err(BAD.into()),
    };
    let src = SliceDataSource::new(data);
    let manifest = ApkUtils::get_android_manifest(&src).map_err(|_| BAD)?;
    let pkg =
        ApkUtils::get_package_name_from_binary_android_manifest(&manifest).map_err(|_| BAD)?;
    let code =
        ApkUtils::get_version_code_from_binary_android_manifest(&manifest).map_err(|_| BAD)?;
    if pkg.as_deref() != Some(id) || code <= 0 {
        return Err(BAD.into());
    }
    let result = Builder::new(Box::new(src))
        .set_min_checked_platform_version(26)
        .build()
        .verify()
        .map_err(|_| BAD)?;
    let [cert] = result.get_signer_certificates() else {
        return Err(BAD.into());
    };
    if !result.is_verified()
        || !(result.is_verified_using_v2_scheme() || result.is_verified_using_v3_scheme())
        || format!("{:x}", Sha256::digest(cert)) != pin
    {
        return Err(BAD.into());
    }
    Ok(code as u32)
}
pub struct Package {
    pub path: PathBuf,
    pub code: u32,
    pub hash: String,
}
impl Release {
    fn validate(&self, path: &Path) -> Result<Package> {
        let size = std::fs::metadata(path).map_err(|_| BAD)?.len();
        if size > MAX || (self.asset.size != 0 && size != self.asset.size) {
            return Err(BAD.into());
        }
        let data = std::fs::read(path).map_err(|_| BAD)?;
        let hash = format!("{:x}", Sha256::digest(&data));
        if self.hash != hash {
            return Err(BAD.into());
        }
        let code = verify(data, NEXT)?;
        if code != self.code {
            return Err(BAD.into());
        }
        Ok(Package {
            path: path.into(),
            code,
            hash,
        })
    }
    pub fn download(
        &self,
        c: &Client,
        dir: &Path,
        cancel: impl Fn() -> Result<()>,
    ) -> Result<Package> {
        let file = dir.join(&self.asset.name);
        if self.asset.size > MAX {
            return Err(BAD.into());
        }
        cancel()?;
        if let Ok(pkg) = self.validate(&file) {
            return Ok(pkg);
        }
        std::fs::create_dir_all(dir).map_err(|_| IO)?;
        let mut tmp = tempfile::NamedTempFile::new_in(dir).map_err(|_| IO)?;
        let mut res = match c.get(&self.asset.browser_download_url).send() {
            Ok(r) if r.status().is_success() => r,
            _ if self.asset.id == 0 => return Err(NETWORK.into()),
            _ => {
                cancel()?;
                let url = format!(
                    "https://api.github.com/repos/{}/releases/assets/{}",
                    crate::REPO.trim(),
                    self.asset.id
                );
                let response = c
                    .get(url)
                    .header("Accept", "application/octet-stream")
                    .send()
                    .map_err(|_| NETWORK)?;
                if !response.status().is_success() {
                    return Err(format!("{NETWORK} · HTTP {}", response.status().as_u16()));
                }
                response
            }
        };
        let mut buf = [0u8; 65536];
        let started = std::time::Instant::now();
        let mut total = 0;
        loop {
            cancel()?;
            if started.elapsed() > Duration::from_secs(150) {
                return Err(NETWORK.into());
            }
            let n = res.read(&mut buf).map_err(|_| NETWORK)?;
            if n == 0 {
                break;
            }
            total += n as u64;
            if total > MAX || (self.asset.size != 0 && total > self.asset.size) {
                return Err(BAD.into());
            }
            tmp.write_all(&buf[..n]).map_err(|_| IO)?;
        }
        let mut pkg = self.validate(tmp.path())?;
        tmp.persist(&file).map_err(|_| IO)?;
        pkg.path = file;
        Ok(pkg)
    }
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn versions() {
        assert!(key("2.10.0") > key("2.9.0"));
        assert!(key("2.0.1-beta").is_none());
        let row = |version: &str, draft: bool, pre: bool| {
            let ext = if cfg!(target_os = "linux") {
                "tar.gz"
            } else {
                "zip"
            };
            let desktop = format!(
                "Nrfr-Next-Desktop-{version}-{}-{}.{ext}",
                std::env::consts::OS,
                std::env::consts::ARCH
            );
            let name = format!("Nrfr-Next-Android-{version}.apk");
            let m = serde_json::json!({"release":version,"android":version,"versionCode":12,"desktop":version,"bundledAndroid":version,
                "files":{(desktop.clone()):"a".repeat(64),(name.clone()):"b".repeat(64)}});
            let assets = [desktop, name, "release-manifest.json".to_string()]
                .into_iter()
                .map(|name| Asset {
                    browser_download_url: format!(
                        "https://github.com/{}/releases/download/v{version}/{name}",
                        crate::REPO.trim()
                    ),
                    name,
                    id: 1,
                    size: 32,
                    digest: None,
                })
                .collect();
            Row {
                tag_name: format!("v{version}"),
                published_at: Some("2026-12-15T00:00:00Z".into()),
                draft,
                prerelease: pre,
                body: Some(format!("<!-- nrfr-manifest {m} -->")),
                assets,
            }
        };
        let result = select(vec![
            row("2.10.0", false, false),
            row("2.9.0", false, false),
            row("3.0.0", true, false),
            row("4.0.0", false, true),
        ])
        .unwrap();
        assert_eq!(result.android, "2.10.0");
        assert_eq!(result.version, "2.10.0");
        let repack = || {
            let mut item = row("2.0.2", false, false);
            item.body = Some(
                item.body
                    .unwrap()
                    .replace(r#""desktop":"2.0.2""#, r#""desktop":"2.0.1""#)
                    .replace("Desktop-2.0.2", "Desktop-2.0.1"),
            );
            for a in &mut item.assets {
                a.name = a.name.replace("Desktop-2.0.2", "Desktop-2.0.1");
            }
            item.published_at = Some("2026-12-17T00:00:00Z".into());
            item
        };
        let mut session = Session::default();
        let first = candidate(row("2.0.1", false, false)).unwrap();
        assert!(first.notes.is_some());
        session.check(false, || Ok(first)).unwrap();
        session
            .check(false, || panic!("duplicate automatic request"))
            .unwrap();
        assert!(session.check(true, || Err(NETWORK.into())).is_err());
        assert_eq!(
            session
                .check(false, || panic!("lost cache"))
                .unwrap()
                .project,
            "2.0.1"
        );
        let current = session
            .check(true, || Ok(candidate(repack()).unwrap()))
            .unwrap();
        assert!(current.notes.is_none());
        let mut offline = Session::default();
        assert!(offline.check(false, || Err(NETWORK.into())).is_err());
        assert!(offline
            .check(false, || panic!("retried automatic request"))
            .is_err());
        assert_eq!(current.version, "2.0.1");
        assert_eq!(current.project, "2.0.2");
        let mut original = row("2.0.1", false, false);
        original.body = Some(format!("first\n{}", original.body.unwrap()));
        let first = [repack(), original]
            .into_iter()
            .filter_map(|x| publication(x, "2.0.1"))
            .min()
            .unwrap();
        assert_eq!(first.1, "first");
        assert!(publication(row("2.0.1", true, false), "2.0.1").is_none());
        assert!(!trusted(
            &reqwest::Url::parse("https://github.com.evil.example/a").unwrap()
        ));
    }
    #[test]
    #[ignore = "live notes"]
    fn real_notes() {
        let c = client().unwrap();
        let rel = latest(&c).unwrap();
        let body = notes(&c, &rel.version).unwrap();
        assert!(body.contains("## English") && !body.contains("nrfr-manifest"));
        let url = body
            .split_once("src=\"")
            .unwrap()
            .1
            .split('"')
            .next()
            .unwrap();
        assert!(image(url).unwrap().len() > 1000);
    }
    #[test]
    #[ignore = "live public downloads"]
    fn live() {
        let c = client().unwrap();
        let mut r = latest(&c).unwrap();
        println!("Desktop {} / Android {}", r.version, r.android);
        let dir = PathBuf::from(std::env::var_os("TEST_CACHE").unwrap());
        let pkg = r.download(&client().unwrap(), &dir, || Ok(())).unwrap();
        println!("{} {}", pkg.code, pkg.hash);
        assert!(verify(std::fs::read(&pkg.path).unwrap(), SHI).is_err());
        r.hash = "0".repeat(64);
        assert!(r.validate(&pkg.path).is_err());
    }
}
