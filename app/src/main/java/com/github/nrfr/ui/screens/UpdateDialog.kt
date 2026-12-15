package com.github.nrfr.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.github.nrfr.BuildConfig
import com.github.nrfr.R
import com.github.nrfr.Release
import com.github.nrfr.Updates

internal val LocalUpdates = staticCompositionLocalOf<Updates> { error("Missing update state") }

@Composable
internal fun UpdateDialog() {
    val updates = LocalUpdates.current
    if (!updates.open) return
    val context = LocalContext.current
    fun browse(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { Toast.makeText(context, R.string.browser_error, Toast.LENGTH_SHORT).show() }
    }
    UpdateResult(updates.latest, updates.available, updates.busy, updates.failed,
        { updates.open = false }, { updates.check(true) }, ::browse,
        { browse("https://github.com/${updates.repo}/releases/tag/v${it.project}") })
}

@Composable
internal fun UpdateResult(release: Release?, available: Boolean, busy: Boolean, failed: Boolean,
                          close: () -> Unit, retry: () -> Unit, browse: (String) -> Unit, download: (Release) -> Unit) {
    var expanded by rememberSaveable(release?.version,failed,busy) { mutableStateOf(false) }
    val update = available && !busy && !failed && release != null
    val title = when {
        update -> R.string.new_release
        expanded -> R.string.release_notes
        else -> R.string.updates
    }
    // Android Dialog creates its own view tree with the system configuration.
    val context = LocalContext.current
    val config = LocalConfiguration.current
    Dialog(onDismissRequest = close) {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides config) {
            UpdatePanel(title, update, expanded, { expanded = true }, release, busy, failed, close, retry, browse, download)
        }
    }
}

@Composable
private fun UpdatePanel(title: Int, update: Boolean, expanded: Boolean, expand: () -> Unit, release: Release?,
                        busy: Boolean, failed: Boolean, close: () -> Unit, retry: () -> Unit,
                        browse: (String) -> Unit, download: (Release) -> Unit) {
    Surface(shape = RoundedCornerShape(if (miui) 20.dp else 28.dp),
        color = if (miui) colors.surface else colors.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(if (miui) 18.dp else 22.dp),
            horizontalAlignment = if (miui) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(title),
                style = if (miui) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
            key(expanded, update) {
                Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (miui) 7.dp else 10.dp)) {
                    when {
                        busy -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        failed -> Text(stringResource(R.string.update_failed), color = colors.error)
                        expanded || update -> ReleaseNotes(release?.takeIf {
                            update || it.version == BuildConfig.VERSION_NAME
                        }?.notes.orEmpty(), browse) {
                            if (update) Text("v" + release!!.version, color = colors.primary,
                                style = MaterialTheme.typography.headlineSmall)
                            Text(stringResource(R.string.update_current, BuildConfig.VERSION_NAME))
                        }
                        else -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.CheckCircle, null, Modifier.size(if (miui) 46.dp else 56.dp), colors.primary)
                            Text(stringResource(R.string.update_current, BuildConfig.VERSION_NAME))
                            Text(stringResource(R.string.no_update), style = MaterialTheme.typography.titleMedium)
                            TextButton(expand) { Text(stringResource(R.string.view_release)) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (update || failed) {
                    Action(stringResource(if (update) R.string.update_later else android.R.string.cancel),
                        Modifier.weight(1f), secondary = true, onClick = close)
                    Action(stringResource(if (update) R.string.download_release else R.string.update_retry),
                        Modifier.weight(1.3f)) { if (update) download(release!!) else retry() }
                } else Action(stringResource(if (busy) android.R.string.cancel else android.R.string.ok),
                    Modifier.fillMaxWidth(), onClick = close)
            }
        }
    }
}
