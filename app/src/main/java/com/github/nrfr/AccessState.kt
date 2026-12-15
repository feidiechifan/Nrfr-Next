package com.github.nrfr

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.github.nrfr.manager.CarrierConfigManager
import com.github.nrfr.manager.PermissionMode
import com.github.nrfr.model.SimCardInfo
import com.github.nrfr.ui.screens.errorMessage
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku

// Main-thread transitions. Keep the current foreground session across configuration changes only.
class AccessState(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("permissions", 0)
    var mode by mutableStateOf(PermissionMode.entries.find { it.name == prefs.getString("mode", null) }
        ?: PermissionMode.Root)
        private set
    var cards by mutableStateOf<List<SimCardInfo>?>(null)
    var failure by mutableStateOf<Int?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var generation = 0
        private set
    private var active = false
    private var check: Job? = null
    private val lock = Mutex()

    fun enter() {
        if (active) return
        active = true
        // Some su managers open a full-screen prompt. If it is still answering
        // this foreground read, let it finish instead of opening another one.
        if (mode == PermissionMode.Root && busy && check?.isActive == true) return
        refresh()
    }

    fun leave() {
        active = false
        if (mode == PermissionMode.Root && busy && check?.isActive == true) {
            cards = null
            return
        }
        invalidate()
    }

    private fun invalidate() {
        generation++
        check?.cancel()
        cards = null
        failure = null
        busy = false
    }

    fun select(next: PermissionMode) {
        if (!active || busy) return
        mode = next
        prefs.edit().putString("mode", next.name).apply()
        refresh(true)
    }

    fun binderChanged() {
        if (active && mode == PermissionMode.Shizuku) refresh()
    }

    fun refresh(explicit: Boolean = false) {
        if (!active || (explicit && busy)) return
        invalidate()
        val backend = mode
        // A single real read verifies UID 0 and supplies the initial SIM data.
        // Never run a separate su probe or trigger a second read on recomposition.
        val session = generation
        busy = true
        check = viewModelScope.launch {
            try {
                lock.withLock {
                    if (backend == PermissionMode.Shizuku) {
                        // The library convenience check can cache a previous grant.
                        val allowed = withContext(Dispatchers.IO) {
                            runCatching {
                                Shizuku.pingBinder() &&
                                    IShizukuService.Stub.asInterface(Shizuku.getBinder()).checkSelfPermission()
                            }.getOrDefault(false)
                        }
                        if (!allowed) {
                            if (explicit && Shizuku.pingBinder()) Shizuku.requestPermission(0)
                            return@withLock
                        }
                    }
                    val result = withContext(Dispatchers.IO) {
                        CarrierConfigManager(getApplication(), backend).getSimCards()
                    }
                    if (active && session == generation) cards = result
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                ensureActive()
                if (e !is Exception && e !is LinkageError) throw e
                if (active && session == generation) failure = errorMessage(e, backend)
            } finally {
                if (isActive) busy = false
            }
        }
    }
}
