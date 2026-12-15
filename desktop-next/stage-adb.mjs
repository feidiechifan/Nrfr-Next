// Stage only the official host ADB runtime. No network access.
import { chmodSync, copyFileSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { createHash } from "node:crypto";
const dir = process.argv[2];
const os = { win32: "windows", darwin: "macos", linux: "linux" }[process.platform];
if (!dir || !os) throw Error("node stage-adb.mjs <Android SDK/platform-tools>");
const dest = "src-tauri/payload/platform-tools/" + os;
const expected = {
  windows: {
    "adb.exe": "957e46b8615f7af5b7292a2ddabe98d2e61940c3fb2b0545756507f080613e71",
    "AdbWinApi.dll": "120bef587119c6cb926b86b9be90fdfbce38937588eae28cd91a94ce63c7b965",
    "AdbWinUsbApi.dll": "6ca69a2ca0e31309c087d288f058977d421ad03500e4c3e1dbd981241a069c60",
  },
  linux: { adb: "00108217733707a40debfc92c86d4232fd6e68870be5966515d74c071193ea90" },
  macos: { adb: "9fdf861259dc807937b13afdd5f053c7fda9f3b7726933fe0e0f45130ecb8dc7" },
}[os];
const files = [...Object.keys(expected), "NOTICE.txt", "source.properties"];
const sums = files.map(file => {
  const digest = createHash("sha256").update(readFileSync(join(dir, file))).digest("hex");
  if (expected[file] && expected[file] !== digest) throw Error("Unexpected SHA-256: " + file);
  return digest + "  " + file;
});
if (!readFileSync(join(dir, "source.properties"),"utf8").split(/\r?\n/).includes("Pkg.Revision=37.0.0"))
  throw Error("Review the new SDK revision and update ADB-NOTICE.md before packaging.");
mkdirSync(dest, { recursive: true });
copyFileSync("notices/libusb-LGPL-2.1.txt", join(dest, "libusb-LGPL-2.1.txt"));
for (const file of files) copyFileSync(join(dir, file), join(dest, file));
copyFileSync("ADB-NOTICE.md", join(dest, "ADB-NOTICE.md"));
writeFileSync(join(dest, "SHA256SUMS"), sums.join("\n") + "\n");
if (os !== "windows") chmodSync(join(dest, "adb"), 0o755);
copyFileSync("../LICENSE", join(dest, "LICENSE"));
