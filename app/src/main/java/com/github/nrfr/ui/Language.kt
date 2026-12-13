package com.github.nrfr.ui

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.view.ContextThemeWrapper
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.github.nrfr.R
import java.util.Locale

enum class Language(val tag: String, val nativeName: String) {
    System("", ""), Simplified("zh-Hans", "简体中文"), Traditional("zh-Hant", "繁體中文"),
    English("en", "English"), Japanese("ja", "日本語");

    fun resolve(system: Locale): Language {
        if (this != System) return this
        return when (system.language) {
            "en" -> English
            "ja" -> Japanese
            "zh" -> if (system.script == "Hant" ||
                (system.script.isEmpty() && system.country in listOf("TW", "HK", "MO"))
            ) Traditional else Simplified
            else -> Simplified
        }
    }
}

fun Context.languageChoice(): Language {
    if (Build.VERSION.SDK_INT >= 33) {
        val locales = getSystemService(LocaleManager::class.java)!!.applicationLocales
        return if (locales.isEmpty) Language.System else Language.System.resolve(locales[0])
    }
    val tag = getSharedPreferences("appearance", Context.MODE_PRIVATE).getString("language", "")
    return Language.entries.find { it.tag == tag } ?: Language.System
}

fun Context.setLanguage(choice: Language) {
    if (choice == languageChoice()) return
    if (Build.VERSION.SDK_INT >= 33) {
        getSystemService(LocaleManager::class.java)!!.applicationLocales = LocaleList.forLanguageTags(choice.tag)
    } else {
        getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putString("language", choice.tag).apply()
    }
}

@Composable
fun LocalizedContent(choice: Language, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val configuration = LocalConfiguration.current
    // Resolve the primary locale explicitly so an unsupported language cannot fall
    // through to a secondary system language instead of Simplified Chinese.
    val system = if (Build.VERSION.SDK_INT >= 33) {
        base.getSystemService(LocaleManager::class.java)!!.systemLocales[0]
    } else Resources.getSystem().configuration.locales[0]
    val locale = Locale.forLanguageTag(choice.resolve(system).tag)
    val localized = remember(base, configuration, locale) {
        ContextThemeWrapper(base, R.style.Theme_Nrfr).apply {
            applyOverrideConfiguration(Configuration(configuration).apply { setLocale(locale) })
        }
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalConfiguration provides localized.resources.configuration,
        content = content
    )
}
