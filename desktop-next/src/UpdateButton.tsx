import { Notes } from "./ReleaseNotes";
import type { Locale } from "./i18n";
import { translator } from "./i18n";
import { useEffect, useRef, useState } from "react";
import { invoke } from "@tauri-apps/api/core";
import { newer, updateStore, type Release, type Info } from "./releases";

export function UpdateButton({locale, onRelease}: {locale: Locale; onRelease:(release:Release)=>void}) {
  const {t,error: translate} = translator(locale);
  const [info, setInfo] = useState<Info>();
  const [release, setRelease] = useState<Release>();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [notes,setNotes] = useState("");
  const [route,setRoute] = useState(false);
  const dialog = useRef<HTMLDialogElement>(null);
  const running = useRef(false);
  const latest = release?.version ?? "";
  const available = info && newer(latest, info[1]);

  function apply(result: Release) {
    setRelease(result);
    onRelease(result);
  }
  async function check(manual: boolean, direct = false) {
    if (manual && !dialog.current?.open) dialog.current?.showModal();
    if (running.current) return;
    setNotes("");
    setRoute(direct);
    running.current = true;
    setBusy(true);
    setError("");
    try {
      const target = info ?? await invoke<Info>("release_info");
      setInfo(target);
      const store = updateStore(localStorage,target);
      if (!manual) {
        const saved = store.cached();
        if (saved) apply(saved);
        if (saved && !store.due(Date.now())) return;
      }
      const result = await invoke<Release>("desktop_update",{direct});
      store.save(result);
      store.start(Date.now());
      apply(result);
      if (dialog.current?.open && newer(result.version,target[1])) setNotes(result.version);
    } catch (e) { setError(String(e)); }
    finally { running.current = false; setBusy(false); }
  }
  useEffect(() => {
    void check(false);
    const refresh = () => { if (!dialog.current?.open) void check(false); };
    const timer = setInterval(refresh, 21600000);
    return () => clearInterval(timer);
  }, []);
  return <>
    <button className="version" onClick={() => check(true)}>
      {info && "v" + info[1]} · {available ? t("查看更新") : t("检查更新")}{available && <b>●</b>}
    </button>
    <dialog className="updates" ref={dialog} onClose={()=>setNotes("")}>
      <strong>{available ? t("发现新版本") : t("桌面助手更新")}</strong>
      <p>{t("当前版本")} {info?.[1]}　{t("最新版本")} {busy || error ? "—" : latest || "—"}</p>
      {busy ? <p>{t("正在检查…")}</p> : error ? <p className="error">{translate(error)}</p> : !available && <p>{t("暂无新版本")}</p>}
      {notes && <Notes key={notes} version={notes} locale={locale} direct={route}/>}
      <div>
        {!busy && info && <button className="sub" onClick={()=>setNotes(notes===info[1] ? "" : info[1])}>
          {notes===info[1] ? t("收起公告") : t("当前版本公告")}</button>}
        {!busy && !error && available && notes!==latest && <button className="sub" onClick={()=>setNotes(latest)}>{t("新版本公告")}</button>}
        <button className="sub" onClick={() => dialog.current?.close()}>{t("关闭")}</button>
        {error.includes("GitHub") && <button className="sub" onClick={() => check(true,true)}>{t("直连查询")}</button>}
        {error && <button disabled={busy} onClick={() => check(true)}>{t("重试")}</button>}
        {!busy && !error && available && <button onClick={() => invoke("open_release", {version: release?.project})
          .catch(() => setError(t("无法打开浏览器")))}>{t("前往 GitHub 下载")}</button>}
      </div>
    </dialog>
  </>;
}
