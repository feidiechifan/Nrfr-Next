import test from "node:test";
import assert from "node:assert/strict";
import { newer, updateStore, offerUpdate } from "../src/releases.ts";
test("desktop versions are numeric and stable",()=>{
  assert.ok(newer("2.10.0","2.9.9"));
  for(const v of ["2.0.1","2.0.0","3.0.0-beta","02.1.1"]) assert.ok(!newer(v,"2.0.1"));
});
test("phone update only for installed, older versions and six-hour cache",()=>{
  const r = {version:"2.0.1",project:"2.0.1",android:"2.0.1",code:12};
  const values = new Map();
  const cache=updateStore({getItem:k=>values.get(k),setItem:(k,v)=>values.set(k,v)},["owner/repo","2.0.0","windows","x86_64"]);
  cache.start(100000000);
  cache.save(r);
  assert.deepEqual(cache.cached(),r);
  assert.equal(cache.due(100000001),false);
  assert.equal(cache.due(121600000),true);
  for(const code of [null,undefined,12,13]) assert.equal(offerUpdate(code,r),"");
  assert.equal(offerUpdate(11,r),"2.0.1");
});
