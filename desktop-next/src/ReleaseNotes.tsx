import { useEffect, useState, useMemo, type ReactNode } from "react";
import { invoke } from "@tauri-apps/api/core";
import { marked, type Token } from "marked";
import { localizedNotes } from "./notes";
import { translator, type Locale } from "./i18n";

const cache = new Map<string,Promise<string>>();
function load(version:string, direct:boolean) {
  let response = cache.get(version);
  if (!response) {
    response = invoke<string>("release_notes",{version,direct}).catch(e => {cache.delete(version); throw e;});
    cache.set(version,response);
    if (cache.size > 6) cache.delete(cache.keys().next().value!);
  }
  return response;
}

function Picture({url,direct}:{url:string;direct:boolean}) {
  const [src,setSrc] = useState("");
  useEffect(() => {
    let active = true;
    setSrc("");
    invoke<ArrayBuffer>("note_image",{url,direct}).then(async bytes => {
      const blob = new Blob([bytes]);
      const image = await createImageBitmap(blob);
      try {
        if (!active || !image.width || !image.height || Math.max(image.width,image.height)>8192) return;
        const canvas = document.createElement("canvas");
        const scale = Math.min(1,768/Math.max(image.width,image.height));
        canvas.width = Math.max(1,Math.round(image.width*scale));
        canvas.height = Math.max(1,Math.round(image.height*scale));
        canvas.getContext("2d")?.drawImage(image,0,0,canvas.width,canvas.height);
        setSrc(canvas.toDataURL());
      } finally { image.close(); }
    }).catch(()=>{ /* optional artwork */ });
    return () => { active=false; };
  },[url,direct]);
  return src ? <img src={src} alt="" /> : null;
}

// Render an allowlist of Markdown tokens as React nodes. Never insert raw HTML.
function render(tokens: Token[], direct:boolean, depth=0):ReactNode {
  if (depth>18) return null;
  return tokens.map((token,i) => {
    const nested = () => render("tokens" in token ? token.tokens ?? [] : [],direct,depth+1);
    switch (token.type) {
      case "heading": return <h4 key={i}>{nested()}</h4>;
      case "paragraph": return <p key={i}>{nested()}</p>;
      case "text": return token.tokens ? <span key={i}>{nested()}</span> : token.text;
      case "escape": return token.text;
      case "strong": return <strong key={i}>{nested()}</strong>;
      case "em": return <em key={i}>{nested()}</em>;
      case "codespan": case "code": return <code key={i}>{token.text}</code>;
      case "br": return <br key={i}/>;
      case "hr": return <hr key={i}/>;
      case "list": {
        const List = token.ordered ? "ol" : "ul";
        return <List key={i}>{render(token.items,direct,depth+1)}</List>;
      }
      case "list_item": return <li key={i}>{nested()}</li>;
      case "image": return <Picture key={i} url={token.href} direct={direct}/>;
      case "link": return /^https?:\/\//i.test(token.href)
        ? <a key={i} href={token.href} onClick={e=>{e.preventDefault();void invoke("note_link",{url:token.href}).catch(()=>{});}}>{nested()}</a>
        : nested();
      default: return null;
    }
  });
}

export function Notes({version,locale,direct}:{version:string;locale:Locale;direct:boolean}) {
  const {t,error} = translator(locale);
  const [raw,setRaw] = useState("");
  const [failure,setFailure] = useState("");
  const [retry,setRetry] = useState(0);
  const [route,setRoute] = useState(direct);
  useEffect(()=>{
    let alive=true;
    setFailure("");
    load(version,route).then(body=>{if(alive)setRaw(body);},e=>{if(alive)setFailure(String(e));});
    return ()=>{alive=false;};
  },[version,route,retry]);
  const content = useMemo(()=>{
    try { return render(marked.lexer(localizedNotes(raw,locale),{breaks:true}),route); }
    catch { return localizedNotes(raw,locale); }
  },[raw,locale,route]);
  return <div className="notes">{failure ? <>
    <p>{failure==="暂无版本公告" ? t("暂无版本公告") : error(failure)}</p>
    {failure.includes("GitHub") && !route && <button className="sub" onClick={()=>setRoute(true)}>{t("直连查询")}</button>}
    <button className="sub" onClick={()=>setRetry(n=>n+1)}>{t("重试")}</button>
  </> : raw ? content : t("正在检查…")}</div>;
}
