package com.github.nrfr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.nrfr.R

@Composable
fun ShizukuNotReadyScreen(onRetry: () -> Unit, settings: () -> Unit, onRoot: () -> Unit) {
    Page(stringResource(R.string.app_name), home = true, settings = settings) {
        Surface(shape = RoundedCornerShape(if (miui) 20.dp else 36.dp),
            color = (if (miui) colors.surface else colors.primaryContainer).homeSurface()) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Default.Lock, null, Modifier.size(36.dp), tint = colors.primary)
                Text(stringResource(R.string.permission), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.permission_help))
            }
        }
        Spacer(Modifier.height(22.dp))
        Action(stringResource(R.string.retry_shizuku), Modifier.fillMaxWidth(), onClick = onRetry)
        Spacer(Modifier.height(10.dp))
        Action(stringResource(R.string.use_root), Modifier.fillMaxWidth(), secondary = true, onClick = onRoot)
    }
}
