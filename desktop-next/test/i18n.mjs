import test from "node:test";
import assert from "node:assert/strict";
import { resolveLanguage, translator, savedLanguage, rememberLanguage } from "../src/i18n.ts";

test("system languages, overrides and fallback", () => {
  for (const [tag,expected] of Object.entries({
    "zh-Hant-HK":"zh-TW", "zh-Hans-TW":"zh-CN", "zh-MO":"zh-TW", "zh_TW":"zh-TW",
    "en-US":"en", "ja-JP":"ja", "fr":"zh-CN"
  })) {
    assert.equal(resolveLanguage("system",tag),expected);
    assert.equal(resolveLanguage("ja",tag),"ja");
  }
});
test("remember preference and reject stale values", () => {
  let value = "invalid";
  globalThis.localStorage = {getItem:()=>value,setItem:(_,v)=>{value=v}};
  assert.equal(savedLanguage(),"system");
  rememberLanguage("zh-TW");
  assert.equal(savedLanguage(),"zh-TW");
  rememberLanguage("system");
  assert.equal(savedLanguage(),"system");
  delete globalThis.localStorage;
});
test("localize statuses while preserving external diagnostics", () => {
  const {t,error} = translator("en");
  assert.equal(t("安装 {v}","1.2.5"),"Install 1.2.5");
  assert.equal(error("安装失败 · INSTALL_FAILED_TEST"),"Installation failed · INSTALL_FAILED_TEST");
  assert.equal(error("ADB 服务已断开 · 正在重新连接"),"ADB disconnected · Reconnecting");
  assert.equal(error("连接本机 ADB 服务超时 · 正在重新连接"),"Connection to the local ADB server timed out · Reconnecting");
  assert.equal(translator("ja").error("本机 ADB 服务未接受连接"),"ローカル ADB サーバーへの接続が拒否されました");
  assert.equal(translator("zh-TW").error("无法连接本机 ADB 服务"),"無法連線至本機 ADB 服務");
  assert.equal(error("external code 42"),"external code 42");
  assert.equal(translator("ja").t("更新 {v}", "1.2.5"),"1.2.5 に更新");
  assert.equal(translator("zh-TW").t("刷新"),"重新整理");
});
