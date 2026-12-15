export type Info = [repo: string, version: string, os: string, arch: string];
export type Release = { version: string; project: string; notes: string };
type Row = {tag_name: string; draft: boolean; prerelease: boolean; body?: string; assets: {name: string}[]};

const valid = /^(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})$/;
export function newer(candidate: string, current: string) {
  if (!valid.test(candidate) || !valid.test(current)) return false;
  const a = candidate.split(".").map(Number), b = current.split(".").map(Number);
  return (a[0] - b[0] || a[1] - b[1] || a[2] - b[2]) > 0;
}
export function selectRelease(rows: Row[], [, , os, arch]: Info): Release | null {
  const ext = os === "linux" ? "tar.gz" : "zip";
  let best: Release | null = null;
  for (const row of rows) {
    if (row?.draft !== false || row.prerelease !== false || typeof row.body !== "string") continue;
    const marker = "<!-- nrfr-manifest ";
    const start = row.body.indexOf(marker), end = row.body.indexOf(" -->", start);
    if (start < 0 || end < 0) continue;
    try {
      const m = JSON.parse(row.body.slice(start + marker.length, end));
      const { release: project, desktop: version, android } = m;
      if (![project, version, android].every(v => typeof v === "string" && valid.test(v)) ||
          row.tag_name !== "v" + project || newer(version, project) || newer(android, version) ||
          m.bundledAndroid !== android || !Number.isSafeInteger(m.versionCode) || m.versionCode <= 0) continue;
      const file = "Nrfr-Next-Desktop-" + version + "-" + os + "-" + arch + "." + ext;
      if (!/^[a-f0-9]{64}$/.test(m.files[file]) || !Array.isArray(row.assets) ||
          ![file, "release-manifest.json"].every(name => row.assets.some(a => a?.name === name))) continue;
      if (!best || newer(project, best.project))
        best = { version, project, notes: row.body.slice(0, start).trim() };
    } catch { continue; }
  }
  return best;
}

export async function fetchRelease(info: Info, request = fetch) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 10000);
  try {
    const response = await request("https://api.github.com/repos/" + info[0] + "/releases?per_page=100",
      { signal: controller.signal, credentials: "omit", redirect: "error", cache: "no-store" });
    if (!response.ok) throw Error("HTTP " + response.status);
    const rows = await response.json();
    if (!Array.isArray(rows)) throw Error("Invalid release list");
    return selectRelease(rows, info);
  } finally { clearTimeout(timer); }
}

export function updateStore(storage: Storage, info: Info) {
  const key = "releases:" + info[0] + ":" + info.slice(2).join(":");
  function get(name: string) { try { return storage.getItem(key + name); } catch { return null; } }
  function set(name: string, value: string) { try { storage.setItem(key + name, value); } catch { /* storage disabled */ } }
  return {
    cached(): Release | null {
      try {
        const r = JSON.parse(get(":latest") || "null");
        return r && valid.test(r.project) && valid.test(r.version) && typeof r.notes === "string" ? r : null;
      } catch { return null; }
    },
    save: (r: Release | null) => set(":latest", JSON.stringify(r)),
    due(now: number) {
      const elapsed = now - Number(get(":checked"));
      return elapsed < 0 || elapsed >= 21600000;
    },
    start: (now: number) => set(":checked", String(now)),
    unseen: (v: string) => !get(":seen:" + v),
    seen: (v: string) => set(":seen:" + v, "1"),
  };
}
