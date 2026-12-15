package com.github.nrfr

import androidx.test.platform.app.InstrumentationRegistry
import org.json.*
import org.junit.Assert.*
import org.junit.Test

class ReleaseTest {
    @Test fun releaseChannelAndPersistence() {
        fun row(v: String) = JSONObject().put("tag_name","android-v$v")
            .put("draft",false).put("prerelease",false).put("body","notes")
            .put("assets",JSONArray().put(JSONObject().put("name","Nrfr-Next-Android-$v.apk")))
        val rows = JSONArray().put(row("1.10.0")).put(row("1.9.9")).put(row("8.0.0").put("draft",true))
            .put(row("7.0.0").put("prerelease",true)).put(row("6.0.0").put("assets",JSONArray()))
            .put(row("5.0.0").put("tag_name","desktop-v5.0.0")).put(row("4.0.0-beta"))
        val result = androidRelease(rows)!!
        assertEquals(Release("1.10.0","notes"),result)
        assertTrue(versionKey(result.version)!! > versionKey("1.9.9")!!)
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
