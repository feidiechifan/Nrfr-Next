import { choices, rememberLanguage, resolveLanguage, savedLanguage, translator, type Message, type Translate } from "./i18n";
import { useState, useEffect, useRef } from "react";
import { createRoot } from "react-dom/client";
import { Channel, invoke } from "@tauri-apps/api/core";
import "./style.css";
import { offerUpdate, type Release } from "./releases";
import { UpdateButton } from "./UpdateButton";
import badge from "./art/next_art.png";
import art from "./art/nrfr_miuix_b.webp";

type Device = { serial: string; model: string; state: string };
type Status = {
  next: number | null;
  shizuku: number | null;
  version: string | null;
  service: "off" | "unknown" | "sent";
};
const jobs: Record<string, Message> = {
  inspect: "检查设备",
  next: "安装 Nrfr Next", shizuku: "正在安装 Shizuku",
  update: "正在检查…", manager: "打开 Shizuku",
  start: "启动并检查服务",
  open: "打开 Nrfr Next",
};
function Icon({ kind }: { kind: string }) {
  const paths: Record<string, string> = {
    refresh: "M20 11a8 8 0 1 0 -2 6 M20 5v6h-6",
    phone: "M7 2h10q2 0 2 2v16q0 2-2 2H7q-2 0-2-2V4q0-2 2-2 M11 18h2",
    bolt: "M14 2 4 14h7l-1 8 10-12h-7z",
    arrow: "M5 12h14m-6-6 6 6-6 6",
    check: "M4 12l5 5L20 6",
  };
  return (
    <svg
      width="21"
      height="21"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.9"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <path d={paths[kind]} />
    </svg>
  );
}
function deviceLabel(d: Device, t: Translate) {
  const state =
    d.state === "device"
      ? "已连接"
      : d.state === "unauthorized"
        ? "待授权"
        : d.state === "offline"
          ? "离线"
          : "不可用";
  return [d.model === d.serial ? "" : d.model, d.serial, t(state)]
    .filter(Boolean)
    .join(" · ");
}

