import type {Locale} from "./i18n";

function desktop(text: string) {
  const markers = [...text.matchAll(/^###[ \t]+(Android|Desktop)[ \t]*$/gm)];
  if (!markers.length) return text.trim();
  const i = markers.findIndex(m => m[1] === "Desktop");
  if (i < 0) return "";
  const marker = markers[i];
  return text.slice(marker.index! + marker[0].length, markers[i+1]?.index).trim().replace(/---$/, "").trim();
}

export function localizedNotes(raw: string, locale: Locale) {
  const clean = raw.replace(/\r/g, "").replace(/<!--[\s\S]*?(?:-->|$)/g, "")
    .split('<p align="center">')[0]
    .replace(/<img\b[^>]*?\bsrc\s*=\s*["'](https:\/\/[^"'\s<>]+)["'][^>]*>/gi, "\n\n![]($1)\n\n").trim();
  const headers = [...clean.matchAll(/^##[ \t]+(简体中文|English|日本語)[ \t]*$/gm)];
  if (!headers.length) {
    const start = clean.search(/^###[ \t]+(Android|Desktop)[ \t]*$/m);
    return start < 0 ? clean : (clean.slice(0,start).trim()+"\n\n"+desktop(clean)).trim();
  }
  const parts = new Map<string,string>();
  headers.forEach((m,i) => {
    const body = desktop(clean.slice(m.index!+m[0].length,headers[i+1]?.index).trim().replace(/---$/, ""));
    if (body) parts.set(m[1],body);
  });
  const name = locale === "en" ? "English" : locale === "ja" ? "日本語" : "简体中文";
  const body = parts.get(name) ?? parts.get("English") ?? parts.values().next().value ?? "";
  return (clean.slice(0,headers[0].index).trim()+"\n\n"+body).trim();
}
