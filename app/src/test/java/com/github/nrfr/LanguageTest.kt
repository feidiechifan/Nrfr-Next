package com.github.nrfr

import com.github.nrfr.ui.Language
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageTest {
    @Test fun systemChoiceUsesPrimaryLanguageAndChineseScript() {
        val cases = mapOf(
            "zh" to Language.Simplified, "zh-CN" to Language.Simplified,
            "zh-TW" to Language.Traditional, "zh-MO" to Language.Traditional,
            "zh-HK" to Language.Traditional, "zh-Hant" to Language.Traditional,
            "zh-Hans-HK" to Language.Simplified, "zh-Hant-CN" to Language.Traditional,
            "en-GB" to Language.English, "ja-JP" to Language.Japanese,
            "fr-FR" to Language.Simplified, "ar" to Language.Simplified
        )
        for ((tag, expected) in cases) {
            assertEquals(tag, expected, Language.System.resolve(Locale.forLanguageTag(tag)))
        }
    }

    @Test fun manualChoiceIsIndependentOfSystemLocale() {
        for (choice in Language.entries.filterNot { it == Language.System }) {
            for (locale in listOf(Locale.JAPAN, Locale.UK, Locale.FRANCE, Locale.TAIWAN)) {
                assertEquals(choice, choice.resolve(locale))
            }
        }
    }
}
