package com.github.nrfr

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.github.nrfr.manager.PermissionMode
import com.github.nrfr.ui.screens.AboutScreen
import com.github.nrfr.ui.screens.MainScreen
import com.github.nrfr.ui.screens.ShizukuNotReadyScreen
import com.github.nrfr.ui.theme.NrfrTheme
import org.lsposed.hiddenapibypass.HiddenApiBypass
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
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
        if (preferences.getString("mode", null) == PermissionMode.Root.name) mode = PermissionMode.Root
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderDeadListener(died)
        Shizuku.addBinderReceivedListenerSticky(received)

        fun select(next: PermissionMode) {
            mode = next
            preferences.edit().putString("mode", next.name).apply()
            checkShizukuStatus()
        }

        setContent {
            NrfrTheme {
                var showAbout by remember { mutableStateOf(false) }
                when {
                    showAbout -> AboutScreen(onBack = { showAbout = false })
                    mode == PermissionMode.Shizuku && !ready ->
                        ShizukuNotReadyScreen(::checkShizukuStatus) { select(PermissionMode.Root) }
                    else -> key(mode) {
                        MainScreen(mode, ::select, onShowAbout = { showAbout = true })
                    }
                }
            }
        }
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
