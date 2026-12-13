package com.github.nrfr

import android.app.Activity
import android.content.Intent
import android.os.Bundle

// Keep the live UI independent of the launcher component being disabled.
class LauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        })
        if (isTaskRoot) finishAndRemoveTask() else finish()
    }
}
