import { readFileSync, writeFileSync, mkdirSync, copyFileSync } from "node:fs";
import { createHash } from "node:crypto";
const [next, shi] = process.argv.slice(2);
if (!next || !shi)
  throw Error("node prepare.mjs <signed Next APK> <Shizuku 13.6.0 APK>");
const meta = JSON.parse(
  readFileSync("../app/build/outputs/apk/release/output-metadata.json", "utf8"),
);
if (meta.applicationId !== "io.github.feidiechifan.nrfrnext")
  throw Error("Wrong Android release ID");
const { versionCode, versionName } = meta.elements[0];
const hash = (p) => createHash("sha256").update(readFileSync(p)).digest("hex");
if (
  hash(shi) !==
  "6e273ab0e991c4e79bc8b1bbb9b9dd739ccac1a8712a541a214078886b7b790f"
)
  throw Error("Unexpected Shizuku APK");
const dir = "src-tauri/payload/";
mkdirSync(dir + "platform-tools", { recursive: true });
writeFileSync(
  dir + "release.txt",
  [versionCode, versionName, hash(next)].join("\n"),
);
for (const file of ["LICENSE", "NOTICE", "ASSET-LICENSE.md"])
  copyFileSync("../" + file, dir + file);
copyFileSync("THIRD-PARTY.md", dir + "THIRD-PARTY.md");
copyFileSync(next, dir + "nrfr-next.apk");
copyFileSync(shi, dir + "shizuku.apk");
mkdirSync("src/art", { recursive: true });
for (const file of ["next_art.png", "nrfr_miuix_b.webp"])
  copyFileSync("../app/src/main/res/drawable-nodpi/" + file, "src/art/" + file);
