import test from "node:test";
import assert from "node:assert/strict";
import { localizedNotes } from "../src/notes.ts";
import { newer, offerUpdate } from "../src/releases.ts";

test("shared image, component and language, no HTML comments",()=>{
  const raw='<img src="https://github.com/a" />\r\n## 简体中文\n### Android\n手机\n### Desktop\n桌面\n---\n## English\n### Desktop\n**PC**\n### Android\nPhone\n## 日本語\n### Desktop\nデスクトップ\n<!-- nrfr-manifest {} -->';
  for(const [lang,value] of Object.entries({"zh-CN":"桌面","zh-TW":"桌面",en:"**PC**",ja:"デスクトップ"}))
    assert.equal(localizedNotes(raw,lang),"![](https://github.com/a)\n\n"+value);
  assert.equal(localizedNotes("## English\nlegacy\n### Features\n- a","ja"),"legacy\n### Features\n- a");
  assert.equal(localizedNotes("## 日本語\n### Android\n携帯\n## English\n### Desktop\nPC","ja"),"PC");
});
test("repack offers a phone upgrade without a desktop dot",()=>{
  const release={version:"2.0.1",android:"2.0.2",project:"2.0.2",code:13};
  assert.equal(newer(release.version,"2.0.1"),false);
  assert.equal(offerUpdate(12,release),"2.0.2");
});
