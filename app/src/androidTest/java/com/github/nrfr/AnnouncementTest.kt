package com.github.nrfr

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.github.nrfr.ui.Language
import com.github.nrfr.ui.LocalizedContent
import com.github.nrfr.ui.screens.*
import com.github.nrfr.ui.theme.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assume.assumeTrue
import org.json.JSONArray

class AnnouncementTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val args get() = InstrumentationRegistry.getArguments()

    @Test fun language() {
        val raw = "<img src=\"https://github.com/a\" />\n## 简体中文\n中文\n---\n## English\nEnglish text\n---\n## 日本語\n日本語本文\n<!-- hidden -->"
        for ((locale, text) in mapOf("zh-Hans" to "中文", "zh-Hant" to "中文", "en" to "English text", "ja" to "日本語本文")) {
            assertEquals("![](https://github.com/a)\n\n$text", localizedNotes(raw, java.util.Locale.forLanguageTag(locale).language))
        }
        val split = "![Nefi](https://github.com/a)\n## English\n### Desktop\nPC\n### Android\nPhone\n## 日本語\n### Android\n携帯\n### Desktop\nPC"
        assertEquals("![Nefi](https://github.com/a)\n\nPhone", localizedNotes(split, "en"))
        assertEquals("![Nefi](https://github.com/a)\n\n携帯", localizedNotes(split, "ja"))
        assertEquals("fallback", localizedNotes("## English\nfallback", "ja"))
        assertEquals("中文", localizedNotes("## 简体中文\n中文", "en"))
        assertNull(runCatching { loadAnnouncementImage("file:///not-allowed") }.getOrNull())
    }

    @Test fun cachedUpdateDoesNotInterrupt() {
        val activity = rule.activity
        val prefs = activity.getSharedPreferences("announcement-test", 0)
        val app = object : android.app.Application() {
            init { attachBaseContext(activity.applicationContext) }
            override fun getSharedPreferences(name: String, mode: Int) = prefs
        }
        val cache = UpdateCache(prefs)
        cache.start(System.currentTimeMillis())
        for (version in listOf("999.0.0", BuildConfig.VERSION_NAME)) {
            cache.save(Release(version, "demo", version))
            rule.runOnIdle {
                val updates = Updates(app)
                assertEquals(version == "999.0.0", updates.available)
                assertFalse(updates.open)
                assertFalse(updates.busy)
            }
        }
    }

    @Test fun live() {
        assumeTrue(args.getString("live") == "yes")
        val result = fetchRelease("feidiechifan/Nrfr-Next")
        println("Live release ${result.version}")
        val src = Regex("""<img[^>]+src="([^"]+)""").find(result.notes)?.groupValues?.get(1)
        if (src != null) assertNotNull(loadAnnouncementImage(src))
    }

    @Test fun dialogs() {
        val current = mutableStateOf(0)
        val sample = "## English\n### Changes\n**Text** and *italics*\n\n1. First\n2. Second\n\n---\n\n[Link](https://github.com)\n\n![](file:///blocked)\n\n" +
            "- More\n".repeat(30) + "\nEnd"
        rule.setContent {
            LocalizedContent(Language.English) {
                NrfrTheme(rule.activity, current.value == 2, Appearance(Display.Dark, Accent.Teal, false, 0, false, false)) {
                    UpdateResult(Release(BuildConfig.VERSION_NAME, sample, "2.0.1"), false, false, current.value == 2,
                        { current.value = 2 }, { current.value = 0 }, {}, {})
                }
            }
        }
        rule.onNodeWithText("Changes").assertDoesNotExist()
        rule.onNodeWithText("View release notes").performClick()
        rule.onNodeWithText("Changes").assertIsDisplayed()
        rule.onNodeWithText("Text and italics").assertExists()
        rule.onNodeWithText("First").assertExists()
        rule.onNodeWithText("Link").assertExists()
        rule.waitUntil(5000) { rule.onAllNodesWithText("Image unavailable").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("End").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("OK", ignoreCase = true).performClick()
        rule.onNodeWithText("Retry").performClick()
        rule.onNodeWithText("View release notes").assertIsDisplayed()
    }

    @Test fun preview() {
        assumeTrue(args.getString("preview") == "yes")
        val real = androidRelease(JSONArray(rule.activity.cacheDir.resolve("releases.json").readText()))!!
        val themes = listOf(Display.Light, Display.Dark, Display.Black)
        val state = mutableStateOf(0)
        val languages = listOf(Language.Simplified, Language.Traditional, Language.Japanese, Language.English)
        rule.setContent {
            val i = state.value
            LocalizedContent(languages[i % languages.size]) {
                NrfrTheme(rule.activity, i >= 3, Appearance(themes[i % 3], Accent.Teal, false, 0, false, false)) {
                    UpdateResult(real.copy(version="2.1.0"), true, false, false, {}, {}, {}, {})
                }
            }
        }
        repeat(6) { i ->
            rule.runOnIdle { state.value = i }
            rule.waitForIdle()
            if (i == 0) rule.waitUntil(35000) {
                rule.onAllNodes(hasProgressBarRangeInfo(androidx.compose.ui.semantics.ProgressBarRangeInfo.Indeterminate))
                    .fetchSemanticsNodes().isEmpty()
            }
            rule.waitForIdle()
            Thread.sleep(500)
            val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            rule.activity.cacheDir.resolve("theme$i.png").outputStream().use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }
}
