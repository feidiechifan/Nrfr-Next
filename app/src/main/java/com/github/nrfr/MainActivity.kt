package com.github.nrfr

import androidx.activity.viewModels
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.github.nrfr.ui.*
import com.github.nrfr.ui.screens.AboutScreen
import com.github.nrfr.ui.screens.MainScreen
import com.github.nrfr.ui.screens.SettingsScreen
import com.github.nrfr.ui.screens.ShizukuNotReadyScreen
import com.github.nrfr.ui.theme.Appearance
import com.github.nrfr.ui.theme.NrfrTheme
import org.lsposed.hiddenapibypass.HiddenApiBypass
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private var language by mutableStateOf(Language.System)
    private val access by viewModels<AccessState>()
    private val updates by viewModels<Updates>()
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, _ -> access.binderChanged() }
    private val received = Shizuku.OnBinderReceivedListener { access.binderChanged() }
    private val died = Shizuku.OnBinderDeadListener { access.binderChanged() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.addHiddenApiExemptions("L", "I")
        }
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderDeadListener(died)
        Shizuku.addBinderReceivedListener(received)

        language = languageChoice()
        val appearance = getSharedPreferences("appearance", MODE_PRIVATE)
        setContent {
            var theme by remember { mutableStateOf(Appearance.load(appearance)) }
            var miuix by remember { mutableStateOf(appearance.getBoolean("miuix", false)) }
            var page by rememberSaveable { mutableStateOf("home") }
            fun back() { page = if (page == "about") "settings" else "home" }
            BackHandler(page != "home") { back() }
            LocalizedContent(language) {
                NrfrTheme(this@MainActivity, miuix, theme) {
                    val settings = { page = "settings" }
                    val mode = access.mode
                    CompositionLocalProvider(com.github.nrfr.ui.screens.LocalUpdates provides updates) {
                        com.github.nrfr.ui.screens.UpdateDialog()
                        if (access.cards != null) {
                            key(mode) { MainScreen(mode, access::select, settings, page == "home", access) }
                        } else if (page == "home") {
                            ShizukuNotReadyScreen(access, settings)
                        }
                        when (page) {
                            "settings" -> SettingsScreen(
                                language, { setLanguage(it); language = it },
                                { miuix = it; appearance.edit().putBoolean("miuix", it).apply() },
                                theme, { theme = it; it.save(appearance) },
                                { page = "about" }, ::back
                            )
                            "about" -> AboutScreen(::back)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        language = languageChoice()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        language = languageChoice()
    }

    override fun onStart() {
        super.onStart()
        access.enter()
    }

    override fun onStop() {
        if (!isChangingConfigurations) access.leave()
        super.onStop()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(received)
        Shizuku.removeBinderDeadListener(died)
        super.onDestroy()
    }
}
