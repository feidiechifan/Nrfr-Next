package com.github.nrfr

import androidx.test.platform.app.InstrumentationRegistry
import org.json.*
import org.junit.Assert.*
import org.junit.Test

class ReleaseTest {
    @Test fun releaseChannelAndPersistence() {
        fun row(v: String, a: String = v): JSONObject {
            val name = "Nrfr-Next-Android-$a.apk"
            val m = JSONObject().put("release",v).put("android",a).put("versionCode",11)
                .put("desktop",v).put("bundledAndroid",a).put("files",JSONObject().put(name,"a".repeat(64)))
            return JSONObject().put("tag_name","v$v").put("draft",false).put("prerelease",false)
                .put("body","notes\n<!-- nrfr-manifest $m -->")
                .put("assets",JSONArray().put(JSONObject().put("name",name))
                    .put(JSONObject().put("name","release-manifest.json")))
        }
        val rows = JSONArray().put(row("2.0.1","2.0.0")).put(row("1.9.9")).put(row("8.0.0").put("draft",true))
            .put(row("7.0.0").put("prerelease",true)).put(row("6.0.0").put("assets",JSONArray()))
            .put(row("5.0.0").put("body","<!-- nrfr-manifest bad -->")).put(row("4.0.0-beta"))
        val result = androidRelease(rows)!!
        assertEquals(Release("2.0.0","notes","2.0.1"),result)
        assertFalse(versionKey(result.version)!! > versionKey("2.0.0")!!)
        assertEquals("2.10.0", androidRelease(rows.put(row("2.10.0")).put(row("2.9.0")))!!.version)
        assertNull(androidRelease(JSONArray()))
        val prefs = InstrumentationRegistry.getInstrumentation().context.getSharedPreferences("mock",0)
        prefs.edit().clear().commit()
        UpdateCache(prefs).apply {
            save(result)
            assertTrue(unseen(result.version))
            seen(result.version)
            start(50000000)
        }
        UpdateCache(prefs).apply {
            assertFalse(unseen(result.version))
            assertTrue(unseen("1.11.0"))
            assertEquals(result,load())
            assertFalse(due(50000001))
            assertTrue(due(71600000))
        }
    }
}
