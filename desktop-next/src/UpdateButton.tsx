import type { Message, Translate } from "./i18n";
import { useEffect, useRef, useState } from "react";
import { invoke } from "@tauri-apps/api/core";
import { fetchRelease, newer, updateStore, type Info, type Release } from "./releases";

export function UpdateButton({t}: {t: Translate}) {
  const [info, setInfo] = useState<Info>();
  const [latest, setLatest] = useState<Release | null>(null);
  const [error, setError] = useState<Message | "">("");
  const [busy, setBusy] = useState(false);
  const [open, setOpen] = useState(false);
  const dialog = useRef<HTMLDialogElement>(null);
  const running = useRef(false);
  const available = latest && info && newer(latest.version, info[1]);

  async function check(target: Info, manual: boolean) {
    if (manual) setOpen(true);
    if (running.current) return;
    running.current = true;
    setBusy(true);
    setError("");
    try {
      const store = updateStore(localStorage, target);
      store.start(Date.now());
      const result = await fetchRelease(target);
      store.save(result);
      setLatest(result);
      if (!manual && result && newer(result.version, target[1]) && store.unseen(result.version)) setOpen(true);
    } catch {
      setError("暂时无法检查更新，请稍后重试。已保存的版本信息可能过期。");
    } finally {
      running.current = false;
      setBusy(false);
    }
  }
  useEffect(() => {
    invoke<Info>("release_info").then(target => {
      setInfo(target);
      const store = updateStore(localStorage, target);
      const saved = store.cached();
      setLatest(saved);
      if (store.due(Date.now())) void check(target, false);
      else if (saved && newer(saved.version, target[1]) && store.unseen(saved.version)) setOpen(true);
    }).catch(() => setError("无法读取版本信息"));
  }, []);
  useEffect(() => {
    if (!open) return;
    if (!dialog.current?.open) dialog.current?.showModal();
    if (available && info && latest) updateStore(localStorage, info).seen(latest.version);
  }, [open, available, latest, info]);

  return <>
    <button className="version" onClick={() => info && !available ? check(info, true) : setOpen(true)}>
      {info && "v" + info[1]} · {available ? t("查看更新") : t("检查更新")}{available && <b>●</b>}
    </button>
    <dialog className="updates" ref={dialog} onClose={() => setOpen(false)}>
      <strong>{available ? t("发现新版本") : t("桌面助手更新")}</strong>
      <p>{t("当前版本")} {info?.[1]}　{t("最新版本")} {latest?.version ?? "—"}</p>
      {busy ? <p>{t("正在检查…")}</p> : error ? <p className="error">{t(error)}</p> : !available && <p>{t("暂无新版本")}</p>}
      {latest && <pre>{latest.notes || t("暂无更新说明")}</pre>}
      <div>
        <button className="sub" onClick={() => dialog.current?.close()}>{t("关闭")}</button>
        <button className="sub" disabled={busy} onClick={() => info && check(info, true)}>{t("检查更新")}</button>
        {available && <button onClick={() => invoke("open_release", {version: latest.version})
          .catch(() => setError("无法打开浏览器"))}>{t("前往 GitHub 下载")}</button>}
      </div>
    </dialog>
  </>;
}
