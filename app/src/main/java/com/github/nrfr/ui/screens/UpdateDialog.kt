package com.github.nrfr.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.github.nrfr.BuildConfig
import com.github.nrfr.R
import com.github.nrfr.Updates

internal val LocalUpdates = staticCompositionLocalOf<Updates> { error("Missing update state") }

@Composable
internal fun UpdateDialog() {
    val updates = LocalUpdates.current
    if (!updates.open) return
    val context = LocalContext.current
    val release = updates.latest
    fun close() { updates.open = false }
    Dialog(onDismissRequest = ::close) {
        LaunchedEffect(release) { updates.displayed() }
        Surface(shape = RoundedCornerShape(if (miui) 20.dp else 28.dp),
            color = if (miui) colors.surface else colors.surfaceVariant) {
            Column(Modifier.padding(if (miui) 18.dp else 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(if (updates.available) R.string.new_release else R.string.updates),
                        style = if (miui) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.versions, BuildConfig.VERSION_NAME, release?.version ?: "—"))
                    if (updates.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else if (updates.failed) Text(stringResource(R.string.update_failed), color = colors.error)
                    else if (!updates.available) Text(stringResource(R.string.no_update))
                    if (release != null) Text(release.notes.ifBlank { stringResource(R.string.no_notes) })
                }
                if (updates.available && release != null) Action(stringResource(R.string.download_release), Modifier.fillMaxWidth()) {
                    val url = "https://github.com/${updates.repo}/releases/tag/android-v${release.version}"
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        .onFailure { Toast.makeText(context, R.string.browser_error, Toast.LENGTH_SHORT).show() }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ updates.check(true) }, enabled = !updates.busy) { Text(stringResource(R.string.check_updates)) }
                    TextButton(::close) { Text(stringResource(android.R.string.cancel)) }
                }
            }
        }
    }
}
