use crate::adb::{self, Device};
use serde::Serialize;
use std::{
    io::{ErrorKind, Read, Write},
    net::{Shutdown, SocketAddr, TcpStream},
    sync::{
        atomic::{AtomicBool, Ordering},
        Arc, Mutex,
    },
    thread,
    time::Duration,
};
use tauri::ipc::Channel;

#[derive(Clone, Serialize, Default)]
pub struct Snapshot {
    devices: Vec<Device>,
    error: String,
}
#[derive(Default)]
struct State {
    listener: Option<Channel<Snapshot>>,
    current: Option<Snapshot>,
    socket: Option<TcpStream>,
}
#[derive(Default)]
pub struct Tracker {
    state: Mutex<State>,
    stop: AtomicBool,
}

// The bundled client uses ADB protocol 41. Never let it replace an older server.
fn address() -> Result<SocketAddr, String> {
    let port = match std::env::var("ADB_SERVER_SOCKET") {
        Ok(socket) => socket
            .strip_prefix("tcp:127.0.0.1:")
            .or_else(|| socket.strip_prefix("tcp:localhost:"))
            .or_else(|| socket.strip_prefix("tcp:").filter(|p| !p.contains(':')))
            .ok_or("仅支持本机 TCP ADB 服务")?
            .to_owned(),
        Err(_) => std::env::var("ANDROID_ADB_SERVER_PORT").unwrap_or_else(|_| "5037".into()),
    };
    if let Ok(host) = std::env::var("ANDROID_ADB_SERVER_ADDRESS") {
        if !matches!(host.as_str(), "localhost" | "127.0.0.1") {
            return Err("请使用本机 ADB 服务".into());
        }
    }
    Ok(SocketAddr::from((
        [127, 0, 0, 1],
        port.parse::<u16>().map_err(|_| "ADB 端口无效")?,
    )))
}
fn frame(r: &mut impl Read) -> Result<String, String> {
    let mut header = [0; 4];
    r.read_exact(&mut header).map_err(|_| "ADB 服务已断开")?;
    let len = usize::from_str_radix(std::str::from_utf8(&header).map_err(|_| "ADB 帧无效")?, 16)
        .map_err(|_| "ADB 长度无效")?;
    let mut buf = vec![0; len];
    r.read_exact(&mut buf).map_err(|_| "设备列表不完整")?;
    Ok(String::from_utf8_lossy(&buf).into_owned())
}
fn request(stream: &mut TcpStream, name: &str) -> Result<(), String> {
    let t = Some(Duration::from_secs(3));
    stream.set_read_timeout(t).map_err(|e| e.to_string())?;
    stream.set_write_timeout(t).map_err(|e| e.to_string())?;
    write!(stream, "{:04x}{}", name.len(), name).map_err(connection_error)?;
    let mut reply = [0; 4];
    stream
        .read_exact(&mut reply)
        .map_err(|_| "ADB 服务无响应")?;
    match &reply {
        b"OKAY" => Ok(()),
        b"FAIL" => Err(frame(stream)?),
        _ => Err("ADB 端口响应异常".into()),
    }
}
fn connection_error(e: std::io::Error) -> String {
    match e.kind() {
        ErrorKind::TimedOut | ErrorKind::WouldBlock => "连接本机 ADB 服务超时",
        ErrorKind::ConnectionRefused => "本机 ADB 服务未接受连接",
        ErrorKind::ConnectionReset | ErrorKind::ConnectionAborted | ErrorKind::BrokenPipe => {
            "ADB 服务已断开"
        }
        _ => "无法连接本机 ADB 服务",
    }
    .into()
}

fn connect(addr: SocketAddr) -> std::io::Result<TcpStream> {
    // On Windows a refused loopback connection can take over two seconds.
    TcpStream::connect_timeout(&addr, Duration::from_secs(5))
}

fn probe(mut dial: impl FnMut() -> std::io::Result<TcpStream>) -> Result<bool, String> {
    // A timeout alone is never permission to start another server.
    let result = match dial() {
        Err(e) if matches!(e.kind(), ErrorKind::TimedOut | ErrorKind::WouldBlock) => dial(),
        other => other,
    };
    let mut s = match result {
        Ok(s) => s,
        Err(e) if e.kind() == ErrorKind::ConnectionRefused => return Ok(false),
        Err(e) => return Err(connection_error(e)),
    };
    request(&mut s, "host:version")?;
    if frame(&mut s)? != "0029" {
        return Err("已有 ADB 服务协议不兼容，已保留该服务。".into());
    }
    Ok(true)
}