function DevicePicker({
  t,
  list,
  serial,
  locked,
  choose,
}: {
  t: Translate;
  list: Device[];
  serial: string;
  locked: boolean;
  choose: (id: string) => void;
}) {
  const [open, setOpen] = useState(false);
  const box = useRef<HTMLDivElement>(null);
  const trigger = useRef<HTMLButtonElement>(null);
  const selected = list.find((d) => d.serial === serial);
  useEffect(() => {
    if (!open) return;
    function outside(event: PointerEvent) {
      if (!box.current?.contains(event.target as Node)) setOpen(false);
    }
    document.addEventListener("pointerdown", outside);
    return () => document.removeEventListener("pointerdown", outside);
  }, [open]);
  useEffect(() => {
    if (locked) setOpen(false);
  }, [locked]);
  function close() {
    setOpen(false);
    trigger.current?.focus();
  }
  return (
    <div
      ref={box}
      className="picker"
      onContextMenu={(event) => {
        // Keep secondary clicks inside the picker, including on swapped-button mice.
        event.preventDefault();
        const button = (event.target as Element).closest("button");
        if (button && !button.disabled) button.click();
      }}
      onBlur={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget)) setOpen(false);
      }}
      onKeyDown={(e) => {
        if (e.key === "Escape" && open) {
          e.preventDefault();
          close();
          return;
        }
        if (e.key !== "ArrowDown" && e.key !== "ArrowUp") return;
        e.preventDefault();
        const dir = e.key === "ArrowDown" ? 1 : -1;
        setOpen(true);
        requestAnimationFrame(() => {
          const items = Array.from(
            box.current?.querySelectorAll<HTMLButtonElement>(
              '[role="option"]:enabled',
            ) ?? [],
          );
          if (!items.length) return;
          const i = items.indexOf(document.activeElement as HTMLButtonElement);
          const start = dir === 1 ? 0 : items.length - 1;
          items[
            i < 0 ? start : (i + dir + items.length) % items.length
          ].focus();
        });
      }}
    >
      <button
        type="button"
        ref={trigger}
        aria-label={t("选择设备")}
        aria-haspopup="listbox"
        aria-controls={open ? "devices" : undefined}
        aria-expanded={open}
        disabled={locked}
        onClick={() => setOpen((value) => !value)}
      >
        <span>
          {selected
            ? deviceLabel(selected,t)
            : list.length
              ? t("选择设备")
              : t("未连接设备")}
        </span>
        <svg width="16" height="16" viewBox="0 0 16 16" aria-hidden="true">
          <path
            d={open ? "M3 10l5-5 5 5" : "M3 6l5 5 5-5"}
            fill="none"
            stroke="currentColor"
            strokeWidth="1.7"
          />
        </svg>
      </button>
      {open && (
        <div id="devices" role="listbox" aria-label={t("设备列表")}>
          {!list.length && (
            <button role="option" aria-selected={false} disabled>
              {t("暂无设备，请连接手机并开启 USB 调试")}
            </button>
          )}
          {list.map((d) => (
            <button
              type="button"
              key={d.serial}
              role="option"
              aria-selected={serial === d.serial}
              disabled={d.state !== "device"}
              onClick={() => {
                close();
                choose(d.serial);
              }}
            >
              <span>{deviceLabel(d,t)}</span>
              {serial === d.serial && <Icon kind="check" />}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
function App() {
  const [language, setLanguage] = useState(savedLanguage);
  const [system, setSystem] = useState(navigator.language);
  const locale = resolveLanguage(language, system);
  const { t, error: translateError } = translator(locale);
  useEffect(() => {
    const sync = () => setSystem(navigator.language);
    window.addEventListener("languagechange", sync);
    return () => window.removeEventListener("languagechange", sync);
  }, []);
  useEffect(() => { document.documentElement.lang = locale; }, [locale]);
  const [list, setList] = useState<Device[]>([]),
    [serial, select] = useState(""),
    [status, setStatus] = useState<Status>();
  const [busy, setBusy] = useState<Message | "">(""),
    [error, setError] = useState(""),
    [note, setNote] = useState<Message | "">("");
  const current = useRef("");
  const preferred = useRef("");
  const epoch = useRef(Date.now());
  const [installing, setInstalling] = useState("");
  function cancel() {
    void invoke("cancel", { token: epoch.current }).catch((e) =>
      setError(String(e)),
    );
  }
  const updates = useRef(0);
  const [release, setRelease] = useState<Release>();
  const [retry, setRetry] = useState("");
  async function task(op: string, id = current.current, direct=false) {
    setRetry("");
    const token = ++epoch.current;
    updates.current++;
    setInstalling(op === "next" || op === "shizuku" || op === "update" ? op : "");
    setError("");
    setNote("");
    setBusy(jobs[op]);
    if (op === "inspect") {
      preferred.current = id;
      current.current = id;
      select(id);
      setStatus(undefined);
    }
    try {
      const stage = new Channel<Message>();
      stage.onmessage = msg => { if (token === epoch.current) setBusy(msg); };
      const expected = status?.next ?? null;
      const args = { op, direct, expected, target: op==="update" ? offerUpdate(expected,release) : null };
      const data = await invoke<Status>("action", { token, serial: id, args, stage });
      if (token !== epoch.current) return;
      setStatus(data);
      if (op === "start") {
        setNote(data.service === "sent" ? "Shizuku 服务已启动。" : "已有进程 · 请在手机确认服务状态");
      } else if (op === "open" || op === "manager") {
        setNote(op === "open" ? "已在设备上打开 Nrfr Next。" : "已打开 Shizuku。");
      } else if (op !== "inspect") {
        setNote("安装完成，版本和 APK 校验通过。");
      }
    } catch (e) {
      if (token === epoch.current) {
        setError(String(e));
        if (String(e).includes("GitHub")) setRetry(op);
      }
    } finally {
      if (token === epoch.current) {
        setBusy("");
        setInstalling("");
      }
    }
  }
  function update(devices: Device[], reason = "", force = false) {
    updates.current++;
    setList(devices);
    const online = devices.filter((d) => d.state === "device");
    const previous = current.current;
    if (previous && online.some((d) => d.serial === previous)) {
      if (force) void task("inspect", previous);
      return;
    }
    if (previous) cancel();
    setRetry(""); setNote("");
    epoch.current++;
    setInstalling("");
    setStatus(undefined);
    setBusy("");
    select("");
    current.current = "";
    setError(reason);
    if (reason) return;
    if (
      preferred.current &&
      online.some((d) => d.serial === preferred.current)
    ) {
      void task("inspect", preferred.current);
      return;
    }
    if (!devices.length) preferred.current = "";
    if (online.length === 1 && !preferred.current) {
      void task("inspect", online[0].serial);
      return;
    }
    setNote(
      online.length
        ? "请选择已授权的目标设备。"
        : devices.some((d) => d.state === "unauthorized")
          ? "请在手机上允许 USB 调试。"
          : devices.length
            ? "设备离线，请检查连接。"
            : "请连接手机并开启 USB 调试。若已开启仍未识别，请在手机的 USB 用途中选择“文件传输”。",
    );
  }
  async function refresh() {
    const before = ++updates.current;

    try {
      const devices = await invoke<Device[]>("devices");
      if (before === updates.current) update(devices, "", true);
    } catch (e) {
      if (before === updates.current) update([], String(e));
    }
  }
  useEffect(() => {
    const channel = new Channel<{ devices: Device[]; error: string }>();
    let active = true;
    channel.onmessage = ({ devices, error }) => {
      if (active) update(devices, error);
    };
    invoke("track", { channel }).catch((e) => {
      if (active) update([], String(e));
    });
    return () => {
      active = false;
    };
  }, []);
  const next = status?.next,
    shi = status?.shizuku,
    service = status?.service;
  const ready = service === "sent";
  function installButton(op:string, label:string) {
    const active = installing === op;
    return <button className={op==="next" ? "" : "soft"}
      disabled={!!busy && !active} onClick={() => active ? cancel() : task(op)}>
      {active ? t("取消安装") : label}
    </button>;
  }
  const offer = offerUpdate(next,release);
  return (
    <main>
      <header>
        <img src={badge} alt="" />
        <strong>Nrfr Next</strong>
        <span>{t("桌面助手")}</span>
        <UpdateButton locale={locale} onRelease={setRelease} />
        <div className="language-picker">
          <select className="language" aria-label={t("语言")} value={language}
            onChange={event => {
              const choice = choices.find(c => c === event.target.value);
              if (choice) { setLanguage(choice); rememberLanguage(choice); }
            }}>
            <option value="system">{t("跟随系统")}</option>
            <option value="zh-CN">简体中文</option>
            <option value="zh-TW">繁體中文</option>
            <option value="en">English</option>
            <option value="ja">日本語</option>
          </select>
        </div>
      </header>
      <section className="hero">
        <img src={art} alt="" />
        <div>
          <div className="kicker">ANDROID · ADB</div>
          <h1>{t("连接你的设备")}</h1>
          <p>{t("已有 Root 权限？安装后直接打开应用即可。")}</p>
        </div>
      </section>
      <section className="device">
        <Icon kind="phone" />
        <DevicePicker
          t={t}
          list={list}
          serial={serial}
          locked={!!busy && busy !== jobs.inspect}
          choose={(id) => void task("inspect", id)}
        />
        <button className="plain" onClick={refresh} disabled={!!busy}>
          <Icon kind="refresh" />
          {t("刷新")}
        </button>
      </section>
      <section className="panel">
        <article>
          <img src={badge} alt="" />
          <div>
            <b>Nrfr Next</b>
            <p>
              {!status
                ? t("等待设备检查")
                : !next
                  ? t("尚未安装")
                  : status.version ? t("已安装 · {v}",status.version) : t("已安装 · 版本代码 {v}", String(next))}
            </p>
          </div>
          {status && !next && installButton("next",t("安装 {v}","Nrfr Next"))}
          {offer && installButton("update",t("更新 {v}",offer))}
          {!!next && (
            <button disabled={!!busy} onClick={() => task("open")}>
              {t("打开应用")} <Icon kind="arrow" />
            </button>
          )}
        </article>
        <article>
          <i>
            <Icon kind="bolt" />
          </i>
          <div>
            <b>Shizuku</b> <em>{t("可选")}</em>
            <p>
              {!status
                ? t("适用于无 Root 的设备")
                : !shi
                  ? t("尚未安装")
                  : ready
                    ? t("服务已运行 · 授权请在手机上确认")
                    : service === "unknown"
                      ? t("已有进程 · 请在手机确认服务状态")
                      : t("已安装 · 服务未启动")}
            </p>
          </div>
          {status && !shi && installButton("shizuku",t("安装 Shizuku"))}
          {!!shi && <button className="soft" disabled={!!busy} onClick={() => task("manager")}>{t("打开应用")}</button>}
          {!!shi && service === "off" && (
            <button
              className="soft"
              disabled={!!busy}
              onClick={() => task("start")}
            >
              {t("启动服务")}
            </button>
          )}
          {ready && (
            <span className="ok">
              <Icon kind="check" />
              {t("已启动")}
            </span>
          )}
        </article>
      </section>
      <footer role="status" className={error ? "error" : ""}>
        {busy ? (
          <>
            <span className="spin" />
            {t(busy)}…
          </>
        ) : (
          translateError(error) || t(note || "使用 Shizuku 时，请在手机上选择该模式并允许授权。")
        )}
        {!!retry && !busy && <button className="soft" onClick={()=>task(retry,current.current,true)}>{t("直连查询")}</button>}
      </footer>
    </main>
  );
}
// Suppress WebView browser commands without swallowing the device picker's own handler.
window.addEventListener("contextmenu", (event) => event.preventDefault(), true);
createRoot(document.getElementById("root")!).render(<App />);
