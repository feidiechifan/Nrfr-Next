import test from "node:test";
import assert from "node:assert/strict";
import { selectRelease, newer, fetchRelease, updateStore } from "../src/releases.ts";
const target = ["example/repo","1.9.9","windows","x86_64"];
const row = (v, os="windows", arch="x86_64", android=v, desktop=v) => {
  const name="Nrfr-Next-Desktop-"+desktop+"-"+os+"-"+arch+(os==="linux"?".tar.gz":".zip");
  const manifest={release:v,android,versionCode:11,desktop,bundledAndroid:android,files:{[name]:"a".repeat(64)}};
  return {tag_name:"v"+v,draft:false,prerelease:false,body:"notes\n<!-- nrfr-manifest "+JSON.stringify(manifest)+" -->",
    assets:[{name},{name:"release-manifest.json"}]};
};
test("component versions, skipped releases and invalid manifests",()=>{
  const desktopOnly=row("2.0.1","windows","x86_64","2.0.0");
  assert.equal(selectRelease([desktopOnly],target).version,"2.0.1");
  const reused=row("3.0.0","windows","x86_64","2.0.0","2.0.1");
  assert.deepEqual(selectRelease([reused],target),{version:"2.0.1",project:"3.0.0",notes:"notes"});
  assert.equal(selectRelease([row("2.10.0"),row("2.9.0")],target).version,"2.10.0");
  for(const change of [{body:""},{body:"<!-- nrfr-manifest bad -->"},{assets:[]},{tag_name:"v2.0.0"}])
    assert.equal(selectRelease([{...desktopOnly,...change}],target),null);
});
test("stable matching releases and numeric ordering", async () => {
  const rows = [row("1.10.0"),row("1.9.9"),row("2.0.0-beta"),row("2.0.0","linux"),
    {...row("3.0.0"),draft:true},{...row("4.0.0"),prerelease:true},
    {...row("5.0.0"),tag_name:"android-v5.0.0"},row("6.0.0","macos","aarch64")];
  assert.equal((await fetchRelease(target,async()=>Response.json(rows))).version,"1.10.0");
  assert.equal(selectRelease(rows,["","","linux","x86_64"]).version,"2.0.0");
  assert.equal(selectRelease(rows,["","","macos","x86_64"]),null);
  assert.equal(selectRelease(rows,["","","macos","aarch64"]).version,"6.0.0");
  assert.ok(newer("1.10.0","1.9.9"));
  assert.ok(!newer("1.2.5","1.2.5"));
});
test("network, rate limit and invalid response",async()=>{
  for (const status of [403,404,429,500]) await assert.rejects(fetchRelease(target,async()=>new Response("",{status})));
  await assert.rejects(fetchRelease(target,async()=>{throw Error("offline")}));
  await assert.rejects(fetchRelease(target,async()=>Response.json({})));
});
test("persistent dot and prompt per version",()=>{
  const m=new Map(), storage={getItem:k=>m.get(k),setItem:(k,v)=>m.set(k,v)};
  const a=updateStore(storage,target);
  a.start(50000000);
  a.save({project:"1.10.0",version:"1.10.0",notes:"hello"});
  a.seen("1.10.0");
  const b=updateStore(storage,target);
  assert.ok(!b.due(50000001) && b.due(71600000));
  assert.ok(!b.unseen("1.10.0") && b.unseen("1.10.1"));
  assert.ok(newer(b.cached().version,target[1]));
});
