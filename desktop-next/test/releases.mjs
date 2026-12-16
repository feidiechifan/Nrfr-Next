import test from "node:test";
import assert from "node:assert/strict";
import { newer, updateStore, offerUpdate } from "../src/releases.ts";
test("desktop versions are numeric and stable",()=>{
  assert.ok(newer("2.10.0","2.9.9"));
  for(const v of ["2.0.1","2.0.0","3.0.0-beta","02.1.1"]) assert.ok(!newer(v,"2.0.1"));
});
test("phone update only for installed, older versions and persisted last result",()=>{
  const r = {version:"2.0.1",project:"2.0.1",android:"2.0.1",code:12};
  const values = new Map();
  const cache=updateStore({getItem:k=>values.get(k),setItem:(k,v)=>values.set(k,v)},["owner/repo","2.0.0","windows","x86_64"]);
  cache.save(r);
  assert.deepEqual(cache.cached(),r);
  for(const code of [null,undefined,12,13]) assert.equal(offerUpdate(code,r),"");
  assert.equal(offerUpdate(11,r),"2.0.1");
});

test("automatic checks default on and switching off preserves both cached versions",()=>{
  const values = new Map();
  const store = version => updateStore({getItem:k=>values.get(k),setItem:(k,v)=>values.set(k,v)},["owner/repo",version,"windows","x86_64"]);
  const first = store("2.0.0");
  assert.equal(first.automatic(),true);
  const release = {version:"2.0.2",project:"2.0.2",android:"2.0.2",code:13};
  first.save(release);
  first.setAutomatic(false);
  const next = store("2.0.1");
  assert.equal(next.automatic(),false);
  assert.deepEqual(next.cached(),release);
  assert.equal(offerUpdate(12,next.cached()),"2.0.2");
  next.setAutomatic(true);
  assert.equal(store("2.0.1").automatic(),true);
});