pub fn ensure_server() -> Result<(), String> {
    // Manual refresh and the device watcher can race during first launch.
    static START: Mutex<()> = Mutex::new(());
    let _guard = START.lock().unwrap_or_else(|e| e.into_inner());
    let addr = address()?;
    if !probe(|| connect(addr))? {
        adb::start_server()?;
        if !probe(|| connect(addr))? {
            return Err("本机 ADB 服务未接受连接".into());
        }
    }
    Ok(())
}
impl Tracker {
    pub fn subscribe(self: &Arc<Self>, channel: Channel<Snapshot>) {
        let mut state = self.state.lock().unwrap();
        let first = state.listener.is_none();
        if let Some(data) = &state.current {
            let _ = channel.send(data.clone());
        }
        state.listener = Some(channel);
        if first {
            let tracker = self.clone();
            thread::spawn(move || tracker.watch());
        }
    }
    pub fn close(&self) {
        self.stop.store(true, Ordering::Release);
        if let Some(s) = self.state.lock().unwrap().socket.take() {
            let _ = s.shutdown(Shutdown::Both);
        }
    }
    fn publish(&self, data: Snapshot) {
        let mut state = self.state.lock().unwrap();
        state.current = Some(data.clone());
        if let Some(channel) = &state.listener {
            let _ = channel.send(data);
        }
    }
    fn watch(&self) {
        while !self.stop.load(Ordering::Acquire) {
            if let Err(reason) = self.session() {
                self.state.lock().unwrap().socket = None;
                if self.stop.load(Ordering::Acquire) {
                    break;
                }
                self.publish(Snapshot {
                    devices: vec![],
                    error: format!("{reason} · 正在重新连接"),
                });
                thread::sleep(Duration::from_secs(2));
            }
        }
    }
    fn session(&self) -> Result<(), String> {
        ensure_server()?;
        let mut s = connect(address()?).map_err(connection_error)?;
        request(&mut s, "host:track-devices-l")?;
        self.state.lock().unwrap().socket = Some(s.try_clone().map_err(|e| e.to_string())?);
        while !self.stop.load(Ordering::Acquire) {
            let text = frame(&mut s)?;
            s.set_read_timeout(None).map_err(|e| e.to_string())?;
            self.publish(Snapshot {
                devices: adb::parse_devices(&text),
                error: String::new(),
            });
        }
        Ok(())
    }
}
#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn timeout_is_not_absence() {
        let mut errors = [ErrorKind::TimedOut, ErrorKind::ConnectionRefused].into_iter();
        assert!(!probe(|| Err(errors.next().unwrap().into())).unwrap());
        assert_eq!(
            probe(|| Err(ErrorKind::TimedOut.into())).unwrap_err(),
            "连接本机 ADB 服务超时"
        );
        assert!(probe(|| Err(ErrorKind::PermissionDenied.into())).is_err());
    }

    #[test]
    fn reuse_only_compatible_servers() {
        for version in [b"0029", b"0028"] {
            let listener = std::net::TcpListener::bind("127.0.0.1:0").unwrap();
            let addr = listener.local_addr().unwrap();
            let server = thread::spawn(move || {
                let (mut s, _) = listener.accept().unwrap();
                let mut request = [0; 16];
                s.read_exact(&mut request).unwrap();
                assert_eq!(&request, b"000chost:version");
                s.write_all(b"OKAY0004").unwrap();
                s.write_all(version).unwrap();
            });
            let result = probe(|| connect(addr));
            server.join().unwrap();
            if version == b"0029" {
                assert!(result.unwrap());
            } else {
                assert!(result.is_err());
            }
        }
    }
    #[test]
    fn snapshots() {
        let mut r = &b"0009a\tdevice\n0000000aa\toffline\n"[..];
        assert_eq!(frame(&mut r).unwrap(), "a\tdevice\n");
        assert_eq!(frame(&mut r).unwrap(), "");
        assert_eq!(frame(&mut r).unwrap(), "a\toffline\n");
        assert!(frame(&mut &b"ffffabc"[..]).is_err());
        assert!(frame(&mut &b"xxxx"[..]).is_err());
    }
}
