export type Info = [repo: string, version: string, os: string, arch: string];
const valid = /^(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})\.(0|[1-9][0-9]{0,8})$/;
export function newer(candidate: string, current: string) {
  if (!valid.test(candidate) || !valid.test(current)) return false;
  const a = candidate.split(".").map(Number), b = current.split(".").map(Number);
  return (a[0] - b[0] || a[1] - b[1] || a[2] - b[2]) > 0;
}

export type Release = {version:string;project:string;android:string;code:number};
export function offerUpdate(code:number | null | undefined, release?:Release) {
  return code && release && code < release.code ? release.android : "";
}
export function updateStore(storage: Storage, info: Info) {
  const key = "releases:" + info[0] + ":" + info.slice(2).join(":");
  function get(name: string) { try { return storage.getItem(key + name); } catch { return null; } }
  function set(name: string, value: string) { try { storage.setItem(key + name, value); } catch { /* storage disabled */ } }
  return {
    cached(): Release | null {
      try {
        const r = JSON.parse(get(":latest") || "null");
        return r && valid.test(r.project) && valid.test(r.version) && valid.test(r.android) && Number.isSafeInteger(r.code) && r.code > 0 ? r : null;
      } catch { return null; }
    },
    save: (r: Release | null) => set(":latest", JSON.stringify(r)),
    due(now: number) {
      const elapsed = now - Number(get(":checked"));
      return elapsed < 0 || elapsed >= 21600000;
    },
    start: (now: number) => set(":checked", String(now)),
  };
}
