// Build-time, local-only notice inventory. No network access or user paths in output.
import { execFileSync } from "node:child_process";
import { readFileSync, readdirSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { homedir } from "node:os";
const texts = new Map();
const lines = ["Production JS and native normal dependencies (including transitive packages).",
  "Excludes build/dev and procedural macro edges. This graph is not a binary symbol inventory."];

function notices(dir, label) {
  let n = 0;
  for (const file of readdirSync(dir, {withFileTypes:true})) {
    if (!file.isFile() || !/^(licen[cs]e|copying|notice|copyright|unlicense)([-._]|$)/i.test(file.name)) continue;
    const body = readFileSync(join(dir,file.name),"utf8").trim();
    if (!texts.has(body)) texts.set(body, []);
    texts.get(body).push(label + " / " + file.name);
    n++;
  }
  if (!n && label.startsWith("webview2-com")) {
    lines.push("  MIT, see WebView2-rs.txt below.");
  } else if (!n && label.startsWith("selectors-")) {
    lines.push("  See Mozilla Public License Version 2.0 below.");
  } else if (!n && label.startsWith("alloc-stdlib-")) {
    lines.push("  See Dropbox BSD license for alloc-no-stdlib below.");
  } else if (!n) lines.push("  See source package for license text.");
}
for (const name of ["marked","react","react-dom","scheduler","@tauri-apps/api"]) {
  const dir = join("node_modules",name);
  const pkg = JSON.parse(readFileSync(join(dir,"package.json"),"utf8"));
  const label = name+"@"+pkg.version;
  lines.push(label+" "+pkg.license+" https://www.npmjs.com/package/"+name+"/v/"+pkg.version);
  notices(dir,label);
}
const registry = join(process.env.CARGO_HOME || join(homedir(),".cargo"),"registry","src");
const roots = readdirSync(registry).filter(r=>r.startsWith("index.crates.io-"));
const tree = execFileSync("cargo",["tree","--locked","--offline","--edges","normal,no-proc-macro","--prefix","none","--format","{p}|{l}"],
  {cwd:"src-tauri",encoding:"utf8"});
for (const line of [...new Set(tree.replaceAll(" (*)","").split(/\r?\n/))].sort()) {
  if (!line || line.startsWith("nrfr-next-desktop ")) continue;
  const m = line.match(/^([\w-]+) v([^ ]+?)(?: \(proc-macro\))?\|(.*)$/);
  if (!m) throw Error("Unrecognized dependency in cargo tree");
  const [, name, version, license] = m;
  const label = name+"-"+version;
  lines.push(label+" "+license+" https://crates.io/api/v1/crates/"+name+"/"+version+"/download");
  const root = roots.find(r=>readdirSync(join(registry,r)).includes(label));
  if (!root) throw Error("Missing source for "+label);
  notices(join(registry,root,label),label);
}
if (process.platform === "win32")
  for (const file of ["WebView2-rs.txt", "WebView2-LICENSE.txt", "WebView2-NOTICE.txt"])
    lines.push(file,readFileSync(join("notices",file),"utf8"));
for (const [body,labels] of texts) lines.push("",labels.join("\n"),"",body);
writeFileSync("src-tauri/payload/DEPENDENCIES.txt",lines.join("\n")+"\n");
