package com.github.nrfr

import androidx.test.platform.app.InstrumentationRegistry
import org.json.*
import org.junit.Assert.*
import org.junit.Test

class ReleaseTest {
    @Test fun releaseChannelAndPersistence() {
        fun row(v: String, a: String = v, desktop: String = v): JSONObject {
            val name = "Nrfr-Next-Android-$a.apk"
            val m = JSONObject().put("release",v).put("android",a).put("versionCode",11)
                .put("desktop",desktop).put("bundledAndroid",a).put("files",JSONObject().put(name,"a".repeat(64)))
            return JSONObject().put("tag_name","v$v").put("draft",false).put("prerelease",false)
                .put("body","notes\n<!-- nrfr-manifest $m -->")
                .put("assets",JSONArray().put(JSONObject().put("name",name))
                    .put(JSONObject().put("name","release-manifest.json")))
        }
        val latest = row("2.0.2", desktop = "2.0.1")
        val result = fetchRelease("owner/project") {
            assertEquals("https://api.github.com/repos/owner/project/releases/latest", it)
            200 to latest.toString()
        }
        assertEquals(Release("2.0.2","notes","2.0.2"),result)
        assertEquals("2.0.0", candidate(row("2.0.1","2.0.0"))!!.version)
        for (bad in listOf(row("8.0.0").put("draft",true), row("7.0.0").put("prerelease",true),
            row("6.0.0").put("assets",JSONArray()), row("4.0.0-beta"))) assertNull(candidate(bad))
        for (status in listOf(403,429)) {
            val calls = mutableListOf<String>()
            val fallback = fetchRelease("owner/project") {
                calls.add(it)
                if (calls.size == 1) status to ""
                else 200 to latest.getString("body").substringAfter("<!-- nrfr-manifest ").substringBefore(" -->")
            }
            assertEquals(result.copy(notes=""),fallback)
            assertEquals(listOf("https://api.github.com/repos/owner/project/releases/latest",
                "https://github.com/owner/project/releases/latest/download/release-manifest.json"),calls)
        }
        assertTrue(runCatching { fetchRelease("owner/project") { 403 to "{}" } }.isFailure)
        assertTrue(runCatching { fetchRelease("owner/project") { 500 to "" } }.isFailure)
        val prefs = InstrumentationRegistry.getInstrumentation().context.getSharedPreferences("mock",0)
        prefs.edit().clear().commit()
        UpdateCache(prefs).apply {
            save(result)
        }
        UpdateCache(prefs).apply {
            assertEquals(result,load())
        }
    }
}
