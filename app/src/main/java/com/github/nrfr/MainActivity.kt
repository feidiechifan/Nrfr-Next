package com.github.nrfr

import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.github.nrfr.manager.PermissionMode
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
    private var ready by mutableStateOf(false)
    private var mode by mutableStateOf(PermissionMode.Shizuku)
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        ready = result == PackageManager.PERMISSION_GRANTED
    }
    private val received = Shizuku.OnBinderReceivedListener { checkShizukuStatus() }
    private val died = Shizuku.OnBinderDeadListener { ready = false }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.addHiddenApiExemptions("L", "I")
        }
        val preferences = getSharedPreferences("permissions", MODE_PRIVATE)
        mode = PermissionMode.entries.find { it.name == preferences.getString("mode", null) }
            ?: PermissionMode.Root
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderDeadListener(died)
        Shizuku.addBinderReceivedListenerSticky(received)

        fun select(next: PermissionMode) {
            mode = next
            preferences.edit().putString("mode", next.name).apply()
            checkShizukuStatus()
        }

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
                    if (mode != PermissionMode.Shizuku || ready) {
                        key(mode) { MainScreen(mode, ::select, settings, page == "home") }
                    } else if (page == "home") {
                        ShizukuNotReadyScreen(::checkShizukuStatus, settings) { select(PermissionMode.Root) }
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

    override fun onResume() {
        super.onResume()
        language = languageChoice()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        language = languageChoice()
    }

    private fun checkShizukuStatus() {
        if (mode != PermissionMode.Shizuku) return
        ready = false
        if (Shizuku.pingBinder()) {
            runCatching {
                ready = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                if (!ready) Shizuku.requestPermission(0)
            }
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(received)
        Shizuku.removeBinderDeadListener(died)
        super.onDestroy()
    }
}
