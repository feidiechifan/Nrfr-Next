package com.github.nrfr.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.nrfr.R

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    fun visit(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show() }
    }
    Page(stringResource(R.string.about), back = onBack) {
        Surface(shape = RoundedCornerShape(if (miui) 20.dp else 32.dp),
            color = if (miui) colors.surface else colors.primaryContainer) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Image(painterResource(R.drawable.next_art), null,
                    Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)))
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.app_name) + "  " + context.packageManager.getPackageInfo(context.packageName, 0).versionName,
                    style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.description))
            }
        }
        Heading("Nrfr Next")
        Group {
            val repository = LocalUpdates.current.repo
            Item("GitHub", repository) { visit("https://github.com/$repository") }
        }
        Heading(stringResource(R.string.author))
        Group {
            Item("Antkites", "GitHub  ·  Ackites") { visit("https://github.com/Ackites") }
            Item("X", "@actkites") { visit("https://x.com/actkites") }
        }
        Heading(stringResource(R.string.upstream))
        Group { Item(stringResource(R.string.project), "Ackites/Nrfr") { visit("https://github.com/Ackites/Nrfr") } }
        Text("© 2024 Antkites  ·  Apache 2.0", Modifier.padding(16.dp), color = colors.onSurfaceVariant)
    }
}
